package com.nextmatchwidget.app.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import kotlinx.coroutines.launch
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nextmatchwidget.app.R
import com.nextmatchwidget.app.data.CustomMatch
import com.nextmatchwidget.app.data.MatchPreferences
import com.nextmatchwidget.app.data.Team
import com.nextmatchwidget.app.data.loadCustomMatches
import com.nextmatchwidget.app.data.loadTeamId
import com.nextmatchwidget.app.data.saveCustomMatches
import com.nextmatchwidget.app.ui.components.*
import com.nextmatchwidget.app.ui.theme.MatchlyColors
import com.nextmatchwidget.app.ui.theme.MatchlyIcons
import com.nextmatchwidget.app.ui.theme.MatchlyRadius
import com.nextmatchwidget.app.ui.theme.MatchlySpacing
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// Terminarz własnej drużyny (Matchly 2.0). Zapis danych i limity bez zmian względem 1.0.

@Composable
fun MatchesScreen(
    customTeams: List<Team>,      // drużyny z terminarzem: obserwowany klub (mecze dodawane ręcznie) + własne drużyny
    onMenuToggle: () -> Unit = {},
    onShowAd: () -> Unit = {},
    onNavigateToPremium: () -> Unit = {}
) {
    val context = LocalContext.current
    val isPremium = MatchPreferences.isPremium(context)
    val matchLimit = if (isPremium) 50 else 5
    var selectedIndex by remember(customTeams.map { it.id }) { mutableStateOf(0) }
    val selectedTeam = customTeams.getOrNull(selectedIndex) ?: customTeams.firstOrNull()
    val teamId = selectedTeam?.id ?: -1
    var matches by remember(teamId) {
        mutableStateOf(if (teamId != -1) loadCustomMatches(context, teamId) else emptyList())
    }
    var showAddDialog by remember { mutableStateOf(false) }
    var editMatch by remember { mutableStateOf<CustomMatch?>(null) }
    var deleteMatch by remember { mutableStateOf<CustomMatch?>(null) }
    var showLimitDialog by remember { mutableStateOf(false) }
    var importResult by remember { mutableStateOf<Pair<Int, Int>?>(null) }   // zaimportowane, pominięte
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val atLimit = matches.size >= matchLimit

    // Po każdej zmianie terminarza: przypomnienie i widgety (bez zapytań do API, jeśli cache świeży)
    val afterChange: (List<CustomMatch>) -> Unit = { updated ->
        matches = updated
        saveCustomMatches(context, teamId, updated)
        selectedTeam?.let { t ->
            com.nextmatchwidget.app.reminders.MatchReminders.schedule(
                context, t.id, com.nextmatchwidget.app.repository.MatchRepository(context).nextUpcoming(t.id, t.type)
            )
        }
        scope.launch { try { com.nextmatchwidget.app.widget.WidgetTemplate.updateAllWidgets(context) } catch (e: Exception) { } }
    }

    // Import terminarza z pliku .ics
    val icsLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val team = selectedTeam ?: return@rememberLauncherForActivityResult
        if (uri == null) return@rememberLauncherForActivityResult
        val text = try {
            context.contentResolver.openInputStream(uri)?.use { it.bufferedReader().readText() }
        } catch (e: Exception) { null }
        if (text == null) { importResult = 0 to 0; return@rememberLauncherForActivityResult }
        val events = com.nextmatchwidget.app.data.IcsParser.parseEvents(text)
        val parsed = com.nextmatchwidget.app.data.IcsParser.toMatches(events, team.league)
        val now = System.currentTimeMillis()
        val existingKeys = matches.map { "${it.date}|${it.homeTeam.lowercase()}|${it.awayTeam.lowercase()}" }.toMutableSet()
        val added = mutableListOf<CustomMatch>()
        var capacity = matchLimit - matches.size
        parsed.filter { it.startMillis + 2 * 60 * 60 * 1000L >= now }.sortedBy { it.startMillis }.forEach { p ->
            val key = "${p.date}|${p.homeTeam.lowercase()}|${p.awayTeam.lowercase()}"
            if (capacity > 0 && key !in existingKeys) {
                existingKeys += key
                added += CustomMatch(
                    id = now + added.size, homeTeam = p.homeTeam, awayTeam = p.awayTeam,
                    date = p.date, time = p.time, competition = p.competition, tvChannel = "", teamId = team.id
                )
                capacity--
            }
        }
        if (added.isNotEmpty()) afterChange(matches + added)
        importResult = added.size to (events.size - added.size).coerceAtLeast(0)
    }
    val onAdd: () -> Unit = { if (atLimit) showLimitDialog = true else showAddDialog = true }

    if (showAddDialog || editMatch != null) {
        AddMatchDialog(
            teamName = selectedTeam?.name ?: "",
            teamId = teamId,
            existingMatch = editMatch,
            onDismiss = { showAddDialog = false; editMatch = null },
            onSave = { match ->
                onShowAd()
                val updated = if (editMatch != null) matches.map { if (it.id == match.id) match else it }
                else matches + match
                afterChange(updated)
                showAddDialog = false
                editMatch = null
            }
        )
    }

    deleteMatch?.let { toDelete ->
        MatchlyDialog(
            title = stringResource(R.string.matches_delete_title),
            icon = MatchlyIcons.Delete,
            message = "${toDelete.homeTeam} vs ${toDelete.awayTeam}",
            onDismissRequest = { deleteMatch = null },
            dismissText = stringResource(R.string.common_cancel),
            confirmText = stringResource(R.string.common_remove),
            destructive = true,
            onConfirm = {
                afterChange(matches.filter { it.id != toDelete.id })
                deleteMatch = null
            }
        )
    }

    importResult?.let { (imported, skipped) ->
        MatchlyDialog(
            title = stringResource(R.string.ics_result_title),
            icon = MatchlyIcons.FileOpen,
            message = if (imported == 0 && skipped == 0) stringResource(R.string.ics_result_empty)
                else stringResource(R.string.ics_result_msg, imported, skipped),
            onDismissRequest = { importResult = null },
            confirmText = stringResource(R.string.common_ok),
            onConfirm = { importResult = null }
        )
    }

    if (showLimitDialog) {
        MatchlyDialog(
            title = stringResource(R.string.matches_limit_title),
            icon = MatchlyIcons.Premium,
            message = stringResource(R.string.matches_limit_msg),
            onDismissRequest = { showLimitDialog = false },
            dismissText = stringResource(R.string.common_ok),
            confirmText = if (!isPremium) stringResource(R.string.more_premium) else null,
            onConfirm = if (!isPremium) ({ showLimitDialog = false; onNavigateToPremium() }) else null
        )
    }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = MatchlySpacing.screenHorizontal, end = MatchlySpacing.screenHorizontal,
                top = MatchlySpacing.xs, bottom = 96.dp
            ),
            verticalArrangement = Arrangement.spacedBy(MatchlySpacing.s)
        ) {
            item { MatchlyScreenTitle(stringResource(R.string.matches_title)) }

            // Wybór drużyny, gdy jest obserwowany klub i własna drużyna
            if (customTeams.size in 2..3) {
                item {
                    MatchlySegmentedControl(
                        options = customTeams.map {
                            (if (it.type == com.nextmatchwidget.app.data.TeamType.CUSTOM) MatchlyIcons.Teams else MatchlyIcons.FavoriteFilled) to it.shortName
                        },
                        selectedIndex = selectedIndex.coerceIn(0, customTeams.lastIndex),
                        onSelect = { selectedIndex = it }
                    )
                }
            } else if (customTeams.size > 3) {
                // Więcej drużyn (Premium: do 5 własnych) — przewijany rząd
                item {
                    TeamChipsRow(customTeams, selectedIndex.coerceIn(0, customTeams.lastIndex)) { selectedIndex = it }
                }
            }

            val team = selectedTeam
            if (team != null) {
                item { TeamSummaryCard(team, matches.size, matchLimit, isPremium) }
                item {
                    MatchlySecondaryButton(
                        text = stringResource(R.string.ics_import),
                        icon = MatchlyIcons.FileOpen,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            if (atLimit) showLimitDialog = true
                            else icsLauncher.launch(arrayOf("text/calendar", "text/x-vcalendar", "application/ics", "application/octet-stream", "text/plain"))
                        }
                    )
                }
                if (team.type != com.nextmatchwidget.app.data.TeamType.CUSTOM) {
                    item {
                        Row(verticalAlignment = Alignment.Top, modifier = Modifier.padding(horizontal = MatchlySpacing.xxs)) {
                            MatchlyIcon(MatchlyIcons.Info, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(MatchlySpacing.xs))
                            Text(stringResource(R.string.matches_club_info), style = MaterialTheme.typography.bodySmall,
                                color = MatchlyColors.TextSecondary)
                        }
                    }
                }

                if (matches.isEmpty()) {
                    item {
                        MatchlyCard(Modifier.fillMaxWidth()) {
                            MatchlyEmptyState(
                                icon = MatchlyIcons.Calendar,
                                title = stringResource(R.string.matches_none_title),
                                message = stringResource(R.string.matches_none_msg),
                                actionText = stringResource(R.string.matches_add),
                                onAction = onAdd
                            )
                        }
                    }
                } else {
                    item {
                        Spacer(Modifier.height(MatchlySpacing.xs))
                        MatchlySectionTitle(stringResource(R.string.matches_section_upcoming), icon = MatchlyIcons.Event)
                        Text(stringResource(R.string.matches_long_press_hint), style = MaterialTheme.typography.bodySmall,
                            color = MatchlyColors.TextTertiary)
                    }
                    items(matches.sortedBy { "${it.date} ${it.time}" }) { match ->
                        MatchListItem(
                            match = match,
                            teamName = team.name,
                            showTv = isPremium,
                            onEdit = { editMatch = it },
                            onDelete = { deleteMatch = it },
                            onAddToCalendar = { m ->
                                val start = try {
                                    SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).parse("${m.date} ${m.time}")?.time
                                } catch (e: Exception) { null }
                                if (start != null) com.nextmatchwidget.app.data.CalendarExport.addMatch(
                                    context, m.homeTeam, m.awayTeam, start, m.competition)
                            }
                        )
                    }
                }
            }
        }

        if (selectedTeam != null) {
            FloatingActionButton(
                onClick = onAdd,
                containerColor = if (atLimit) MatchlyColors.SurfaceHigh else MatchlyColors.Gold,
                contentColor = if (atLimit) MatchlyColors.Gold else MatchlyColors.OnGold,
                shape = CircleShape,
                modifier = Modifier.align(Alignment.BottomEnd).padding(MatchlySpacing.l)
            ) {
                Icon(
                    painterResource(if (atLimit) MatchlyIcons.Premium else MatchlyIcons.Add),
                    contentDescription = stringResource(if (atLimit) R.string.matches_limit_title else R.string.matches_add)
                )
            }
        }
    }
}

