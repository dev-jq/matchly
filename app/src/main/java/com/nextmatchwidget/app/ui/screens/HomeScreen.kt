package com.nextmatchwidget.app.ui.screens

import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.nextmatchwidget.app.BuildConfig
import com.nextmatchwidget.app.R
import com.nextmatchwidget.app.data.MatchPreferences
import com.nextmatchwidget.app.data.Team
import com.nextmatchwidget.app.data.loadCustomMatches
import com.nextmatchwidget.app.repository.MatchRepository
import com.nextmatchwidget.app.repository.MatchResult
import com.nextmatchwidget.app.ui.components.*
import com.nextmatchwidget.app.ui.theme.MatchlyColors
import com.nextmatchwidget.app.ui.theme.MatchlyIcons
import com.nextmatchwidget.app.ui.theme.MatchlyRadius
import com.nextmatchwidget.app.ui.theme.MatchlySpacing
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

// Ekran główny (Matchly 2.0).

/** Następny mecz w formie gotowej do wyświetlenia. */
private data class NextMatchInfo(
    val opponent: String,
    val isHome: Boolean,
    val date: String,
    val time: String,
    val score: String? = null,     // wynik: zakończony (do 12 h) lub trwający mecz
    val live: Boolean = false,
)

private sealed interface NextMatchState {
    data object Loading : NextMatchState
    data class Found(val info: NextMatchInfo) : NextMatchState
    data object None : NextMatchState
    data object Offline : NextMatchState
}

