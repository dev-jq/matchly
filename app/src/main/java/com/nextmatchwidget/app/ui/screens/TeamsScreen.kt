package com.nextmatchwidget.app.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.nextmatchwidget.app.data.ALL_TEAMS
import com.nextmatchwidget.app.data.MatchPreferences
import com.nextmatchwidget.app.data.Team
import com.nextmatchwidget.app.data.TeamType
import com.nextmatchwidget.app.ui.components.*
import com.nextmatchwidget.app.ui.theme.MatchlyColors
import com.nextmatchwidget.app.ui.theme.MatchlyIcons
import com.nextmatchwidget.app.ui.theme.MatchlyRadius
import com.nextmatchwidget.app.ui.theme.MatchlySpacing

// Drużyny: wybór obserwowanej drużyny, wyszukiwarka, własne drużyny (Matchly 2.0).
// Logika (limity, zastępowanie, długie przytrzymanie) bez zmian względem 1.0.

private val POPULAR_TEAM_IDS = listOf(760, 773, 762, 769, 81, 116, 86, 65, 5)

@Composable
fun TeamsScreen(
    favoriteTeam: Team?,
    customTeams: List<Team>,
    onMenuToggle: () -> Unit = {},
    onNavigateToPremium: () -> Unit = {},
    onTeamSelected: (Team) -> Unit,
    onTeamRemoved: () -> Unit,
    onCustomTeamAdded: (Team) -> Unit,
    onCustomTeamEdited: (List<Team>) -> Unit = {}
) {
    val context = LocalContext.current
    val isPremium = MatchPreferences.isPremium(context)
    val customLimit = MatchPreferences.maxCustomTeams(context)   // Free 1, Premium 5
    var searchQuery by remember { mutableStateOf("") }
    var showPremiumDialog by remember { mutableStateOf(false) }
    var pendingTeamToSelect by remember { mutableStateOf<Team?>(null) }
    var showRemoveDialog by remember { mutableStateOf(false) }
    var showAddCustomDialog by remember { mutableStateOf(false) }
    var editCustomTeam by remember { mutableStateOf<Team?>(null) }
    var customActionTeam by remember { mutableStateOf<Team?>(null) }

    val filteredClubs = remember(searchQuery) {
        val clubs = ALL_TEAMS.filter { it.type == TeamType.CLUB }
        if (searchQuery.isEmpty()) clubs
        else clubs.filter {
            it.name.contains(searchQuery, ignoreCase = true) ||
                it.shortName.contains(searchQuery, ignoreCase = true) ||
                it.league.contains(searchQuery, ignoreCase = true)
        }
    }
    val filteredNational = remember(searchQuery) {
        val nat = ALL_TEAMS.filter { it.type == TeamType.NATIONAL }
        if (searchQuery.isEmpty()) nat
        else nat.filter {
            it.name.contains(searchQuery, ignoreCase = true) ||
                it.country.contains(searchQuery, ignoreCase = true)
        }
    }
    val filteredCustom = remember(searchQuery, customTeams) {
        if (searchQuery.isEmpty()) customTeams
        else customTeams.filter { it.name.contains(searchQuery, ignoreCase = true) }
    }
    val noResults = filteredClubs.isEmpty() && filteredNational.isEmpty() &&
        filteredCustom.isEmpty() && searchQuery.isNotEmpty()

    // Wybór drużyny z listy — jak w 1.0: ta sama → nic, jest inna → pytanie o zamianę
    val selectTeam: (Team) -> Unit = { team ->
        when {
            team.id == favoriteTeam?.id -> {}
            favoriteTeam != null -> pendingTeamToSelect = team
            else -> onTeamSelected(team)
        }
    }
    val longPressCatalogTeam: (Team) -> Unit = { team ->
        if (team.id == favoriteTeam?.id) showRemoveDialog = true
    }

    // ── Dialogi ──────────────────────────────────────────────

    if (showPremiumDialog) {
        MatchlyDialog(
            title = stringResource(R.string.team_form_add_title),
            icon = MatchlyIcons.Premium,
            message = if (isPremium) stringResource(R.string.teams_limit_msg_premium, customLimit)
                else stringResource(R.string.teams_limit_msg),
            onDismissRequest = { showPremiumDialog = false },
            dismissText = stringResource(R.string.common_ok),
            confirmText = if (!isPremium) stringResource(R.string.more_premium) else null,
            onConfirm = if (!isPremium) ({ showPremiumDialog = false; onNavigateToPremium() }) else null
        )
    }

    if (showRemoveDialog) {
        MatchlyDialog(
            title = stringResource(R.string.teams_remove_title),
            icon = MatchlyIcons.Delete,
            message = stringResource(R.string.teams_remove_msg, favoriteTeam?.name ?: ""),
            onDismissRequest = { showRemoveDialog = false },
            dismissText = stringResource(R.string.common_cancel),
            confirmText = stringResource(R.string.common_remove),
            onConfirm = { onTeamRemoved(); showRemoveDialog = false },
            destructive = true
        )
    }

    editCustomTeam?.let { teamToEdit ->
        TeamFormDialog(
            title = stringResource(R.string.team_form_edit_title),
            subtitle = null,
            initialName = teamToEdit.name,
            initialShort = teamToEdit.shortName,
            initialLeague = teamToEdit.league,
            confirmText = stringResource(R.string.common_save),
            onDismiss = { editCustomTeam = null },
            onConfirm = { name, short, league ->
                val updated = customTeams.map {
                    if (it.id == teamToEdit.id)
                        it.copy(name = name.trim(), shortName = short.trim().ifBlank { it.shortName },
                            league = league.trim().ifBlank { it.league })
                    else it
                }
                // Zmiana nazwy → także w meczach tej drużyny (żeby gospodarz/gość dalej się zgadzał)
                val newName = name.trim()
                if (newName != teamToEdit.name) {
                    val ms = com.nextmatchwidget.app.data.loadCustomMatches(context, teamToEdit.id).map { m ->
                        m.copy(
                            homeTeam = if (m.homeTeam.equals(teamToEdit.name, ignoreCase = true)) newName else m.homeTeam,
                            awayTeam = if (m.awayTeam.equals(teamToEdit.name, ignoreCase = true)) newName else m.awayTeam
                        )
                    }
                    com.nextmatchwidget.app.data.saveCustomMatches(context, teamToEdit.id, ms)
                }
                onCustomTeamEdited(updated)
                editCustomTeam = null
            }
        )
    }

    if (showAddCustomDialog) {
        AddCustomTeamDialog(
            hasExistingFavorite = favoriteTeam != null,
            onDismiss = { showAddCustomDialog = false },
            onTeamAdded = { team ->
                showAddCustomDialog = false
                // Nowa własna drużyna nie zastępuje obserwowanej (zostaje nią tylko, gdy żadnej nie ma)
                if (customTeams.size >= customLimit) showPremiumDialog = true
                else onCustomTeamAdded(team)
            })
    }

    customActionTeam?.let { team ->
        MatchlyDialog(
            title = team.name,
            message = stringResource(R.string.teams_custom_actions_msg),
            onDismissRequest = { customActionTeam = null },
            dismissText = stringResource(R.string.common_cancel),
        ) {
            MatchlyListItem(
                title = stringResource(R.string.common_edit),
                icon = MatchlyIcons.Edit,
                onClick = {
                    editCustomTeam = team
                    customActionTeam = null
                }
            )
            HorizontalDivider(color = MatchlyColors.Border)
            MatchlyListItem(
                title = stringResource(R.string.teams_delete_team),
                leading = { MatchlyIconBadge(MatchlyIcons.Delete, tint = MatchlyColors.Error) },
                onClick = {
                    val updatedTeams = customTeams.filter { it.id != team.id }
                    onCustomTeamEdited(updatedTeams)
                    if (favoriteTeam?.id == team.id) onTeamRemoved()
                    customActionTeam = null
                }
            )
        }
    }

    pendingTeamToSelect?.let { pending ->
        MatchlyDialog(
            title = stringResource(R.string.teams_replace_title),
            icon = MatchlyIcons.FavoriteFilled,
            message = stringResource(R.string.teams_replace_msg, favoriteTeam?.name ?: "", pending.name),
            onDismissRequest = { pendingTeamToSelect = null },
            dismissText = stringResource(R.string.common_cancel),
            confirmText = stringResource(R.string.teams_replace_confirm),
            onConfirm = {
                onTeamRemoved()
                onTeamSelected(pending)
                pendingTeamToSelect = null
            }
        ) {
            if (!isPremium) {
                MatchlyListItem(
                    title = stringResource(R.string.more_premium),
                    subtitle = stringResource(R.string.more_premium_sub),
                    icon = MatchlyIcons.Premium,
                    trailing = { MatchlyIcon(MatchlyIcons.ChevronRight, contentDescription = null) },
                    onClick = { pendingTeamToSelect = null; onNavigateToPremium() }
                )
            }
        }
    }

    // ── Lista ────────────────────────────────────────────────

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = MatchlySpacing.screenHorizontal, end = MatchlySpacing.screenHorizontal,
                top = MatchlySpacing.xs, bottom = 96.dp
            )
        ) {
            item { MatchlyScreenTitle(stringResource(R.string.teams_title)) }

            item {
                MatchlySearchField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = stringResource(R.string.teams_search_hint),
                    clearDescription = stringResource(R.string.common_clear)
                )
                Spacer(Modifier.height(MatchlySpacing.l))
            }

            // Ulubiona
            item {
                MatchlySectionTitle(stringResource(R.string.teams_section_favorite), icon = MatchlyIcons.FavoriteFilled)
                if (favoriteTeam != null) {
                    val displayName = MatchPreferences.getCustomDisplayName(context, favoriteTeam.id) ?: favoriteTeam.name
                    FavoriteTeamCard(
                        team = favoriteTeam.copy(name = displayName),
                        onLongPress = {
                            if (favoriteTeam.type == TeamType.CUSTOM) editCustomTeam = favoriteTeam
                            else showRemoveDialog = true
                        }
                    )
                } else {
                    SectionNote(stringResource(R.string.teams_favorite_empty))
                }
                Spacer(Modifier.height(MatchlySpacing.l))
            }

            // Moje drużyny
            item {
                MatchlySectionTitle(
                    "${stringResource(R.string.teams_section_mine)} (${customTeams.size}/$customLimit)",
                    icon = MatchlyIcons.Teams,
                    action = { if (isPremium) MatchlyPremiumBadge(stringResource(R.string.badge_premium)) }
                )
            }
            if (filteredCustom.isEmpty()) {
                item { SectionNote(stringResource(R.string.teams_mine_empty)) }
            } else {
                teamRows(filteredCustom, favoriteTeam, displayName = { MatchPreferences.getCustomDisplayName(context, it.id) },
                    onClick = selectTeam,
                    onLongPress = { team ->
                        if (team.type == TeamType.CUSTOM) customActionTeam = team
                        else if (team.id == favoriteTeam?.id) showRemoveDialog = true
                    })
            }
            item { Spacer(Modifier.height(MatchlySpacing.l)) }

            if (searchQuery.isEmpty()) {
                // Popularne
                item { MatchlySectionTitle(stringResource(R.string.teams_section_popular), icon = MatchlyIcons.Star) }
                val popular = POPULAR_TEAM_IDS.mapNotNull { id -> ALL_TEAMS.find { it.id == id } }
                teamRows(popular, favoriteTeam, onClick = selectTeam, onLongPress = longPressCatalogTeam)
                item { Spacer(Modifier.height(MatchlySpacing.l)) }

                // Reprezentacje
                item { MatchlySectionTitle(stringResource(R.string.teams_section_national), icon = MatchlyIcons.Language) }
                teamRows(filteredNational, favoriteTeam, onClick = selectTeam, onLongPress = longPressCatalogTeam)
                item { Spacer(Modifier.height(MatchlySpacing.l)) }
            }

            if (noResults) {
                item {
                    MatchlyEmptyState(
                        icon = MatchlyIcons.Search,
                        title = stringResource(R.string.teams_no_results_title),
                        message = stringResource(R.string.teams_no_results_msg)
                    )
                }
            } else {
                if (searchQuery.isNotEmpty() && filteredNational.isNotEmpty()) {
                    item { MatchlySectionTitle(stringResource(R.string.teams_section_national), icon = MatchlyIcons.Language) }
                    teamRows(filteredNational, favoriteTeam, onClick = selectTeam, onLongPress = longPressCatalogTeam)
                    item { Spacer(Modifier.height(MatchlySpacing.l)) }
                }

                // Kluby alfabetycznie
                filteredClubs.groupBy { it.name.first().uppercaseChar() }.toSortedMap().forEach { (letter, teams) ->
                    item {
                        Text(letter.toString(), style = MaterialTheme.typography.labelLarge, color = MatchlyColors.Gold,
                            modifier = Modifier.padding(top = MatchlySpacing.s, bottom = MatchlySpacing.xxs, start = MatchlySpacing.xxs))
                    }
                    teamRows(teams, favoriteTeam, displayName = { MatchPreferences.getCustomDisplayName(context, it.id) },
                        onClick = selectTeam, onLongPress = longPressCatalogTeam)
                }
            }
        }

        FloatingActionButton(
            onClick = { if (customTeams.size >= customLimit) showPremiumDialog = true else showAddCustomDialog = true },
            containerColor = MatchlyColors.Gold,
            contentColor = MatchlyColors.OnGold,
            shape = CircleShape,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(MatchlySpacing.l)
        ) {
            Icon(painterResource(MatchlyIcons.Add), contentDescription = stringResource(R.string.teams_add_custom_fab))
        }
    }
}

