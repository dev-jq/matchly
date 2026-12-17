package com.nextmatchwidget.app.repository

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.nextmatchwidget.app.data.TeamType
import com.nextmatchwidget.app.api.FootballApiClient
import com.nextmatchwidget.app.data.loadTeamId
import com.nextmatchwidget.app.data.loadTeamType
import com.nextmatchwidget.app.model.Match
import com.nextmatchwidget.app.model.MatchStatus
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

sealed class MatchResult {
    data class Success(val match: Match) : MatchResult()
    data class NoInternet(val cachedMatch: Match?) : MatchResult()
    data class Error(val message: String) : MatchResult()
    object NoTeamSelected : MatchResult()
}

class MatchRepository(private val context: Context) {

    private fun isCacheFresh(context: Context): Boolean {
        val teamId = loadTeamId(context)
        val prefs = context.getSharedPreferences("match_cache_$teamId", Context.MODE_PRIVATE)
        val savedAt = prefs.getLong("saved_at", 0L)
        // Cache ważny 10 minut
        return System.currentTimeMillis() - savedAt < 10 * 60 * 1000
    }
    suspend fun getNextMyTeamMatch(): MatchResult {
        var teamId = loadTeamId(context)  // ← było val, teraz var
        val teamType = loadTeamType(context)

        if (teamId == -1) return MatchResult.NoTeamSelected

        // Dla reprezentacji — użyj prawdziwego ID z API jeśli mamy w cache
        if (teamType == TeamType.NATIONAL) {
            val tla = com.nextmatchwidget.app.data.ALL_TEAMS
                .find { it.id == teamId }?.shortName
            if (tla != null) {
                val realId = getWCTeamId(context, tla)
                if (realId != -1) {
                    teamId = realId
                }
            }
        }

        // Custom drużyna — pobierz z lokalnego terminarza
        if (teamType == TeamType.CUSTOM) {
            return nextManualMatch(teamId)?.let { MatchResult.Success(it) } ?: MatchResult.Error("NO_MATCHES")
        }

        // Klub / reprezentacja: mecze z API + mecze dodane ręcznie (np. Puchar Króla — brak w darmowym API)
        val manual = nextManualMatch(loadTeamId(context))
        return mergeWithManual(fetchApiMatch(teamId), manual)
    }