@Composable
fun HomeScreen(
    favoriteTeam: Team?,
    customTeams: List<Team>,
    onNavigateToTeams: () -> Unit,
    onAddCustomTeam: () -> Unit,
    onNavigateToMatches: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onShowAd: () -> Unit = {},
    // Źródło najbliższego meczu — domyślnie repozytorium (to samo co widget); podmieniane w testach zrzutów ekranu
    loadNextMatch: suspend (android.content.Context) -> MatchResult = { MatchRepository(it).getNextMyTeamMatch() }
) {
    val context = LocalContext.current
    val locale = Locale(MatchPreferences.appLanguage(context))
    var showWidgetHowTo by remember { mutableStateOf(false) }

    // Następny mecz obserwowanej drużyny — to samo źródło i cache co widget
    var favoriteState by remember(favoriteTeam?.id) { mutableStateOf<NextMatchState>(NextMatchState.Loading) }
    var upcoming by remember(favoriteTeam?.id) { mutableStateOf<List<com.nextmatchwidget.app.model.Match>>(emptyList()) }
    LaunchedEffect(favoriteTeam?.id) {
        if (favoriteTeam == null) return@LaunchedEffect
        favoriteState = try {
            when (val result = loadNextMatch(context)) {
                is MatchResult.Success -> NextMatchState.Found(result.match.toInfo(favoriteTeam, locale))
                is MatchResult.NoInternet -> result.cachedMatch?.let { NextMatchState.Found(it.toInfo(favoriteTeam, locale)) }
                    ?: NextMatchState.Offline
                else -> NextMatchState.None
            }
        } catch (e: Exception) { NextMatchState.None }
        // Kilka najbliższych meczów — z cache (bez dodatkowych zapytań do API)
        upcoming = try { MatchRepository(context).upcomingMatches(favoriteTeam.id, favoriteTeam.type, 5) } catch (e: Exception) { emptyList() }
    }

    // Własne drużyny (lokalne terminarze) — przewijane w karcie, gdy jest ich kilka
    val scheduleTeams = customTeams.filter {
        !(favoriteTeam?.type == com.nextmatchwidget.app.data.TeamType.CUSTOM && it.id == favoriteTeam.id)
    }
    var customIndex by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    val customTeam = scheduleTeams.getOrNull(customIndex.coerceIn(0, (scheduleTeams.size - 1).coerceAtLeast(0)))
    val customNext = remember(customTeam?.id) {
        customTeam?.let { team ->
            val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            loadCustomMatches(context, team.id)
                .filter { it.date >= today }
                .sortedBy { "${it.date} ${it.time}" }
                .firstOrNull()
                ?.let { m ->
                    val isHome = m.homeTeam.equals(team.name, ignoreCase = true)
                    NextMatchInfo(
                        opponent = if (isHome) m.awayTeam else m.homeTeam,
                        isHome = isHome,
                        date = formatLocalDate(m.date, locale),
                        time = m.time
                    )
                }
        }
    }

    if (showWidgetHowTo) WidgetHowToDialog(onDismiss = { showWidgetHowTo = false })

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
            start = MatchlySpacing.screenHorizontal, end = MatchlySpacing.screenHorizontal,
            top = MatchlySpacing.l, bottom = MatchlySpacing.xl
        ),
        verticalArrangement = Arrangement.spacedBy(MatchlySpacing.l)
    ) {
        item { MatchlyBrandHeader() }

        item {
            Column {
                Text(stringResource(R.string.home_greeting), style = MaterialTheme.typography.headlineMedium,
                    color = MatchlyColors.TextPrimary)
                Text(stringResource(R.string.home_greeting_sub), style = MaterialTheme.typography.bodyMedium,
                    color = MatchlyColors.TextSecondary)
            }
        }

        // Dwie karty: obserwowana drużyna + własny terminarz
        item {
            Row(
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(MatchlySpacing.s)
            ) {
                TeamCard(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    label = stringResource(R.string.home_followed_team),
                    icon = MatchlyIcons.FavoriteFilled,
                    highlighted = favoriteTeam != null,
                    onClick = onNavigateToTeams
                ) {
                    if (favoriteTeam == null) {
                        EmptyCardBody(
                            message = stringResource(R.string.home_no_team),
                            action = stringResource(R.string.home_choose_team),
                            onAction = onNavigateToTeams
                        )
                    } else {
                        TeamTitle(favoriteTeam.name, "${favoriteTeam.country} ${favoriteTeam.league}".trim())
                        Spacer(Modifier.weight(1f))
                        when (val s = favoriteState) {
                            NextMatchState.Loading -> SmallNote(stringResource(R.string.home_loading))
                            NextMatchState.None -> SmallNote(stringResource(R.string.home_no_matches))
                            NextMatchState.Offline -> SmallNote(stringResource(R.string.home_offline))
                            is NextMatchState.Found -> NextMatchBlock(s.info)
                        }
                    }
                }

                TeamCard(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    label = stringResource(if (customTeam != null) R.string.home_own_schedule else R.string.home_own_team),
                    icon = MatchlyIcons.Calendar,
                    highlighted = false,
                    onClick = if (customTeam != null) onNavigateToMatches else onAddCustomTeam
                ) {
                    if (customTeam == null) {
                        EmptyCardBody(
                            message = stringResource(R.string.home_own_team_desc),
                            action = stringResource(R.string.home_add),
                            onAction = onAddCustomTeam
                        )
                    } else {
                        val count = scheduleTeams.size
                        Column(
                            Modifier.weight(1f).fillMaxWidth().pointerInput(count) {
                                var total = 0f
                                detectHorizontalDragGestures(
                                    onDragEnd = {
                                        if (total < -40f) customIndex = (customIndex + 1) % count
                                        else if (total > 40f) customIndex = (customIndex - 1 + count) % count
                                        total = 0f
                                    },
                                    onDragCancel = { total = 0f }
                                ) { _, dragAmount -> total += dragAmount }
                            }
                        ) {
                            TeamTitle(customTeam.name, customTeam.league)
                            Spacer(Modifier.weight(1f))
                            if (customNext != null) NextMatchBlock(customNext)
                            else SmallNote(stringResource(R.string.home_no_matches))
                        }
                        if (count > 1) {
                            PageDots(count, customIndex.coerceIn(0, count - 1)) { customIndex = it }
                        }
                    }
                }
            }
        }

        // Najbliższe mecze obserwowanej drużyny
        if (favoriteTeam != null && upcoming.isNotEmpty()) {
            item {
                MatchlySectionTitle(stringResource(R.string.home_upcoming), icon = MatchlyIcons.Calendar)
                MatchlyCard(Modifier.fillMaxWidth(), contentPadding = androidx.compose.foundation.layout.PaddingValues(MatchlySpacing.xs)) {
                    upcoming.forEachIndexed { i, m ->
                        if (i > 0) androidx.compose.material3.HorizontalDivider(color = MatchlyColors.Border)
                        UpcomingRow(m, locale)
                    }
                }
            }
        }

        // Szybkie akcje
        item {
            val actions = listOf(
                Triple(MatchlyIcons.Event, R.string.home_action_add_match) {
                    if (customTeam != null || favoriteTeam != null) onNavigateToMatches() else onAddCustomTeam()
                },
                Triple(MatchlyIcons.Add, R.string.home_action_add_team, onNavigateToTeams),
                Triple(MatchlyIcons.Widgets, R.string.home_action_widgets) { showWidgetHowTo = true },
                Triple(MatchlyIcons.Settings, R.string.home_action_settings, onNavigateToSettings),
            )
            Column(verticalArrangement = Arrangement.spacedBy(MatchlySpacing.s)) {
                actions.chunked(2).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(MatchlySpacing.s)) {
                        row.forEach { (icon, label, action) ->
                            QuickAction(icon, stringResource(label), action, Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // Reklama (tylko Free)
        if (!MatchPreferences.isPremium(context)) {
            item {
                AndroidView(
                    modifier = Modifier
                        .fillMaxWidth()
                        .wrapContentHeight()
                        .clip(RoundedCornerShape(MatchlyRadius.m)),
                    factory = { ctx ->
                        com.google.android.gms.ads.AdView(ctx).apply {
                            setAdSize(com.google.android.gms.ads.AdSize.MEDIUM_RECTANGLE)
                            adUnitId = BuildConfig.ADMOB_BANNER_ID
                            loadAd(com.google.android.gms.ads.AdRequest.Builder().build())
                        }
                    }
                )
            }
        }
    }
}

// ── Elementy ekranu głównego ──────────────────────────────────

@Composable
private fun TeamCard(
    modifier: Modifier,
    label: String,
    @DrawableRes icon: Int,
    highlighted: Boolean,
    onClick: () -> Unit,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    MatchlyCard(modifier = modifier.heightIn(min = 196.dp), onClick = onClick, highlighted = highlighted) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            MatchlyIcon(icon, contentDescription = null, tint = MatchlyColors.Gold, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(MatchlySpacing.xxs + 2.dp))
            Text(label.uppercase(), style = MaterialTheme.typography.labelSmall, color = MatchlyColors.TextSecondary,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.height(MatchlySpacing.s))
        Column(Modifier.weight(1f)) { content() }
    }
}

@Composable
private fun TeamTitle(name: String, subtitle: String) {
    Text(name, style = MaterialTheme.typography.titleMedium, color = MatchlyColors.TextPrimary,
        maxLines = 2, overflow = TextOverflow.Ellipsis)
    if (subtitle.isNotBlank()) {
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MatchlyColors.TextSecondary,
            maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Kropki przełączania drużyn (dotknięcie = wybór). */
@Composable
private fun PageDots(count: Int, selected: Int, onSelect: (Int) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = MatchlySpacing.xs),
        horizontalArrangement = Arrangement.Center
    ) {
        repeat(count) { i ->
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clickable(role = androidx.compose.ui.semantics.Role.Tab) { onSelect(i) },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    Modifier
                        .size(if (i == selected) 8.dp else 6.dp)
                        .clip(androidx.compose.foundation.shape.CircleShape)
                        .background(if (i == selected) MatchlyColors.Gold else MatchlyColors.Border)
                )
            }
        }
    }
}

