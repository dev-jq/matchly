package com.nextmatchwidget.app.repository

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.nextmatchwidget.app.api.ApiMatch
import com.nextmatchwidget.app.api.FootballApiClient
import com.nextmatchwidget.app.data.TeamType
import com.nextmatchwidget.app.data.loadTeamId
import com.nextmatchwidget.app.data.loadTeamType
import com.nextmatchwidget.app.model.Match
import com.nextmatchwidget.app.model.MatchStatus
import com.nextmatchwidget.app.reminders.MatchReminders
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

sealed class MatchResult {
    data class Success(val match: Match) : MatchResult()
    data class NoInternet(val cachedMatch: Match?) : MatchResult()
    data class Error(val message: String) : MatchResult()
    object NoTeamSelected : MatchResult()
}

/**
 * Najbliższy mecz drużyny: API football-data.org + mecze dodane ręcznie.
 *
 * Od 2.3.0:
 * - jedno zapytanie do API (mecze z przedziału dat) zamiast do trzech,
 * - wspólny cache listy meczów na drużynę z czasem ważności zależnym od sytuacji
 *   (trwający mecz 2 min, dzień meczu 15 min, poza tym 60 min); ręczne odświeżenie go pomija,
 * - po meczu przez 12 godzin pokazywany jest wynik,
 * - dowolna drużyna (osobna dla każdego widgetu), nie tylko obserwowana.
 */
class MatchRepository(private val context: Context) {

    /** Obserwowana drużyna (ekran główny, ekran blokady, widgety bez własnych ustawień). */
    suspend fun getNextMyTeamMatch(): MatchResult = getNextMatch(loadTeamId(context), loadTeamType(context))

    suspend fun getNextMatch(teamId: Int, teamType: TeamType): MatchResult {
        if (teamId == -1) return MatchResult.NoTeamSelected

        // Własna drużyna — lokalny terminarz
        if (teamType == TeamType.CUSTOM) {
            val manual = nextManualMatch(teamId)
            MatchReminders.schedule(context, teamId, nextUpcoming(teamId, teamType))
            return manual?.let { MatchResult.Success(it) } ?: MatchResult.Error("NO_MATCHES")
        }

        // Klub / reprezentacja: API + mecze dodane ręcznie (np. Puchar Króla — brak w darmowym API)
        val result = mergeWithManual(loadApiMatch(teamId, teamType), nextManualMatch(teamId))
        MatchReminders.schedule(context, teamId, nextUpcoming(teamId, teamType))
        return result
    }

    /** Najbliższy mecz, który jeszcze się nie zaczął (do przypomnień) — z cache, bez zapytań. */
    fun nextUpcoming(teamId: Int, teamType: TeamType): Match? {
        val now = System.currentTimeMillis()
        return upcomingMatches(teamId, teamType, 10).firstOrNull { (parseUtc(it.utcDate) ?: 0L) > now }
    }

    /**
     * Kilka najbliższych meczów (bez zapytania do API — z cache wypełnionego przez [getNextMatch])
     * połączonych z meczami dodanymi ręcznie.
     */
    fun upcomingMatches(teamId: Int, teamType: TeamType, limit: Int = 5): List<Match> {
        if (teamId == -1) return emptyList()
        val now = System.currentTimeMillis()
        val api = if (teamType == TeamType.CUSTOM) emptyList() else
            loadCache(teamId)?.matches.orEmpty().filter { m ->
                val start = parseUtc(m.utcDate) ?: return@filter false
                m.status != MatchStatus.FINISHED && m.status != MatchStatus.CANCELLED && start >= now - LIVE_WINDOW_MS
            }
        return (api + upcomingManualMatches(teamId)).sortedBy { it.utcDate }.take(limit)
    }

    /** Ręczny terminarz drużyny (klucz `custom_matches_{teamId}`): mecze do 2 h po rozpoczęciu. */
    fun upcomingManualMatches(teamId: Int): List<Match> {
        val now = System.currentTimeMillis()
        val localSdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply { timeZone = TimeZone.getDefault() }
        val utcSdf = utcFormat()
        return com.nextmatchwidget.app.data.loadCustomMatches(context, teamId)
            .mapNotNull { m ->
                val start = try { localSdf.parse("${m.date}T${m.time}:00") } catch (e: Exception) { null } ?: return@mapNotNull null
                if (start.time + 2 * 60 * 60 * 1000L < now) return@mapNotNull null
                start to m
            }
            .sortedBy { it.first.time }
            .map { (start, m) ->
                Match(
                    id = m.id,
                    homeTeam = m.homeTeam,
                    awayTeam = m.awayTeam,
                    utcDate = utcSdf.format(start),
                    competition = m.competition,
                    status = MatchStatus.SCHEDULED
                )
            }
    }

