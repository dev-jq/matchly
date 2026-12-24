package com.nextmatchwidget.app.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.glance.GlanceId
import androidx.glance.appwidget.GlanceAppWidgetManager
import com.nextmatchwidget.app.data.TeamType
import com.nextmatchwidget.app.data.WidgetConfigStore
import com.nextmatchwidget.app.data.loadTeamId
import com.nextmatchwidget.app.data.loadTeamType
import com.nextmatchwidget.app.model.Match

/**
 * Ustawienia jednego widgetu w trakcie rysowania: drużyna, szablon i wygląd.
 * Brak własnych ustawień → wszystko jak w ustawieniach aplikacji (zachowanie sprzed 2.3.0).
 */
internal data class WidgetEnv(
    val teamId: Int,
    val teamType: TeamType,
    val isV2: Boolean,
    val bgColor: Int? = null,
    val transparency: Float? = null,
) {
    companion object {
        fun global(context: Context) = WidgetEnv(loadTeamId(context), loadTeamType(context), WidgetTemplate.isV2(context))

        fun load(context: Context, glanceId: GlanceId): WidgetEnv {
            val appWidgetId = try { GlanceAppWidgetManager(context).getAppWidgetId(glanceId) } catch (e: Exception) { return global(context) }
            val cfg = WidgetConfigStore.load(context, appWidgetId)
            val (teamId, teamType) = WidgetConfigStore.resolveTeam(context, cfg)
            val v2 = when (cfg.template) {
                WidgetTemplate.V2 -> true
                WidgetTemplate.CLASSIC -> false
                else -> WidgetTemplate.isV2(context)
            }
            return WidgetEnv(teamId, teamType, v2, cfg.bgColor, cfg.transparency)
        }
    }
}

internal val LocalWidgetEnv = staticCompositionLocalOf<WidgetEnv?> { null }

/** Drużyna rysowanego widgetu. */
@Composable
internal fun widgetTeamId(context: Context): Int = LocalWidgetEnv.current?.teamId ?: loadTeamId(context)

@Composable
internal fun widgetTeamInfo(context: Context, match: Match): MatchTeamInfo {
    val env = LocalWidgetEnv.current
    return getMatchTeamInfo(
        context, match.homeTeam, match.awayTeam, match.competition,
        teamId = env?.teamId ?: loadTeamId(context),
        teamType = env?.teamType ?: loadTeamType(context)
    )
}

@Composable
internal fun widgetBackground(context: Context) = widgetBg(context, LocalWidgetEnv.current)

// ── Odświeżanie od razu (2.3.0) ──────────────────────────────
// Glance utrzymuje sesję widgetu przez chwilę po narysowaniu; samo update() w trakcie sesji
// nie wczytuje danych od nowa. Dlatego zapisujemy „wersję” w stanie widgetu — jej zmiana
// powoduje ponowne wczytanie ustawień i meczu w już działającej sesji.

internal val WIDGET_VERSION = androidx.datastore.preferences.core.longPreferencesKey("matchly_widget_version")

@Composable
internal fun rememberWidgetData(
    context: Context,
    glanceId: GlanceId,
    initialEnv: WidgetEnv,
    initialResult: com.nextmatchwidget.app.repository.MatchResult,
): Pair<WidgetEnv, com.nextmatchwidget.app.repository.MatchResult> {
    val version = androidx.glance.currentState(WIDGET_VERSION) ?: 0L
    var data by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(initialEnv to initialResult) }
    var loadedVersion by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(version) }
    androidx.compose.runtime.LaunchedEffect(version) {
        if (version != loadedVersion) {
            val env = WidgetEnv.load(context, glanceId)
            data = env to com.nextmatchwidget.app.repository.MatchRepository(context).getNextMatch(env.teamId, env.teamType)
            loadedVersion = version
        }
    }
    return data
}

/** Przerysowuje wszystkie widgety Matchly z aktualnymi ustawieniami i danymi. */
internal suspend fun refreshAllMatchWidgets(context: Context) {
    val manager = GlanceAppWidgetManager(context)
    val stamp = System.currentTimeMillis()
    val widgets = listOf(
        MatchWidget::class.java to MatchWidget(),
        MatchWidgetSmall::class.java to MatchWidgetSmall(),
        MatchWidgetLarge::class.java to MatchWidgetLarge(),
    )
    widgets.forEach { (cls, widget) ->
        manager.getGlanceIds(cls).forEach { id ->
            try {
                androidx.glance.appwidget.state.updateAppWidgetState(context, id) { it[WIDGET_VERSION] = stamp }
                widget.update(context, id)
            } catch (e: Exception) { }
        }
    }
}