@Composable
private fun UpcomingRow(m: com.nextmatchwidget.app.model.Match, locale: Locale) {
    val context = LocalContext.current
    val start = MatchRepository.parseUtc(m.utcDate)
    val whenText = start?.let { SimpleDateFormat("EEE, d MMM · HH:mm", locale).format(Date(it)) } ?: ""
    MatchlyListItem(
        title = "${m.homeTeam} – ${m.awayTeam}",
        subtitle = listOf(whenText, com.nextmatchwidget.app.api.translateCompetition(m.competition, MatchPreferences.appLanguage(context)) ?: m.competition)
            .filter { it.isNotBlank() }.joinToString(" · "),
        icon = MatchlyIcons.Event,
        trailing = {
            if (start != null) {
                androidx.compose.material3.IconButton(onClick = {
                    com.nextmatchwidget.app.data.CalendarExport.addMatch(context, m.homeTeam, m.awayTeam, start, m.competition)
                }) {
                    MatchlyIcon(MatchlyIcons.CalendarAdd, contentDescription = stringResource(R.string.calendar_add), tint = MatchlyColors.Gold)
                }
            }
        }
    )
}

@Composable
private fun NextMatchBlock(info: NextMatchInfo) {
    Spacer(Modifier.height(MatchlySpacing.s))
    Text(
        stringResource(when { info.live -> R.string.home_live; info.score != null -> R.string.home_result; else -> R.string.home_next_match }),
        style = MaterialTheme.typography.labelSmall, color = if (info.live) MatchlyColors.Gold else MatchlyColors.TextTertiary
    )
    Text(
        stringResource(R.string.home_vs, info.opponent),
        style = MaterialTheme.typography.bodyMedium, color = MatchlyColors.TextPrimary,
        maxLines = 1, overflow = TextOverflow.Ellipsis
    )
    Spacer(Modifier.height(MatchlySpacing.xxs))
    Row(verticalAlignment = Alignment.CenterVertically) {
        MatchlyIcon(MatchlyIcons.Event, contentDescription = null, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(MatchlySpacing.xxs))
        Text(info.date, style = MaterialTheme.typography.bodySmall, color = MatchlyColors.TextSecondary, maxLines = 1)
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        MatchlyIcon(MatchlyIcons.Schedule, contentDescription = null, tint = MatchlyColors.Gold, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(MatchlySpacing.xxs))
        Text(info.score ?: info.time, style = MaterialTheme.typography.titleMedium, color = MatchlyColors.Gold)
        Spacer(Modifier.width(MatchlySpacing.xs))
        Text(
            stringResource(if (info.isHome) R.string.home_home else R.string.home_away),
            style = MaterialTheme.typography.labelSmall, color = MatchlyColors.TextTertiary
        )
    }
}

