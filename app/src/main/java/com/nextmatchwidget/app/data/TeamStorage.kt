package com.nextmatchwidget.app.data

import android.content.Context

// Zapis i odczyt wybranej drużyny, własnych drużyn i własnych meczów.
// Nazwy plików SharedPreferences i kluczy są niezmienne — od nich zależą
// dane już zapisane u użytkowników oraz widgety.
private const val PREFS_MAIN = "matchly_prefs"
private const val PREFS_SETTINGS = "matchly_settings"
private const val KEY_FAVORITE_TEAM_ID = "favorite_team_id"
private const val KEY_FAVORITE_TEAM_TYPE = "favorite_team_type"
private const val KEY_TEAM_TYPE = "team_type"
private const val KEY_CUSTOM_TEAMS = "custom_teams"
private const val KEY_CUSTOM_MATCHES_PREFIX = "custom_matches_"

fun saveTeamId(context: Context, teamId: Int) =
    context.getSharedPreferences(PREFS_MAIN, Context.MODE_PRIVATE)
        .edit().putInt(KEY_FAVORITE_TEAM_ID, teamId).apply()

fun saveTeamType(context: Context, type: TeamType) {
    context.getSharedPreferences(PREFS_SETTINGS, Context.MODE_PRIVATE)
        .edit().putString(KEY_TEAM_TYPE, type.name).apply()
}

fun loadTeamId(context: Context): Int =
    context.getSharedPreferences(PREFS_MAIN, Context.MODE_PRIVATE)
        .getInt(KEY_FAVORITE_TEAM_ID, -1)

fun loadTeamType(context: Context): TeamType {
    val name = context.getSharedPreferences(PREFS_SETTINGS, Context.MODE_PRIVATE)
        .getString(KEY_TEAM_TYPE, TeamType.CLUB.name)
    return try { TeamType.valueOf(name ?: TeamType.CLUB.name) }
    catch (e: Exception) { TeamType.CLUB }
}

fun clearTeamId(context: Context) =
    context.getSharedPreferences(PREFS_MAIN, Context.MODE_PRIVATE)
        .edit().remove(KEY_FAVORITE_TEAM_ID).remove(KEY_FAVORITE_TEAM_TYPE).apply()

fun saveCustomTeams(context: Context, teams: List<Team>) {
    context.getSharedPreferences(PREFS_MAIN, Context.MODE_PRIVATE)
        .edit().putString(KEY_CUSTOM_TEAMS, TeamJsonCodec.encodeTeams(teams)).apply()
}

fun loadCustomTeams(context: Context): List<Team> {
    val json = context.getSharedPreferences(PREFS_MAIN, Context.MODE_PRIVATE)
        .getString(KEY_CUSTOM_TEAMS, "") ?: ""
    return TeamJsonCodec.decodeTeams(json)
}

fun saveCustomMatches(context: Context, teamId: Int, matches: List<CustomMatch>) {
    context.getSharedPreferences(PREFS_MAIN, Context.MODE_PRIVATE)
        .edit().putString(KEY_CUSTOM_MATCHES_PREFIX + teamId, TeamJsonCodec.encodeMatches(matches)).apply()
}

fun loadCustomMatches(context: Context, teamId: Int): List<CustomMatch> {
    val json = context.getSharedPreferences(PREFS_MAIN, Context.MODE_PRIVATE)
        .getString(KEY_CUSTOM_MATCHES_PREFIX + teamId, "") ?: ""
    return TeamJsonCodec.decodeMatches(json)
}