// ── Elementy listy ────────────────────────────────────────────

/** Wiersze drużyn zgrupowane w jednej karcie (każdy wiersz to osobny element LazyColumn). */
private fun LazyListScope.teamRows(
    teams: List<Team>,
    favoriteTeam: Team?,
    displayName: (Team) -> String? = { null },
    onClick: (Team) -> Unit,
    onLongPress: (Team) -> Unit,
) {
    items(teams.size, key = null) { index ->
        val team = teams[index]
        val shape = when {
            teams.size == 1 -> RoundedCornerShape(MatchlyRadius.l)
            index == 0 -> RoundedCornerShape(topStart = MatchlyRadius.l, topEnd = MatchlyRadius.l)
            index == teams.lastIndex -> RoundedCornerShape(bottomStart = MatchlyRadius.l, bottomEnd = MatchlyRadius.l)
            else -> RoundedCornerShape(0.dp)
        }
        Column(
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(MatchlyColors.Surface)
        ) {
            TeamRow(
                team = team.copy(name = displayName(team) ?: team.name),
                isFavorite = team.id == favoriteTeam?.id,
                onClick = { onClick(team) },
                onLongPress = { onLongPress(team) }
            )
            if (index != teams.lastIndex) {
                HorizontalDivider(color = MatchlyColors.Border, modifier = Modifier.padding(start = 68.dp))
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TeamRow(team: Team, isFavorite: Boolean, onClick: () -> Unit, onLongPress: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .combinedClickable(
                role = Role.Button,
                onLongClickLabel = stringResource(R.string.teams_long_press_hint),
                onClick = onClick,
                onLongClick = onLongPress
            )
            .padding(horizontal = MatchlySpacing.s, vertical = MatchlySpacing.xs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TeamMonogram(team.shortName, highlighted = isFavorite)
        Spacer(Modifier.width(MatchlySpacing.s))
        Column(Modifier.weight(1f)) {
            Text(team.name, style = MaterialTheme.typography.titleSmall,
                color = if (isFavorite) MatchlyColors.Gold else MatchlyColors.TextPrimary,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${team.country} ${team.league}".trim(), style = MaterialTheme.typography.bodySmall,
                color = MatchlyColors.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (isFavorite) {
            MatchlyIcon(MatchlyIcons.FavoriteFilled, contentDescription = null, tint = MatchlyColors.Gold)
        } else {
            MatchlyIcon(MatchlyIcons.ChevronRight, contentDescription = null, tint = MatchlyColors.TextTertiary)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FavoriteTeamCard(team: Team, onLongPress: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(MatchlyRadius.l))
            .background(MatchlyColors.Surface)
            .border(1.dp, MatchlyColors.Gold.copy(alpha = 0.6f), RoundedCornerShape(MatchlyRadius.l))
            .combinedClickable(
                onLongClickLabel = stringResource(R.string.teams_long_press_hint),
                onClick = {},
                onLongClick = onLongPress
            )
            .padding(MatchlySpacing.m),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TeamMonogram(team.shortName, highlighted = true, size = 52)
        Spacer(Modifier.width(MatchlySpacing.m))
        Column(Modifier.weight(1f)) {
            Text(team.name, style = MaterialTheme.typography.titleMedium, color = MatchlyColors.TextPrimary,
                maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text("${team.country} ${team.league}".trim(), style = MaterialTheme.typography.bodySmall,
                color = MatchlyColors.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(MatchlySpacing.xxs))
            Text(
                stringResource(when (team.type) {
                    TeamType.CLUB -> R.string.team_type_club
                    TeamType.NATIONAL -> R.string.team_type_national
                    TeamType.CUSTOM -> R.string.team_type_custom
                }) + " · " + stringResource(R.string.teams_long_press_hint),
                style = MaterialTheme.typography.labelSmall, color = MatchlyColors.TextTertiary
            )
        }
        MatchlyIcon(MatchlyIcons.FavoriteFilled, contentDescription = null, tint = MatchlyColors.Gold)
    }
}

/** Okrągły znak drużyny ze skrótem (zamiast herbu). */
@Composable
private fun TeamMonogram(shortName: String, highlighted: Boolean, size: Int = 44) {
    Box(
        modifier = Modifier
            .size(size.dp)
            .clip(CircleShape)
            .background(if (highlighted) MatchlyColors.GoldSoft else MatchlyColors.SurfaceHigh)
            .border(1.dp, if (highlighted) MatchlyColors.Gold.copy(alpha = 0.5f) else MatchlyColors.Border, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(shortName.take(3).uppercase(), style = MaterialTheme.typography.labelMedium,
            color = if (highlighted) MatchlyColors.Gold else MatchlyColors.TextSecondary)
    }
}

@Composable
private fun SectionNote(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MatchlyColors.TextSecondary,
        modifier = Modifier.padding(vertical = MatchlySpacing.xs, horizontal = MatchlySpacing.xxs))
}

// ── Formularz drużyny ─────────────────────────────────────────

@Composable
private fun TeamFormDialog(
    title: String,
    subtitle: String?,
    initialName: String,
    initialShort: String,
    initialLeague: String?,
    confirmText: String,
    onDismiss: () -> Unit,
    onConfirm: (name: String, short: String, league: String) -> Unit,
) {
    var name by remember { mutableStateOf(initialName) }
    var short by remember { mutableStateOf(initialShort) }
    var league by remember { mutableStateOf(initialLeague ?: "") }
    var nameError by remember { mutableStateOf(false) }

    MatchlyDialog(
        title = title,
        icon = MatchlyIcons.Teams,
        message = subtitle,
        onDismissRequest = onDismiss,
        dismissText = stringResource(R.string.common_cancel),
        confirmText = confirmText,
        onConfirm = {
            if (name.isBlank()) nameError = true
            else onConfirm(name, short, league)
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(MatchlySpacing.s)) {
            MatchlyTextField(
                value = name,
                onValueChange = { name = it; nameError = false },
                label = stringResource(R.string.team_form_name),
                placeholder = stringResource(R.string.team_form_name_hint),
                required = true,
                error = if (nameError) stringResource(R.string.team_form_name_error) else null
            )
            MatchlyTextField(
                value = short,
                onValueChange = { if (it.length <= 3) short = it.uppercase() },
                label = stringResource(R.string.team_form_short),
                placeholder = stringResource(R.string.team_form_short_hint)
            )
            if (initialLeague != null) {
                MatchlyTextField(
                    value = league,
                    onValueChange = { league = it },
                    label = stringResource(R.string.team_form_league),
                    placeholder = stringResource(R.string.team_form_league_hint)
                )
            }
        }
    }
}

/** Formularz dodawania własnej drużyny (używany też z ekranu głównego i zakładki Mecze). */
@Composable
@Suppress("UNUSED_PARAMETER")
fun AddCustomTeamDialog(
    hasExistingFavorite: Boolean,
    onDismiss: () -> Unit,
    onTeamAdded: (Team) -> Unit
) {
    val defaultLeague = stringResource(R.string.team_form_default_league)
    TeamFormDialog(
        title = stringResource(R.string.team_form_add_title),
        subtitle = stringResource(R.string.team_form_add_sub),
        initialName = "",
        initialShort = "",
        initialLeague = "",
        confirmText = stringResource(R.string.team_form_add),
        onDismiss = onDismiss,
        onConfirm = { name, short, league ->
            onTeamAdded(
                Team(
                    id = (System.currentTimeMillis() % Int.MAX_VALUE).toInt(),
                    name = name.trim(),
                    shortName = short.ifBlank { name.take(3).uppercase() },
                    league = league.ifBlank { defaultLeague },
                    country = "🏳️", type = TeamType.CUSTOM
                )
            )
        }
    )
}
