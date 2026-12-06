package com.nextmatchwidget.app.model

data class Match(
    val id: Long,
    val homeTeam: String,
    val awayTeam: String,
    val utcDate: String,
    val competition: String,
    val status: MatchStatus,
    val homeScore: Int? = null,
    val awayScore: Int? = null,
    val matchday: Int? = null,
    val stage: String? = null
)

enum class MatchStatus {
    SCHEDULED,
    LIVE,
    PAUSED,       // Przerwa techniczna — nadal "aktywny" mecz
    FINISHED,
    POSTPONED,    // Przełożony
    SUSPENDED,    // Wstrzymany (np. zła pogoda w trakcie)
    CANCELLED,    // Odwołany
    UNKNOWN
}

val POLISH_TV_CHANNELS: Map<String, String> = mapOf(
    "UEFA Champions League" to "Polsat Sport",
    "UEFA Europa League" to "Polsat Sport",
    "UEFA Conference League" to "Polsat Sport",
    "UEFA Super Cup" to "Polsat Sport",
    "Primera Division" to "Canal+ / Eleven",
    "LaLiga" to "Canal+ / Eleven",
    "Copa del Rey" to "Canal+ / Eleven",
    "FIFA Club World Cup" to "TVP 1 / TVP Sport",
    "Bundesliga" to "Eleven Sports",
    "Premier League" to "Canal+ Sport",
    "Serie A" to "Eleven Sports",
    "Ligue 1" to "Canal+ Sport"
)

fun getPolishTvChannel(competition: String): String {
    return POLISH_TV_CHANNELS.entries
        .firstOrNull { competition.contains(it.key, ignoreCase = true) }
        ?.value ?: "Canal+ / Eleven"
}

fun getMatchRoundInfo(match: Match): String? {
    return when {
        match.stage != null && match.stage != "REGULAR_SEASON" ->
            com.nextmatchwidget.app.api.translateStage(match.stage)
        match.matchday != null -> "Kolejka ${match.matchday}"
        else -> null
    }
}