package com.nextmatchwidget.app.data

// ── Modele danych ─────────────────────────────────────────────
enum class TeamType { CLUB, NATIONAL, CUSTOM }

data class CustomMatch(
    val id: Long = System.currentTimeMillis(),
    val homeTeam: String,
    val awayTeam: String,
    val date: String,      // format: "2026-06-15"
    val time: String,      // format: "21:00"
    val competition: String,
    val tvChannel: String,
    val teamId: Int        // do której drużyny należy
)

data class Team(
    val id: Int,
    val name: String,
    val shortName: String,
    val league: String,
    val country: String,
    val type: TeamType = TeamType.CLUB,
    val csvUri: String? = null
)
