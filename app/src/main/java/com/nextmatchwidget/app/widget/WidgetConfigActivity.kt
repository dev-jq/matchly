package com.nextmatchwidget.app.widget

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.glance.appwidget.updateAll
import com.nextmatchwidget.app.R
import com.nextmatchwidget.app.data.ALL_TEAMS
import com.nextmatchwidget.app.data.MatchPreferences
import com.nextmatchwidget.app.data.TeamType
import com.nextmatchwidget.app.data.WidgetConfig
import com.nextmatchwidget.app.data.WidgetConfigStore
import com.nextmatchwidget.app.data.loadCustomTeams
import com.nextmatchwidget.app.data.loadTeamId
import com.nextmatchwidget.app.data.loadTeamType
import com.nextmatchwidget.app.ui.components.*
import com.nextmatchwidget.app.ui.screens.WIDGET_BG_COLORS
import com.nextmatchwidget.app.ui.theme.MatchlyColors
import com.nextmatchwidget.app.ui.theme.MatchlyIcons
import com.nextmatchwidget.app.ui.theme.MatchlyRadius
import com.nextmatchwidget.app.ui.theme.MatchlySpacing
import com.nextmatchwidget.app.ui.theme.MatchlyTheme
import kotlinx.coroutines.launch

/**
 * Ustawienia pojedynczego widgetu (2.3.0): drużyna, szablon, kolor tła i przezroczystość.
 * Otwierane przy dodawaniu widgetu, przez przytrzymanie widgetu → „Ustawienia widgetu”
 * oraz z Ustawień aplikacji (lista widgetów na ekranie).
 */
class WidgetConfigActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val appWidgetId = intent?.extras?.getInt(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
            ?: AppWidgetManager.INVALID_APPWIDGET_ID
        // Wyjście bez zapisu przy dodawaniu = widget nie zostaje dodany (zachowanie systemowe)
        setResult(Activity.RESULT_CANCELED, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId))
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) { finish(); return }
        androidx.core.view.WindowCompat.setDecorFitsSystemWindows(window, true)

        setContent {
            MatchlyTheme {
                WidgetConfigScreen(
                    appWidgetId = appWidgetId,
                    onDone = {
                        setResult(Activity.RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId))
                        finish()
                    },
                    onCancel = { finish() }
                )
            }
        }
    }

    override fun attachBaseContext(newBase: Context) {
        val lang = newBase.getSharedPreferences("matchly_settings", Context.MODE_PRIVATE).getString("language", "pl") ?: "pl"
        val config = newBase.resources.configuration
        config.setLocale(java.util.Locale(lang))
        super.attachBaseContext(newBase.createConfigurationContext(config))
    }

    companion object {
        fun intent(context: Context, appWidgetId: Int) = Intent(context, WidgetConfigActivity::class.java)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
    }
}

/** Drużyna do wyboru w widgecie: obserwowana (domyślnie) albo jedna z własnych. */
private data class TeamOption(val id: Int, val type: TeamType?, val title: String, val subtitle: String?)