@Composable
private fun TeamSummaryCard(team: Team, count: Int, limit: Int, isPremium: Boolean) {
    val progress = (count.toFloat() / limit).coerceIn(0f, 1f)
    val full = count >= limit
    MatchlyCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(MatchlyColors.GoldSoft)
                    .border(1.dp, MatchlyColors.Gold.copy(alpha = 0.5f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(team.shortName.take(3).uppercase(), style = MaterialTheme.typography.labelMedium, color = MatchlyColors.Gold)
            }
            Spacer(Modifier.width(MatchlySpacing.s))
            Column(Modifier.weight(1f)) {
                Text(team.name, style = MaterialTheme.typography.titleMedium, color = MatchlyColors.TextPrimary,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${team.country} ${team.league}".trim(), style = MaterialTheme.typography.bodySmall,
                    color = MatchlyColors.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Spacer(Modifier.height(MatchlySpacing.m))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.matches_counter, count, limit), style = MaterialTheme.typography.labelLarge,
                color = if (full) MatchlyColors.Error else MatchlyColors.Gold)
            Spacer(Modifier.width(MatchlySpacing.s))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.weight(1f).height(6.dp).clip(RoundedCornerShape(3.dp)),
                color = if (full) MatchlyColors.Error else MatchlyColors.Gold,
                trackColor = MatchlyColors.SurfaceHigh,
                drawStopIndicator = {}
            )
        }
        Spacer(Modifier.height(MatchlySpacing.xs))
        Text(
            if (full && !isPremium) stringResource(R.string.matches_limit_reached) + " " + stringResource(R.string.matches_limit_info)
            else stringResource(R.string.matches_limit_info),
            style = MaterialTheme.typography.bodySmall,
            color = if (full && !isPremium) MatchlyColors.Error else MatchlyColors.TextTertiary
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MatchListItem(
    match: CustomMatch,
    teamName: String,
    showTv: Boolean,
    onEdit: (CustomMatch) -> Unit,
    onDelete: (CustomMatch) -> Unit,
    onAddToCalendar: ((CustomMatch) -> Unit)? = null
) {
    val locale = Locale(MatchPreferences.appLanguage(LocalContext.current))
    val date = remember(match.date) {
        try { SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(match.date) } catch (e: Exception) { null }
    }
    val isAway = match.awayTeam.equals(teamName, ignoreCase = true)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(MatchlyRadius.l))
            .background(MatchlyColors.Surface)
            .border(1.dp, MatchlyColors.Border, RoundedCornerShape(MatchlyRadius.l))
            .combinedClickable(
                role = Role.Button,
                onLongClickLabel = stringResource(R.string.matches_delete_title),
                onClick = { onEdit(match) },
                onLongClick = { onDelete(match) }
            )
            .padding(MatchlySpacing.s),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Blok daty
        Column(
            modifier = Modifier
                .width(56.dp)
                .clip(RoundedCornerShape(MatchlyRadius.m))
                .background(MatchlyColors.SurfaceHigh)
                .padding(vertical = MatchlySpacing.xs),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(date?.let { SimpleDateFormat("EEE", locale).format(it) } ?: "",
                style = MaterialTheme.typography.labelSmall, color = MatchlyColors.TextSecondary, maxLines = 1)
            Text(date?.let { SimpleDateFormat("d", locale).format(it) } ?: "–",
                style = MaterialTheme.typography.headlineSmall, color = MatchlyColors.TextPrimary)
            Text(date?.let { SimpleDateFormat("MMM", locale).format(it) } ?: match.date,
                style = MaterialTheme.typography.labelSmall, color = MatchlyColors.TextSecondary, maxLines = 1)
        }
        Spacer(Modifier.width(MatchlySpacing.s))
        Column(Modifier.weight(1f)) {
            Text("${match.homeTeam} vs ${match.awayTeam}", style = MaterialTheme.typography.titleSmall,
                color = MatchlyColors.TextPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(match.competition, style = MaterialTheme.typography.bodySmall, color = MatchlyColors.TextSecondary,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(MatchlySpacing.xxs))
            Row(verticalAlignment = Alignment.CenterVertically) {
                MatchlyIcon(MatchlyIcons.Schedule, contentDescription = null, tint = MatchlyColors.Gold, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(MatchlySpacing.xxs))
                Text(match.time, style = MaterialTheme.typography.labelLarge, color = MatchlyColors.Gold)
                Spacer(Modifier.width(MatchlySpacing.s))
                MatchlyIcon(if (isAway) MatchlyIcons.Plane else MatchlyIcons.Home, contentDescription = null,
                    modifier = Modifier.size(14.dp))
                if (showTv && match.tvChannel.isNotBlank() && match.tvChannel != "-") {
                    Spacer(Modifier.width(MatchlySpacing.s))
                    MatchlyIcon(MatchlyIcons.Tv, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(MatchlySpacing.xxs))
                    Text(match.tvChannel, style = MaterialTheme.typography.bodySmall, color = MatchlyColors.TextSecondary,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        if (onAddToCalendar != null) {
            IconButton(onClick = { onAddToCalendar(match) }) {
                MatchlyIcon(MatchlyIcons.CalendarAdd, contentDescription = stringResource(R.string.calendar_add))
            }
        }
        IconButton(onClick = { onEdit(match) }) {
            MatchlyIcon(MatchlyIcons.Edit, contentDescription = stringResource(R.string.matches_edit))
        }
    }
}

@Composable
private fun TeamChipsRow(teams: List<Team>, selected: Int, onSelect: (Int) -> Unit) {
    androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(MatchlySpacing.xs)) {
        items(teams.size) { i ->
            val team = teams[i]
            val isSelected = i == selected
            Row(
                modifier = Modifier
                    .height(40.dp)
                    .clip(RoundedCornerShape(MatchlyRadius.s))
                    .background(if (isSelected) MatchlyColors.Gold else MatchlyColors.SurfaceHigh)
                    .border(1.dp, if (isSelected) MatchlyColors.Gold else MatchlyColors.Border, RoundedCornerShape(MatchlyRadius.s))
                    .clickable(role = Role.RadioButton) { onSelect(i) }
                    .padding(horizontal = MatchlySpacing.s),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    painterResource(if (team.type == com.nextmatchwidget.app.data.TeamType.CUSTOM) MatchlyIcons.Teams else MatchlyIcons.FavoriteFilled),
                    contentDescription = null,
                    tint = if (isSelected) MatchlyColors.OnGold else MatchlyColors.TextSecondary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(MatchlySpacing.xxs))
                Text(team.shortName, style = MaterialTheme.typography.labelLarge,
                    color = if (isSelected) MatchlyColors.OnGold else MatchlyColors.TextSecondary)
            }
        }
    }
}

// ── Formularz meczu ───────────────────────────────────────────

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun AddMatchDialog(
    teamName: String,
    teamId: Int = -1,
    existingMatch: CustomMatch? = null,
    onDismiss: () -> Unit,
    onSave: (CustomMatch) -> Unit
) {
    val context = LocalContext.current
    @Suppress("NAME_SHADOWING")
    val teamId = if (teamId != -1) teamId else loadTeamId(context)
    val isPremium = MatchPreferences.isPremium(context)
    val locale = Locale(MatchPreferences.appLanguage(context))

    // Przy edycji formularz startuje z danymi meczu (w 1.0 rywal i typ meczu były czyszczone)
    val startsAway = existingMatch != null && existingMatch.awayTeam.equals(teamName, ignoreCase = true)
    var isHome by remember { mutableStateOf(!startsAway) }
    var rival by remember {
        mutableStateOf(
            when {
                existingMatch == null -> ""
                startsAway -> existingMatch.homeTeam
                else -> existingMatch.awayTeam
            }
        )
    }
    var rivalError by remember { mutableStateOf(false) }
    var competition by remember { mutableStateOf(existingMatch?.competition ?: "") }
    var tvChannel by remember { mutableStateOf(existingMatch?.tvChannel?.takeIf { it != "-" } ?: "") }

    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    val initialMillis = remember {
        existingMatch?.date?.let {
            try { SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).parse(it)?.time } catch (e: Exception) { null }
        } ?: System.currentTimeMillis()
    }
    val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
    val initialHour = existingMatch?.time?.substringBefore(":")?.toIntOrNull() ?: 20
    val initialMinute = existingMatch?.time?.substringAfter(":")?.toIntOrNull() ?: 0
    val timePickerState = rememberTimePickerState(initialHour = initialHour, initialMinute = initialMinute, is24Hour = true)

    val selectedDate by remember(datePickerState.selectedDateMillis) {
        derivedStateOf {
            datePickerState.selectedDateMillis?.let {
                SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(it))
            } ?: existingMatch?.date ?: ""
        }
    }
    val selectedDateDisplay = datePickerState.selectedDateMillis?.let {
        SimpleDateFormat("EEE, d MMM yyyy", locale).format(Date(it))
    }
    val selectedTime = String.format(Locale.US, "%02d:%02d", timePickerState.hour, timePickerState.minute)

    if (showDatePicker) {
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = { showDatePicker = false }) { Text(stringResource(R.string.common_ok), color = MatchlyColors.Gold) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text(stringResource(R.string.common_cancel), color = MatchlyColors.TextSecondary) }
            },
            colors = DatePickerDefaults.colors(containerColor = MatchlyColors.Surface)
        ) {
            DatePicker(
                state = datePickerState,
                colors = DatePickerDefaults.colors(
                    containerColor = MatchlyColors.Surface,
                    selectedDayContainerColor = MatchlyColors.Gold,
                    selectedDayContentColor = MatchlyColors.OnGold,
                    todayDateBorderColor = MatchlyColors.Gold,
                    todayContentColor = MatchlyColors.Gold,
                )
            )
        }
    }

    if (showTimePicker) {
        MatchlyDialog(
            title = stringResource(R.string.match_form_choose_time),
            onDismissRequest = { showTimePicker = false },
            dismissText = stringResource(R.string.common_cancel),
            confirmText = stringResource(R.string.common_ok),
            onConfirm = { showTimePicker = false }
        ) {
            TimePicker(
                state = timePickerState,
                modifier = Modifier.align(Alignment.CenterHorizontally),
                colors = TimePickerDefaults.colors(
                    clockDialColor = MatchlyColors.SurfaceHigh,
                    selectorColor = MatchlyColors.Gold,
                    timeSelectorSelectedContainerColor = MatchlyColors.GoldSoft,
                    timeSelectorSelectedContentColor = MatchlyColors.Gold,
                    timeSelectorUnselectedContainerColor = MatchlyColors.SurfaceHigh,
                    timeSelectorUnselectedContentColor = MatchlyColors.TextPrimary,
                )
            )
        }
    }

    val rivalLabel = rival.ifBlank { stringResource(R.string.match_form_rival_placeholder) }
    val defaultCompetition = stringResource(R.string.match_form_default_competition)

    MatchlyDialog(
        title = stringResource(if (existingMatch != null) R.string.matches_edit else R.string.matches_add),
        icon = MatchlyIcons.Event,
        onDismissRequest = onDismiss,
        dismissText = stringResource(R.string.common_cancel),
        confirmText = stringResource(R.string.common_save),
        onConfirm = {
            rivalError = rival.isBlank()
            if (!rivalError && selectedDate.isNotEmpty()) {
                onSave(
                    CustomMatch(
                        id = existingMatch?.id ?: System.currentTimeMillis(),
                        homeTeam = if (isHome) teamName else rival.trim(),
                        awayTeam = if (isHome) rival.trim() else teamName,
                        date = selectedDate,
                        time = selectedTime,
                        competition = competition.trim().ifBlank { defaultCompetition },
                        tvChannel = tvChannel.trim().ifBlank { "-" },
                        teamId = teamId
                    )
                )
            }
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(MatchlySpacing.s)) {
            Text(stringResource(R.string.match_form_type), style = MaterialTheme.typography.labelMedium,
                color = MatchlyColors.TextSecondary)
            MatchlySegmentedControl(
                options = listOf(
                    MatchlyIcons.Home to stringResource(R.string.match_form_home),
                    MatchlyIcons.Plane to stringResource(R.string.match_form_away)
                ),
                selectedIndex = if (isHome) 0 else 1,
                onSelect = { isHome = it == 0 }
            )

            // Podgląd: gospodarz vs gość
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(MatchlyRadius.m))
                    .border(1.dp, MatchlyColors.Border, RoundedCornerShape(MatchlyRadius.m))
                    .padding(horizontal = MatchlySpacing.m, vertical = MatchlySpacing.s),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(if (isHome) teamName else rivalLabel, style = MaterialTheme.typography.titleSmall,
                    color = if (isHome) MatchlyColors.Gold else MatchlyColors.TextPrimary,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                Text("  vs  ", style = MaterialTheme.typography.bodySmall, color = MatchlyColors.TextTertiary)
                Text(if (isHome) rivalLabel else teamName, style = MaterialTheme.typography.titleSmall,
                    color = if (!isHome) MatchlyColors.Gold else MatchlyColors.TextPrimary,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
            }

            MatchlyTextField(
                value = rival,
                onValueChange = { rival = it; rivalError = false },
                label = stringResource(R.string.match_form_rival),
                placeholder = stringResource(R.string.match_form_rival_hint),
                required = true,
                error = if (rivalError) stringResource(R.string.match_form_required) else null
            )
            MatchlyPickerField(
                label = stringResource(R.string.match_form_date),
                value = selectedDateDisplay,
                placeholder = stringResource(R.string.match_form_choose_date),
                icon = MatchlyIcons.Event,
                onClick = { showDatePicker = true },
                required = true
            )
            MatchlyPickerField(
                label = stringResource(R.string.match_form_time),
                value = selectedTime,
                placeholder = stringResource(R.string.match_form_choose_time),
                icon = MatchlyIcons.Schedule,
                onClick = { showTimePicker = true },
                required = true,
                valueHighlighted = true
            )
            MatchlyTextField(
                value = competition,
                onValueChange = { competition = it },
                label = stringResource(R.string.match_form_competition),
                placeholder = stringResource(R.string.match_form_competition_hint)
            )
            if (isPremium) {
                MatchlyTextField(
                    value = tvChannel,
                    onValueChange = { tvChannel = it },
                    label = stringResource(R.string.match_form_tv),
                    placeholder = stringResource(R.string.match_form_tv_hint)
                )
            }
        }
    }
}