@Composable
private fun androidx.compose.foundation.layout.ColumnScope.EmptyCardBody(message: String, action: String, onAction: () -> Unit) {
    Text(message, style = MaterialTheme.typography.bodyMedium, color = MatchlyColors.TextSecondary)
    Spacer(Modifier.weight(1f))
    Spacer(Modifier.height(MatchlySpacing.s))
    MatchlyPrimaryButton(action, onAction, modifier = Modifier.fillMaxWidth())
}

@Composable
private fun SmallNote(text: String) {
    Spacer(Modifier.height(MatchlySpacing.s))
    Text(text, style = MaterialTheme.typography.bodySmall, color = MatchlyColors.TextSecondary)
}

@Composable
private fun QuickAction(@DrawableRes icon: Int, label: String, onClick: () -> Unit, modifier: Modifier) {
    MatchlyCard(
        modifier = modifier,
        onClick = onClick,
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
            horizontal = MatchlySpacing.s, vertical = MatchlySpacing.m
        )
    ) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            MatchlyIcon(icon, contentDescription = null, tint = MatchlyColors.Gold)
            Spacer(Modifier.height(MatchlySpacing.xs))
            Text(label, style = MaterialTheme.typography.titleSmall, color = MatchlyColors.TextPrimary, maxLines = 1,
                overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun WidgetHowToDialog(onDismiss: () -> Unit) {
    val steps = listOf(
        MatchlyIcons.Home to R.string.widget_howto_step1,
        MatchlyIcons.Widgets to R.string.widget_howto_step2,
        MatchlyIcons.Search to R.string.widget_howto_step3,
        MatchlyIcons.Check to R.string.widget_howto_step4,
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MatchlyColors.Surface,
        title = { Text(stringResource(R.string.widget_howto_title), style = MaterialTheme.typography.titleLarge,
            color = MatchlyColors.TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(MatchlySpacing.s)) {
                steps.forEachIndexed { i, (icon, text) ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        MatchlyIconBadge(icon)
                        Spacer(Modifier.width(MatchlySpacing.s))
                        Text("${i + 1}. ${stringResource(text)}", style = MaterialTheme.typography.bodyMedium,
                            color = MatchlyColors.TextPrimary)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.common_close), color = MatchlyColors.Gold)
            }
        }
    )
}

// ── Formatowanie dat ──────────────────────────────────────────

private fun com.nextmatchwidget.app.model.Match.toInfo(team: Team, locale: Locale): NextMatchInfo {
    val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
    val date = try { parser.parse(utcDate) } catch (e: Exception) { null }
    val isHome = homeTeam.contains(team.name, ignoreCase = true) ||
        team.name.contains(homeTeam, ignoreCase = true) ||
        (team.shortName.isNotBlank() && homeTeam.contains(team.shortName, ignoreCase = true))
    val live = status == com.nextmatchwidget.app.model.MatchStatus.LIVE || status == com.nextmatchwidget.app.model.MatchStatus.PAUSED
    val showScore = live || status == com.nextmatchwidget.app.model.MatchStatus.FINISHED
    return NextMatchInfo(
        opponent = if (isHome) awayTeam else homeTeam,
        isHome = isHome,
        date = date?.let { SimpleDateFormat("EEE, d MMM", locale).format(it) } ?: "",
        time = date?.let { SimpleDateFormat("HH:mm", locale).format(it) } ?: "",
        score = if (showScore && homeScore != null && awayScore != null) "$homeScore:$awayScore" else null,
        live = live
    )
}

private fun formatLocalDate(isoDate: String, locale: Locale): String = try {
    val d = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(isoDate)
    if (d != null) SimpleDateFormat("EEE, d MMM", locale).format(d) else isoDate
} catch (e: Exception) { isoDate }