@Composable
private fun WidgetConfigScreen(appWidgetId: Int, onDone: () -> Unit, onCancel: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    val isPremium = MatchPreferences.isPremium(context)
    val initial = remember { WidgetConfigStore.load(context, appWidgetId) }

    var teamId by remember { mutableStateOf(initial.teamId) }
    var teamType by remember { mutableStateOf(initial.teamType) }
    var template by remember { mutableStateOf(initial.template) }
    var bgColor by remember { mutableStateOf(initial.bgColor) }
    var transparency by remember { mutableStateOf(initial.transparency) }
    var logoTick by remember { mutableStateOf(0) }

    val favoriteId = loadTeamId(context)
    val favoriteName = remember {
        val custom = loadCustomTeams(context)
        (custom + ALL_TEAMS).firstOrNull { it.id == favoriteId }?.let {
            MatchPreferences.getCustomDisplayName(context, it.id) ?: it.name
        }
    }
    val options = remember {
        listOf(TeamOption(-1, null, context.getString(R.string.widget_cfg_team_followed),
            favoriteName ?: context.getString(R.string.widget_cfg_team_none))) +
            loadCustomTeams(context).filter { it.id != favoriteId || loadTeamType(context) != TeamType.CUSTOM }
                .map { TeamOption(it.id, TeamType.CUSTOM, it.name, it.league.ifBlank { null }) }
    }

    // Grafika (herb) wybranej drużyny — ta sama, co w Ustawieniach dla obserwowanej
    val logoTeamId = if (teamId == -1) favoriteId else teamId
    val logoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null && logoTeamId != -1) {
            MatchPreferences.saveCustomLogoFromUri(context, logoTeamId, uri)
            logoTick++
        }
    }
    val logoPath = remember(logoTeamId, logoTick) {
        if (logoTeamId != -1) MatchPreferences.getCustomLogoUri(context, logoTeamId) else null
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MatchlyColors.Background),
        contentPadding = PaddingValues(horizontal = MatchlySpacing.screenHorizontal, vertical = MatchlySpacing.s),
        verticalArrangement = Arrangement.spacedBy(MatchlySpacing.s)
    ) {
        item {
            MatchlyScreenTitle(stringResource(R.string.widget_cfg_title), onBack = onCancel)
            Text(stringResource(R.string.widget_cfg_sub), style = MaterialTheme.typography.bodySmall,
                color = MatchlyColors.TextSecondary)
        }

        // ── Odśwież teraz (zamiast ikony w widgecie) ──
        item {
            MatchlySecondaryButton(
                text = stringResource(R.string.widget_cfg_refresh_now),
                icon = MatchlyIcons.Refresh,
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    scope.launch {
                        val wait = manualRefresh(context)
                        if (wait > 0) {
                            android.widget.Toast.makeText(context,
                                context.getString(R.string.widget_cfg_refresh_wait, wait.toInt()),
                                android.widget.Toast.LENGTH_SHORT).show()
                        } else {
                            android.widget.Toast.makeText(context, R.string.widget_cfg_refresh_done,
                                android.widget.Toast.LENGTH_SHORT).show()
                            onDone()
                        }
                    }
                }
            )
        }

        // ── Drużyna ──
        item {
            MatchlySectionTitle(stringResource(R.string.widget_cfg_team), icon = MatchlyIcons.FavoriteFilled)
            MatchlyCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(MatchlySpacing.xs)) {
                options.forEachIndexed { i, opt ->
                    if (i > 0) HorizontalDivider(color = MatchlyColors.Border)
                    val selected = teamId == opt.id
                    MatchlyListItem(
                        title = opt.title,
                        subtitle = opt.subtitle,
                        icon = if (opt.id == -1) MatchlyIcons.FavoriteFilled else MatchlyIcons.Teams,
                        trailing = {
                            RadioButton(selected = selected, onClick = null,
                                colors = RadioButtonDefaults.colors(selectedColor = MatchlyColors.Gold))
                        },
                        onClick = { teamId = opt.id; teamType = opt.type }
                    )
                }
            }
            if (options.size == 1) {
                Text(stringResource(R.string.widget_cfg_team_hint), style = MaterialTheme.typography.bodySmall,
                    color = MatchlyColors.TextTertiary, modifier = Modifier.padding(top = MatchlySpacing.xs))
            }
        }

        // ── Szablon ──
        item {
            MatchlySectionTitle(stringResource(R.string.settings_widget_template), icon = MatchlyIcons.Widgets)
            MatchlySegmentedControl(
                options = listOf(
                    MatchlyIcons.Settings to stringResource(R.string.widget_cfg_as_app),
                    MatchlyIcons.Widgets to stringResource(R.string.settings_widget_template_classic),
                    MatchlyIcons.Premium to stringResource(R.string.settings_widget_template_v2),
                ),
                selectedIndex = when (template) { WidgetTemplate.CLASSIC -> 1; WidgetTemplate.V2 -> 2; else -> 0 },
                onSelect = { template = when (it) { 1 -> WidgetTemplate.CLASSIC; 2 -> WidgetTemplate.V2; else -> null } }
            )
        }

        // ── Kolor tła (Premium) ──
        item {
            MatchlySectionTitle(
                stringResource(R.string.settings_bg_color), icon = MatchlyIcons.Palette,
                action = { MatchlyPremiumBadge(stringResource(R.string.badge_premium)) }
            )
            MatchlyCard(Modifier.fillMaxWidth().alpha(if (isPremium) 1f else 0.6f)) {
                ColorChoice(
                    label = stringResource(R.string.widget_cfg_as_app_short),
                    color = null, selected = bgColor == null, enabled = isPremium
                ) { bgColor = null }
                Spacer(Modifier.height(MatchlySpacing.xs))
                Row(horizontalArrangement = Arrangement.spacedBy(MatchlySpacing.xs)) {
                    WIDGET_BG_COLORS.forEach { (colorInt, nameRes) ->
                        ColorChoice(
                            label = null, color = colorInt, selected = bgColor == colorInt, enabled = isPremium,
                            description = stringResource(nameRes), modifier = Modifier.weight(1f)
                        ) { bgColor = colorInt }
                    }
                }
                if (!isPremium) {
                    Spacer(Modifier.height(MatchlySpacing.xs))
                    Text(stringResource(R.string.settings_locked_premium), style = MaterialTheme.typography.bodySmall,
                        color = MatchlyColors.TextTertiary)
                }
            }
        }

        // ── Przezroczystość ──
        item {
            MatchlyCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    MatchlyIconBadge(MatchlyIcons.Palette)
                    Spacer(Modifier.width(MatchlySpacing.s))
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.widget_cfg_own_transparency), style = MaterialTheme.typography.titleSmall,
                            color = MatchlyColors.TextPrimary)
                        Text(
                            if (transparency == null) stringResource(R.string.widget_cfg_as_app_short)
                            else "${((transparency ?: 0f) * 100).toInt()}%",
                            style = MaterialTheme.typography.bodySmall, color = MatchlyColors.TextSecondary
                        )
                    }
                    MatchlySwitch(
                        checked = transparency != null,
                        onCheckedChange = { on -> transparency = if (on) MatchPreferences.bgTransparency(context) else null }
                    )
                }
                if (transparency != null) {
                    Slider(
                        value = transparency ?: 0.85f,
                        onValueChange = { transparency = it },
                        valueRange = 0.3f..1.0f,
                        colors = SliderDefaults.colors(
                            thumbColor = MatchlyColors.Gold,
                            activeTrackColor = MatchlyColors.Gold,
                            inactiveTrackColor = MatchlyColors.SurfaceHigh
                        )
                    )
                }
            }
        }

        // ── Grafika drużyny ──
        item {
            MatchlyCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(MatchlySpacing.xs)) {
                MatchlyListItem(
                    title = stringResource(R.string.settings_custom_logo),
                    subtitle = stringResource(
                        if (logoPath != null) R.string.widget_cfg_logo_set else R.string.widget_cfg_logo_default
                    ),
                    icon = MatchlyIcons.Football,
                    trailing = { MatchlyIcon(MatchlyIcons.ChevronRight, contentDescription = null) },
                    onClick = { if (logoTeamId != -1) logoLauncher.launch("image/*") }
                )
                if (logoPath != null) {
                    HorizontalDivider(color = MatchlyColors.Border)
                    MatchlyListItem(
                        title = stringResource(R.string.settings_custom_logo_remove),
                        subtitle = stringResource(R.string.widget_cfg_logo_remove_sub),
                        leading = { MatchlyIconBadge(MatchlyIcons.Delete, tint = MatchlyColors.Error) },
                        onClick = {
                            MatchPreferences.clearCustomLogo(context, logoTeamId)
                            logoTick++
                        }
                    )
                }
            }
        }

        item {
            Spacer(Modifier.height(MatchlySpacing.xs))
            MatchlyPrimaryButton(
                text = stringResource(R.string.widget_cfg_save),
                icon = MatchlyIcons.Refresh,
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    WidgetConfigStore.save(
                        context, appWidgetId,
                        WidgetConfig(teamId, teamType, template, bgColor, transparency)
                    )
                    scope.launch {
                        try { refreshAllMatchWidgets(context) } catch (e: Exception) { }
                        onDone()
                    }
                }
            )
            Spacer(Modifier.height(MatchlySpacing.xs))
            MatchlySecondaryButton(
                text = stringResource(R.string.common_cancel),
                modifier = Modifier.fillMaxWidth(),
                onClick = onCancel
            )
            Spacer(Modifier.height(MatchlySpacing.l))
        }
    }
}

@Composable
private fun ColorChoice(
    label: String?,
    color: Int?,
    selected: Boolean,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    description: String? = null,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(MatchlyRadius.s)
    Box(
        modifier = modifier
            .then(if (label != null) Modifier.fillMaxWidth() else Modifier)
            .height(44.dp)
            .clip(shape)
            .background(color?.let { Color(it.toLong() and 0xFFFFFFFFL) } ?: MatchlyColors.SurfaceHigh)
            .border(if (selected) 2.dp else 1.dp, if (selected) MatchlyColors.Gold else MatchlyColors.Border, shape)
            .clickable(enabled = enabled, role = Role.RadioButton, onClickLabel = description, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (label != null) {
            Text(label, style = MaterialTheme.typography.labelLarge,
                color = if (selected) MatchlyColors.Gold else MatchlyColors.TextSecondary)
        } else if (selected) {
            MatchlyIcon(MatchlyIcons.Check, contentDescription = description, tint = MatchlyColors.Gold, modifier = Modifier.size(18.dp))
        }
    }
}
