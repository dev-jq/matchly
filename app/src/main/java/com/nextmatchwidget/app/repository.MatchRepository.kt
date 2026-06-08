package com.nextmatchwidget.app.repository

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.nextmatchwidget.app.TeamType
import com.nextmatchwidget.app.api.FootballApiClient
import com.nextmatchwidget.app.loadTeamId
import com.nextmatchwidget.app.loadTeamType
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
        var teamId = loadTeamId(context)
        val teamType = loadTeamType(context)
        if (teamId == -1) return MatchResult.NoTeamSelected

        // Jeśli cache świeży — nie odpytuj API
        if (isCacheFresh(context)) {
            val cached = loadMatchFromCache()
            if (cached != null) return MatchResult.Success(cached)
        }

        // Sprawdź throttle dla free
        /*val isPremium = MatchPreferences.isPremium(context)
        if (!isPremium) {
            val prefs = context.getSharedPreferences("widget_refresh", Context.MODE_PRIVATE)
            val throttledUntil = prefs.getLong("throttled_until", 0L)
            if (System.currentTimeMillis() < throttledUntil) {
                val minutesLeft = ((throttledUntil - System.currentTimeMillis()) / 60000) + 1
                return MatchResult.Error("THROTTLED:$minutesLeft")
            }
        }*/

        // Dla reprezentacji — sprawdź czy mamy prawdziwe ID z API cache
        if (teamType == TeamType.NATIONAL) {
            // Znajdź TLA dla tego teamId z ALL_TEAMS
            val tla = com.nextmatchwidget.app.ALL_TEAMS
                .find { it.id == teamId }?.shortName
            if (tla != null) {
                val cachedId = getWCTeamId(context, tla)
                if (cachedId != -1) {
                    teamId = cachedId // użyj prawdziwego ID z API
                }
            }
        }

        // Custom drużyna — pobierz z lokalnego terminarza
        if (teamType == TeamType.CUSTOM) {
            val customMatches = com.nextmatchwidget.app.loadCustomMatches(context, teamId)
            val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                .format(Date())
            val nextMatch = customMatches
                .filter { it.date >= todayStr }
                .sortedBy { "${it.date} ${it.time}" }
                .firstOrNull()

            return if (nextMatch != null) {
                // FIX: Konwertuj lokalną godzinę meczu → UTC
                // Użytkownik wpisał 17:00 w swojej strefie — konwertujemy do UTC
                val localUtcDate = try {
                    val localSdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault())
                    localSdf.timeZone = TimeZone.getDefault() // strefa telefonu
                    val parsed = localSdf.parse("${nextMatch.date}T${nextMatch.time}:00")
                    if (parsed != null) {
                        val utcSdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.getDefault())
                        utcSdf.timeZone = TimeZone.getTimeZone("UTC")
                        utcSdf.format(parsed)
                    } else "${nextMatch.date}T${nextMatch.time}:00Z"
                } catch (e: Exception) {
                    "${nextMatch.date}T${nextMatch.time}:00Z"
                }

                MatchResult.Success(Match(
                    id = nextMatch.id,
                    homeTeam = nextMatch.homeTeam,
                    awayTeam = nextMatch.awayTeam,
                    utcDate = localUtcDate,
                    competition = nextMatch.competition,
                    status = MatchStatus.SCHEDULED
                ))
            } else {
                MatchResult.Error("NO_MATCHES")
            }
        }

        // Drużyna z API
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
        // Pobiera prawdziwe ID drużyn WC z API i zapisuje lokalnie
        suspend fun fetchAndCacheWCTeams(context: Context) {
            try {
                val response = FootballApiClient.service.getWorldCupTeams()
                val prefs = context.getSharedPreferences("wc_teams_cache",
                    Context.MODE_PRIVATE)
                val editor = prefs.edit()
                response.teams.forEach { team ->
                    // Zapisujemy mapowanie: TLA (np. "ESP") → prawdziwe ID (np. 760)
                    editor.putInt("tla_${team.tla.uppercase()}", team.id)
                }
                editor.putLong("cached_at", System.currentTimeMillis())
                editor.apply()
            } catch (e: Exception) {
                // Błąd - zostają hardkodowane ID jako fallback
            }
        }

        // Zwraca prawdziwe ID dla reprezentacji na podstawie TLA
        fun getWCTeamId(context: Context, tla: String): Int {
            val prefs = context.getSharedPreferences("wc_teams_cache",
                Context.MODE_PRIVATE)
            return prefs.getInt("tla_${tla.uppercase()}", -1)
        }
    }
}