    fun nextManualMatch(teamId: Int): Match? = upcomingManualMatches(teamId).firstOrNull()

    // ── API + cache ───────────────────────────────────────────

    private suspend fun loadApiMatch(teamId: Int, teamType: TeamType): MatchResult {
        val now = System.currentTimeMillis()
        val cache = loadCache(teamId)
        val forcedAt = forceRefreshAt(context)
        if (cache != null && cache.savedAt > forcedAt && now - cache.savedAt < cacheTtlMs(cache.matches, now)) {
            pickDisplayMatch(cache.matches, now)?.let { return MatchResult.Success(it) }
        }

        val cachedDisplay = cache?.matches?.let { pickDisplayMatch(it, now) } ?: loadLegacyCache(teamId)
        if (!isInternetAvailable()) return MatchResult.NoInternet(cachedDisplay)

        return try {
            val list = fetchMatches(resolveApiTeamId(teamId, teamType))
            saveCache(teamId, list)
            pickDisplayMatch(list, now)?.let { MatchResult.Success(it) } ?: MatchResult.Error("NO_MATCHES")
        } catch (e: Exception) {
            if (cachedDisplay != null) MatchResult.Success(cachedDisplay)
            else {
                val code = (e as? retrofit2.HttpException)?.code()
                val noMatches = code == 404 || code == 400 ||
                    e.message?.contains("404") == true || e.message?.contains("400") == true
                MatchResult.Error(if (noMatches) "NO_MATCHES" else "Błąd pobierania danych")
            }
        }
    }

    /** Reprezentacje — prawdziwe ID z API (cache z fetchAndCacheWCTeams), jeśli jest. */
    private fun resolveApiTeamId(teamId: Int, teamType: TeamType): Int {
        if (teamType != TeamType.NATIONAL) return teamId
        val tla = com.nextmatchwidget.app.data.ALL_TEAMS.find { it.id == teamId }?.shortName ?: return teamId
        return getWCTeamId(context, tla).takeIf { it != -1 } ?: teamId
    }

    /**
     * Jedno zapytanie: mecze od wczoraj do +30 dni (trwające, zakończone i zaplanowane).
     * Przerwa w rozgrywkach dłuższa niż 30 dni → dodatkowe zapytanie o najbliższe zaplanowane.
     * Gdyby API odrzuciło przedział dat (400) — dotychczasowy sposób.
     */
    private suspend fun fetchMatches(apiTeamId: Int): List<Match> {
        val service = FootballApiClient.service
        val day = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
        val now = System.currentTimeMillis()
        val from = day.format(java.util.Date(now - 24 * 60 * 60 * 1000L))
        val to = day.format(java.util.Date(now + 30L * 24 * 60 * 60 * 1000L))

        val ranged = try {
            service.getTeamMatchesInRange(apiTeamId, from, to).matches.map { it.toMatch() }
        } catch (e: retrofit2.HttpException) {
            if (e.code() == 400) null else throw e
        }

        val list = ranged?.toMutableList() ?: run {
            val legacy = mutableListOf<Match>()
            try { legacy += service.getTeamMatches(apiTeamId, "IN_PLAY", 1).matches.map { it.toMatch() } } catch (e: Exception) { }
            if (legacy.isEmpty()) {
                try { legacy += service.getTeamMatches(apiTeamId, "PAUSED", 1).matches.map { it.toMatch() } } catch (e: Exception) { }
            }
            legacy
        }
        val hasUpcoming = list.any { it.status == MatchStatus.SCHEDULED || it.status == MatchStatus.POSTPONED }
        if (!hasUpcoming) {
            list += service.getTeamMatches(apiTeamId, "SCHEDULED", 5).matches.map { it.toMatch() }
        }
        return list.distinctBy { it.id }.sortedBy { it.utcDate }
    }

    private fun ApiMatch.toMatch() = Match(
        id = id,
        homeTeam = homeTeam.shortName,
        awayTeam = awayTeam.shortName,
        utcDate = utcDate,
        competition = competition.name,
        status = parseStatus(status),
        homeScore = score.fullTime.home,
        awayScore = score.fullTime.away,
        matchday = matchday,
        stage = stage
    )