    /**
     * Najbliższy mecz z ręcznego terminarza drużyny (klucz `custom_matches_{teamId}`).
     * Mecz pozostaje „najbliższy” do 2 godzin po rozpoczęciu. Godzina lokalna → UTC.
     */
    private fun nextManualMatch(teamId: Int): Match? {
        val now = System.currentTimeMillis()
        val localSdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply { timeZone = TimeZone.getDefault() }
        val utcSdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
        return com.nextmatchwidget.app.data.loadCustomMatches(context, teamId)
            .mapNotNull { m ->
                val start = try { localSdf.parse("${m.date}T${m.time}:00") } catch (e: Exception) { null } ?: return@mapNotNull null
                if (start.time + 2 * 60 * 60 * 1000L < now) return@mapNotNull null
                start to m
            }
            .minByOrNull { it.first.time }
            ?.let { (start, m) ->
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

    /** Pobranie meczu z API (logika bez zmian względem 1.x/2.0). */
    private suspend fun fetchApiMatch(teamId: Int): MatchResult {
        return if (isInternetAvailable()) {
            try {
                // Sprawdź IN_PLAY
                val liveMatch = try {
                    FootballApiClient.service.getTeamMatches(
                        teamId = teamId, status = "IN_PLAY", limit = 1
                    ).matches.firstOrNull()
                } catch (e: Exception) { null }

                // Sprawdź PAUSED (przerwa techniczna — mecz nadal trwa)
                val pausedMatch = if (liveMatch == null) {
                    try {
                        FootballApiClient.service.getTeamMatches(
                            teamId = teamId, status = "PAUSED", limit = 1
                        ).matches.firstOrNull()
                    } catch (e: Exception) { null }
                } else null

                val activeMatch = liveMatch ?: pausedMatch

                if (activeMatch != null) {
                    val match = Match(
                        id = activeMatch.id,
                        homeTeam = activeMatch.homeTeam.shortName,
                        awayTeam = activeMatch.awayTeam.shortName,
                        utcDate = activeMatch.utcDate,
                        competition = activeMatch.competition.name,
                        status = if (pausedMatch != null) MatchStatus.PAUSED else MatchStatus.LIVE,
                        homeScore = activeMatch.score.fullTime.home,
                        awayScore = activeMatch.score.fullTime.away,
                        matchday = activeMatch.matchday,
                        stage = activeMatch.stage
                    )
                    saveMatchToCache(match)
                    MatchResult.Success(match)
                } else {
                    val nextMatch = FootballApiClient.service.getTeamMatches(
                        teamId = teamId, status = "SCHEDULED", limit = 5
                    ).matches.firstOrNull()

                    if (nextMatch != null) {
                        val match = Match(
                            id = nextMatch.id,
                            homeTeam = nextMatch.homeTeam.shortName,
                            awayTeam = nextMatch.awayTeam.shortName,
                            utcDate = nextMatch.utcDate,
                            competition = nextMatch.competition.name,
                            status = parseStatus(nextMatch.status),
                            homeScore = nextMatch.score.fullTime.home,
                            awayScore = nextMatch.score.fullTime.away,
                            matchday = nextMatch.matchday,
                            stage = nextMatch.stage
                        )
                        saveMatchToCache(match)
                        MatchResult.Success(match)
                    } else {
                        MatchResult.Error("NO_MATCHES")
                    }
                }
            } catch (e: Exception) {
                val cached = loadMatchFromCache()
                if (cached != null) MatchResult.Success(cached)
                else {
                    val msg = if (e.message?.contains("404") == true ||
                        e.message?.contains("400") == true)
                        "NO_MATCHES" else "Błąd pobierania danych"
                    MatchResult.Error(msg)
                }
            }
        } else {
            MatchResult.NoInternet(loadMatchFromCache())
        }
    }

    private fun isInternetAvailable(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    private fun parseStatus(statusString: String): MatchStatus {
        return when (statusString.uppercase()) {
            "SCHEDULED", "TIMED" -> MatchStatus.SCHEDULED
            "IN_PLAY" -> MatchStatus.LIVE
            "PAUSED" -> MatchStatus.PAUSED
            "FINISHED" -> MatchStatus.FINISHED
            "POSTPONED" -> MatchStatus.POSTPONED
            "SUSPENDED" -> MatchStatus.SUSPENDED
            "CANCELLED" -> MatchStatus.CANCELLED
            "AWARDED" -> MatchStatus.FINISHED
            else -> MatchStatus.UNKNOWN
        }
    }

    fun saveMatchToCache(match: Match) {
        val teamId = loadTeamId(context)
        context.getSharedPreferences("match_cache_$teamId", Context.MODE_PRIVATE)
            .edit().apply {
                putLong("id", match.id)
                putString("homeTeam", match.homeTeam)
                putString("awayTeam", match.awayTeam)
                putString("utcDate", match.utcDate)
                putString("competition", match.competition)
                putString("status", match.status.name)
                putInt("matchday", match.matchday ?: -1)
                putString("stage", match.stage ?: "")
                putLong("saved_at", System.currentTimeMillis())
                apply()
            }
    }

    fun clearCache() {
        val teamId = loadTeamId(context)
        context.getSharedPreferences("match_cache_$teamId", Context.MODE_PRIVATE)
            .edit().clear().apply()
        context.getSharedPreferences("match_cache", Context.MODE_PRIVATE)
            .edit().clear().apply()
    }

    private fun loadMatchFromCache(): Match? {
        val teamId = loadTeamId(context)
        val prefs = context.getSharedPreferences("match_cache_$teamId", Context.MODE_PRIVATE)
        val id = prefs.getLong("id", -1L)
        if (id == -1L) return null
        val matchday = prefs.getInt("matchday", -1).let { if (it == -1) null else it }
        val stage = prefs.getString("stage", "")?.ifEmpty { null }
        return Match(
            id = id,
            homeTeam = prefs.getString("homeTeam", "") ?: "",
            awayTeam = prefs.getString("awayTeam", "") ?: "",
            utcDate = prefs.getString("utcDate", "") ?: "",
            competition = prefs.getString("competition", "") ?: "",
            status = try {
                MatchStatus.valueOf(prefs.getString("status", "UNKNOWN") ?: "UNKNOWN")
            } catch (e: Exception) { MatchStatus.UNKNOWN },
            matchday = matchday,
            stage = stage
        )
    }

    companion object {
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
