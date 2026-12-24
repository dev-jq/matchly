package com.nextmatchwidget.app.data

import android.content.Context

/**
 * Ustawienia pojedynczego widgetu (osobna drużyna i wygląd).
 * Wartości puste (-1 / null) oznaczają „jak w ustawieniach aplikacji” — widgety dodane przed 2.3.0
 * nie mają wpisu i działają dokładnie jak dotąd.
 */
data class WidgetConfig(
    val teamId: Int = -1,              // -1 = obserwowana drużyna
    val teamType: TeamType? = null,
    val template: String? = null,      // null = globalny szablon; "classic" / "v2"
    val bgColor: Int? = null,          // null = kolor z ustawień
    val transparency: Float? = null,   // null = przezroczystość z ustawień
) {
    val followsFavorite: Boolean get() = teamId == -1
}

object WidgetConfigStore {
    private const val PREFS = "matchly_widget_config"

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun load(context: Context, appWidgetId: Int): WidgetConfig {
        val p = prefs(context)
        val k = "w_${appWidgetId}_"
        return WidgetConfig(
            teamId = p.getInt(k + "team", -1),
            teamType = p.getString(k + "type", null)?.let { runCatching { TeamType.valueOf(it) }.getOrNull() },
            template = p.getString(k + "template", null),
            bgColor = if (p.contains(k + "bg")) p.getInt(k + "bg", 0) else null,
            transparency = if (p.contains(k + "alpha")) p.getFloat(k + "alpha", 0.85f) else null,
        )
    }

    fun save(context: Context, appWidgetId: Int, config: WidgetConfig) {
        val k = "w_${appWidgetId}_"
        prefs(context).edit().apply {
            putInt(k + "team", config.teamId)
            if (config.teamType != null) putString(k + "type", config.teamType.name) else remove(k + "type")
            if (config.template != null) putString(k + "template", config.template) else remove(k + "template")
            if (config.bgColor != null) putInt(k + "bg", config.bgColor) else remove(k + "bg")
            if (config.transparency != null) putFloat(k + "alpha", config.transparency) else remove(k + "alpha")
            apply()
        }
    }

    fun delete(context: Context, appWidgetId: Int) {
        val k = "w_${appWidgetId}_"
        val p = prefs(context)
        p.edit().apply { p.all.keys.filter { it.startsWith(k) }.forEach { remove(it) }; apply() }
    }

    /**
     * Drużyna, którą pokazuje widget. Własna drużyna usunięta z aplikacji → wraca do obserwowanej.
     */
    fun resolveTeam(context: Context, config: WidgetConfig): Pair<Int, TeamType> {
        if (!config.followsFavorite) {
            val type = config.teamType ?: TeamType.CUSTOM
            val exists = when (type) {
                TeamType.CUSTOM -> loadCustomTeams(context).any { it.id == config.teamId }
                else -> ALL_TEAMS.any { it.id == config.teamId }
            }
            if (exists) return config.teamId to type
        }
        return loadTeamId(context) to loadTeamType(context)
    }
}