    private fun isInternetAvailable(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    private data class CacheEntry(val savedAt: Long, val matches: List<Match>)

    private fun cachePrefs(teamId: Int) = context.getSharedPreferences("match_cache_$teamId", Context.MODE_PRIVATE)

    private fun saveCache(teamId: Int, matches: List<Match>) {
        val arr = JSONArray()
        matches.forEach { m ->
            arr.put(JSONObject().apply {
                put("id", m.id)
                put("home", m.homeTeam)
                put("away", m.awayTeam)
                put("utc", m.utcDate)
                put("comp", m.competition)
                put("status", m.status.name)
                m.homeScore?.let { put("hs", it) }
                m.awayScore?.let { put("as", it) }
                m.matchday?.let { put("md", it) }
                m.stage?.let { put("stage", it) }
            })
        }
        cachePrefs(teamId).edit()
            .putString("matches_json", arr.toString())
            .putLong("saved_at", System.currentTimeMillis())
            .apply()
    }

    private fun loadCache(teamId: Int): CacheEntry? {
        val prefs = cachePrefs(teamId)
        val json = prefs.getString("matches_json", null) ?: return null
        return try {
            val arr = JSONArray(json)
            val list = (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                Match(
                    id = o.getLong("id"),
                    homeTeam = o.optString("home"),
                    awayTeam = o.optString("away"),
                    utcDate = o.optString("utc"),
                    competition = o.optString("comp"),
                    status = runCatching { MatchStatus.valueOf(o.optString("status")) }.getOrDefault(MatchStatus.UNKNOWN),
                    homeScore = if (o.has("hs")) o.getInt("hs") else null,
                    awayScore = if (o.has("as")) o.getInt("as") else null,
                    matchday = if (o.has("md")) o.getInt("md") else null,
                    stage = if (o.has("stage")) o.getString("stage") else null
                )
            }
            CacheEntry(prefs.getLong("saved_at", 0L), list)
        } catch (e: Exception) { null }
    }

    /** Cache sprzed 2.3.0 (pojedynczy mecz) — tylko do odczytu, gdy brak sieci. */
    private fun loadLegacyCache(teamId: Int): Match? {
        val prefs = cachePrefs(teamId)
        val id = prefs.getLong("id", -1L)
        if (id == -1L) return null
        return Match(
            id = id,
            homeTeam = prefs.getString("homeTeam", "") ?: "",
            awayTeam = prefs.getString("awayTeam", "") ?: "",
            utcDate = prefs.getString("utcDate", "") ?: "",
            competition = prefs.getString("competition", "") ?: "",
            status = runCatching { MatchStatus.valueOf(prefs.getString("status", "UNKNOWN") ?: "UNKNOWN") }
                .getOrDefault(MatchStatus.UNKNOWN),
            matchday = prefs.getInt("matchday", -1).let { if (it == -1) null else it },
            stage = prefs.getString("stage", "")?.ifEmpty { null }
        )
    }

    /** Ręczne odświeżenie z widgetu — następne pobranie pomija cache (dane offline zostają). */
    fun clearCache() = requestRefresh(context)

    companion object {
        private const val META_PREFS = "match_cache_meta"
        private const val LIVE_WINDOW_MS = 3 * 60 * 60 * 1000L
        /** Jak długo po rozpoczęciu zakończonego meczu pokazywać jego wynik. */
        const val RESULT_WINDOW_MS = 12 * 60 * 60 * 1000L

        fun requestRefresh(context: Context) {
            context.getSharedPreferences(META_PREFS, Context.MODE_PRIVATE)
                .edit().putLong("force_at", System.currentTimeMillis()).apply()
        }

        private fun forceRefreshAt(context: Context): Long =
            context.getSharedPreferences(META_PREFS, Context.MODE_PRIVATE).getLong("force_at", 0L)

        private fun utcFormat() =
            SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }

        fun parseUtc(utcDate: String): Long? = try { utcFormat().parse(utcDate)?.time } catch (e: Exception) { null }

        fun parseStatus(statusString: String): MatchStatus = when (statusString.uppercase()) {
            "SCHEDULED", "TIMED" -> MatchStatus.SCHEDULED
            "IN_PLAY", "LIVE" -> MatchStatus.LIVE
            "PAUSED" -> MatchStatus.PAUSED
            "FINISHED", "AWARDED" -> MatchStatus.FINISHED
            "POSTPONED" -> MatchStatus.POSTPONED
            "SUSPENDED" -> MatchStatus.SUSPENDED
            "CANCELLED", "CANCELED" -> MatchStatus.CANCELLED
            else -> MatchStatus.UNKNOWN
        }

        /**
         * Mecz do pokazania: trwający → zakończony w ciągu ostatnich 12 h (wynik) → najbliższy.
         */
        fun pickDisplayMatch(matches: List<Match>, now: Long): Match? {
            val parsed = matches.mapNotNull { m -> parseUtc(m.utcDate)?.let { it to m } }.sortedBy { it.first }
            parsed.firstOrNull { it.second.status == MatchStatus.LIVE || it.second.status == MatchStatus.PAUSED }
                ?.let { return it.second }
            val next = parsed.firstOrNull { (start, m) ->
                m.status != MatchStatus.FINISHED && m.status != MatchStatus.CANCELLED && start >= now - LIVE_WINDOW_MS
            }
            val result = parsed.filter { (start, m) -> m.status == MatchStatus.FINISHED && now - start in 0..RESULT_WINDOW_MS }
                .maxByOrNull { it.first }
            // Wynik ustępuje, gdy kolejny mecz już trwa (wg godziny)
            if (result != null && (next == null || next.first > now)) return result.second
            return next?.second
        }

        /** Czas ważności cache listy meczów. */
        fun cacheTtlMs(matches: List<Match>, now: Long): Long {
            val shown = pickDisplayMatch(matches, now) ?: return 0L
            val start = parseUtc(shown.utcDate) ?: return 0L
            val minute = 60_000L
            return when {
                shown.status == MatchStatus.LIVE || shown.status == MatchStatus.PAUSED -> 2 * minute
                shown.status != MatchStatus.FINISHED && start - now in -LIVE_WINDOW_MS..30 * minute -> 2 * minute
                shown.status == MatchStatus.FINISHED -> 30 * minute
                start - now < 24 * 60 * minute -> 15 * minute
                else -> 60 * minute
            }
        }

        /**
         * Łączy wynik z API z ręcznie dodanym meczem: trwający mecz z API ma pierwszeństwo,
         * poza tym wygrywa wcześniejszy. Brak meczów w API / błąd → mecz ręczny.
         * Daty w formacie ISO UTC (yyyy-MM-ddTHH:mm:ssZ), więc porównanie tekstowe jest poprawne.
         */
        fun mergeWithManual(api: MatchResult, manual: Match?): MatchResult {
            if (manual == null) return api
            fun earlier(a: Match?, b: Match): Match =
                if (a == null || a.status == MatchStatus.FINISHED || b.utcDate < a.utcDate) b else a
            return when (api) {
                is MatchResult.Success ->
                    if (api.match.status == MatchStatus.LIVE || api.match.status == MatchStatus.PAUSED) api
                    else MatchResult.Success(earlier(api.match, manual))
                is MatchResult.NoInternet -> MatchResult.NoInternet(earlier(api.cachedMatch, manual))
                is MatchResult.Error -> MatchResult.Success(manual)
                MatchResult.NoTeamSelected -> api
            }
        }

        // Pobiera prawdziwe ID drużyn WC z API i zapisuje lokalnie.
        suspend fun fetchAndCacheWCTeams(context: Context) {
            try {
                val response = FootballApiClient.service.getWorldCupTeams()
                val prefs = context.getSharedPreferences("wc_teams_cache", Context.MODE_PRIVATE)
                val editor = prefs.edit()
                response.teams.forEach { team ->
                    editor.putInt("tla_${team.tla.uppercase()}", team.id)
                    editor.putString("name_${team.tla.uppercase()}", team.name)
                    editor.putString("shortname_${team.tla.uppercase()}", team.shortName)
                }
                editor.putLong("cached_at", System.currentTimeMillis())
                editor.apply()
            } catch (e: Exception) {
                // Błąd sieci — zostają hardkodowane ID z ALL_TEAMS jako fallback
            }
        }

        // Zwraca prawdziwe ID z cache dla danego TLA (np. "JPN" -> 1835), albo -1
        fun getWCTeamId(context: Context, tla: String): Int {
            val prefs = context.getSharedPreferences("wc_teams_cache", Context.MODE_PRIVATE)
            return prefs.getInt("tla_${tla.uppercase()}", -1)
        }

        fun getWCTeamName(context: Context, tla: String): String? {
            val prefs = context.getSharedPreferences("wc_teams_cache", Context.MODE_PRIVATE)
            return prefs.getString("name_${tla.uppercase()}", null)
        }
    }
}
