package com.nextmatchwidget.app.widget

import android.content.Context
import androidx.compose.runtime.Composable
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
