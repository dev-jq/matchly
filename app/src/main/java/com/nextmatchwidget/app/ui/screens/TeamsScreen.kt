package com.nextmatchwidget.app.ui.screens

import android.content.Context
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.Image
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.derivedStateOf
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.lifecycle.lifecycleScope
import coil.compose.rememberAsyncImagePainter
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.google.android.gms.ads.MobileAds
import com.nextmatchwidget.app.BuildConfig
import com.nextmatchwidget.app.R
import com.nextmatchwidget.app.billing.BillingManager
import com.nextmatchwidget.app.data.*
import com.nextmatchwidget.app.data.MatchPreferences.AwayIcon
import com.nextmatchwidget.app.repository.MatchRepository
import com.nextmatchwidget.app.ui.components.*
import com.nextmatchwidget.app.ui.theme.*
import com.nextmatchwidget.app.widget.MatchWidget
import com.nextmatchwidget.app.widget.MatchWidgetLarge
import com.nextmatchwidget.app.widget.MatchWidgetSmall

// Wybór drużyny i dodawanie własnej drużyny.

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TeamsScreen(
    favoriteTeam: Team?,
    customTeams: List<Team>,
    onMenuToggle: () -> Unit,
    onNavigateToPremium: () -> Unit = {},
    onTeamSelected: (Team) -> Unit,
    onTeamRemoved: () -> Unit,
    onCustomTeamAdded: (Team) -> Unit,
    onCustomTeamEdited: (List<Team>) -> Unit = {}
) {
    val context = LocalContext.current
    val isPremium = MatchPreferences.isPremium(context)
    var searchQuery by remember { mutableStateOf("") }
    var showPremiumDialog by remember { mutableStateOf(false) }
    var showPremiumReplaceDialog by remember { mutableStateOf(false) }
    var pendingTeamToSelect by remember { mutableStateOf<Team?>(null) }
    var showRemoveDialog by remember { mutableStateOf(false) }
    var showAddCustomDialog by remember { mutableStateOf(false) }
    var editCustomTeam by remember { mutableStateOf<Team?>(null) }
    var editCustomName by remember { mutableStateOf("") }
    var editCustomShort by remember { mutableStateOf("") }
    var showCustomActionDialog by remember { mutableStateOf<Team?>(null) }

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
        else nat.filter { it.name.contains(searchQuery, ignoreCase = true) ||
                it.country.contains(searchQuery, ignoreCase = true) }
    }
    val filteredCustom = remember(searchQuery, customTeams) {
        if (searchQuery.isEmpty()) customTeams
        else customTeams.filter { it.name.contains(searchQuery, ignoreCase = true) }
    }
    val noResults = filteredClubs.isEmpty() && filteredNational.isEmpty() &&
            filteredCustom.isEmpty() && searchQuery.isNotEmpty()

    // Dialogi
    if (showPremiumDialog) PremiumDialog(
        onDismiss = { showPremiumDialog = false },
        onNavigateToPremium = {
            showPremiumDialog = false
            onNavigateToPremium()
        }
    )

    if (showRemoveDialog) {
        AlertDialog(onDismissRequest = { showRemoveDialog = false },
            containerColor = NavyCard,
            title = { Text("Usuń z ulubionych", color = TextWhite, fontWeight = FontWeight.Bold) },
            text = { Text("Czy chcesz usunąć ${favoriteTeam?.name}?", color = TextGray) },
            confirmButton = {
                Box(modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.Red.copy(alpha = 0.7f))
                    .clickable { onTeamRemoved(); showRemoveDialog = false }
                    .padding(horizontal = 16.dp, vertical = 8.dp)) {
                    Text("Usuń", color = TextWhite, fontSize = 13.sp)
                }
            },
            dismissButton = {
                Box(modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(NavyDark)
                    .clickable { showRemoveDialog = false }
                    .padding(horizontal = 16.dp, vertical = 8.dp)) {
                    Text("Anuluj", color = TextGray, fontSize = 13.sp)
                }
            })
    }

    if (editCustomTeam != null) {
        val teamToEdit = editCustomTeam!!
        Dialog(onDismissRequest = { editCustomTeam = null }) {
            Box(modifier = Modifier
                .clip(RoundedCornerShape(20.dp))
                .background(NavyCard)) {
                Column(modifier = Modifier.padding(24.dp)) {
                    Box(modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(GoldGradient))
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("Edytuj drużynę", fontSize = 18.sp,
                        fontWeight = FontWeight.Bold, color = Gold)
                    Spacer(modifier = Modifier.height(20.dp))
                    CustomField("Nazwa", editCustomName, teamToEdit.name) {
                        editCustomName = it
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    CustomField("Skrót (3 litery)", editCustomShort, teamToEdit.shortName) {
                        if (it.length <= 3) editCustomShort = it.uppercase()
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(NavyDark)
                            .clickable { editCustomTeam = null }
                            .padding(vertical = 14.dp), contentAlignment = Alignment.Center) {
                            Text("Anuluj", color = TextGray, fontSize = 13.sp)
                        }
                        Box(modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Brush.horizontalGradient(listOf(GoldDark, Gold)))
                            .clickable {
                                if (editCustomName.isNotBlank()) {
                                    val updated = customTeams.map {
                                        if (it.id == teamToEdit.id)
                                            it.copy(
                                                name = editCustomName.trim(),
                                                shortName = editCustomShort.trim()
                                                    .ifBlank { it.shortName }
                                            )
                                        else it
                                    }
                                    onCustomTeamEdited(updated)
                                    editCustomTeam = null
                                }
                            }
                            .padding(vertical = 14.dp), contentAlignment = Alignment.Center) {
                            Text("Zapisz", color = NavyDark, fontSize = 13.sp,
                                fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    if (showAddCustomDialog) {
        AddCustomTeamDialog(
            hasExistingFavorite = favoriteTeam != null,
            onDismiss = { showAddCustomDialog = false },
            onTeamAdded = { team ->
                showAddCustomDialog = false
                if (customTeams.isNotEmpty()) showPremiumDialog = true
                else { onCustomTeamAdded(team); onTeamSelected(team) }
            })
    }

    // Dialog wyboru akcji:
    if (showCustomActionDialog != null) {
        val team = showCustomActionDialog!!
        AlertDialog(
            onDismissRequest = { showCustomActionDialog = null },
            containerColor = NavyCard,
            title = {
                Text(team.name, color = Gold, fontWeight = FontWeight.Bold)
            },
            text = { Text("Wybierz akcję dla tej drużyny:", color = TextGray) },
            confirmButton = {
                // Edytuj
                Box(modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(Gold.copy(alpha = 0.15f))
                    .clickable {
                        editCustomTeam = team
                        editCustomName = team.name
                        editCustomShort = team.shortName
                        showCustomActionDialog = null
                    }
                    .padding(horizontal = 16.dp, vertical = 8.dp)) {
                    Text("✎ Edytuj", color = Gold, fontSize = 13.sp)
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Usuń z listy custom drużyn
                    Box(modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.Red.copy(alpha = 0.2f))
                        .clickable {
                            // Usuń drużynę z listy customTeams
                            val updatedTeams = customTeams.filter { it.id != team.id }
                            onCustomTeamEdited(updatedTeams)
                            // Jeśli to była ulubiona — usuń też z obserwowanych
                            if (favoriteTeam?.id == team.id) {
                                onTeamRemoved()
                            }
                            showCustomActionDialog = null
                        }
                        .padding(horizontal = 16.dp, vertical = 8.dp)) {
                        Text("🗑 Usuń drużynę", color = Color.Red, fontSize = 13.sp)
                    }
                    // Anuluj
                    Box(modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(NavyDark)
                        .clickable { showCustomActionDialog = null }
                        .padding(horizontal = 16.dp, vertical = 8.dp)) {
                        Text("Anuluj", color = TextGray, fontSize = 13.sp)
                    }
                }
            }
        )
    }

    if (showPremiumReplaceDialog && pendingTeamToSelect != null) {
        val context = LocalContext.current
        val isPremium = MatchPreferences.isPremium(context)
        val pending = pendingTeamToSelect!!
        AlertDialog(
            onDismissRequest = { showPremiumReplaceDialog = false; pendingTeamToSelect = null },
            containerColor = NavyCard,
            title = { Text("Zacznij obserwować", color = TextWhite, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text("Zastąpić ${favoriteTeam?.name} na ${pending.name}?", color = TextGray)
                }
            },
            confirmButton = {
                Box(modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(Brush.horizontalGradient(listOf(GoldDark, Gold)))
                    .clickable {
                        onTeamRemoved()
                        onTeamSelected(pending)
                        showPremiumReplaceDialog = false
                        pendingTeamToSelect = null
                    }
                    .padding(horizontal = 16.dp, vertical = 8.dp)) {
                    Text("Zmień", color = NavyDark, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if(!isPremium) {
                        Box(modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Gold.copy(alpha = 0.15f))
                            .clickable {
                                showPremiumReplaceDialog = false; pendingTeamToSelect =
                                null; onNavigateToPremium()
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp)) {
                            Text("👑 Premium", color = Gold, fontSize = 13.sp)
                        }
                    }
                    Box(modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(NavyDark)
                        .clickable { showPremiumReplaceDialog = false; pendingTeamToSelect = null }
                        .padding(horizontal = 12.dp, vertical = 8.dp)) {
                        Text("Anuluj", color = TextGray, fontSize = 13.sp)
                    }
                }
            }
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp)) {
            item {
                Spacer(modifier = Modifier.height(20.dp))
                AppHeader(onMenuToggle = onMenuToggle)
                Spacer(modifier = Modifier.height(20.dp))
            }

            // Wyszukiwarka
            item {
                Box(modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(NavyCard)
                    .padding(1.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("Wyszukaj drużynę...", color = TextGray,
                            fontSize = 14.sp) },
                        leadingIcon = {
                            Text("🔍", fontSize = 18.sp,
                                modifier = Modifier.padding(start = 4.dp))
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                Text("✕", fontSize = 14.sp, color = TextGray,
                                    modifier = Modifier
                                        .clickable { searchQuery = "" }
                                        .padding(end = 4.dp))
                            }
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Gold,
                            unfocusedBorderColor = Color.Transparent,
                            focusedTextColor = TextWhite,
                            unfocusedTextColor = TextWhite,
                            cursorColor = Gold,
                            focusedContainerColor = NavyCard,
                            unfocusedContainerColor = NavyCard
                        ),
                        shape = RoundedCornerShape(16.dp), singleLine = true)
                }
                Spacer(modifier = Modifier.height(20.dp))
            }

            // ULUBIONE
            item { SectionHeader("💖", "Ulubiona do obserwowania") }
            item {
                if (favoriteTeam != null) {
                    val displayName = MatchPreferences.getCustomDisplayName(
                        context, favoriteTeam.id) ?: favoriteTeam.name
                    PremiumTeamCard(
                        team = favoriteTeam.copy(name = displayName),
                        isFavorite = true,
                        onClick = {},
                        onLongPress = {
                            if (favoriteTeam?.type == TeamType.CUSTOM) {
                                editCustomTeam = favoriteTeam
                                editCustomName = favoriteTeam?.name ?: ""
                                editCustomShort = favoriteTeam?.shortName ?: ""
                            } else {
                                showRemoveDialog = true
                            }
                        }
                    )
                } else {
                    EmptySection("Wybierz drużynę z listy poniżej")
                }
                Spacer(modifier = Modifier.height(20.dp))
            }

            // MOJE drużyny
            item { SectionHeader("📋", "Moja drużyna") }
            if (filteredCustom.isEmpty()) {
                item { EmptySection("Kliknij + aby dodać własną drużynę spoza listy") }
            } else {
                items(filteredCustom) { team ->
                    val displayName = MatchPreferences.getCustomDisplayName(
                        context, team.id) ?: team.name
                    TeamListItem(
                        team = team.copy(name = displayName),
                        isFavorite = team.id == favoriteTeam?.id,
                        onClick = {
                            when {
                                team.id == favoriteTeam?.id -> {}
                                favoriteTeam != null -> { pendingTeamToSelect = team; showPremiumReplaceDialog = true }
                                else -> onTeamSelected(team)
                            }
                        },
                        onLongPress = {
                            if (team.type == TeamType.CUSTOM) {
                                showCustomActionDialog = team
                            } else {
                                if (team.id == favoriteTeam?.id) showRemoveDialog = true
                            }
                        }
                    )
                }
            }
            item { Spacer(modifier = Modifier.height(20.dp)) }

            // POPULARNE
            if (searchQuery.isEmpty()) {
                item { SectionHeader("🔥", "Popularne") }
                val popularIds = listOf(760, 773, 762, 769, 81, 116, 86, 65, 5)
                val popularTeams = popularIds.mapNotNull { id -> ALL_TEAMS.find { it.id == id } }
                items(popularTeams) { team ->
                    TeamListItem(
                        team = team,
                        isFavorite = team.id == favoriteTeam?.id,
                        onClick = {
                            when {
                                team.id == favoriteTeam?.id -> {}
                                favoriteTeam != null -> { pendingTeamToSelect = team; showPremiumReplaceDialog = true }
                                else -> onTeamSelected(team)
                            }
                        },
                        onLongPress = { if (team.id == favoriteTeam?.id) showRemoveDialog = true }
                    )
                }
                item { Spacer(modifier = Modifier.height(20.dp)) }

                // REPREZENTACJE
                item { SectionHeader("🌍", "Reprezentacje") }
                items(filteredNational) { team ->
                    TeamListItem(
                        team = team,
                        isFavorite = team.id == favoriteTeam?.id,
                        onClick = {
                            when {
                                team.id == favoriteTeam?.id -> {}
                                favoriteTeam != null -> { pendingTeamToSelect = team; showPremiumReplaceDialog = true }
                                else -> onTeamSelected(team)
                            }
                        },
                        onLongPress = { if (team.id == favoriteTeam?.id) showRemoveDialog = true }
                    )
                }
                item { Spacer(modifier = Modifier.height(20.dp)) }
            }

            // Wyniki wyszukiwania
            if (noResults) {
                item {
                    Column(modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("🔍", fontSize = 48.sp)
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("Nie znaleziono", fontSize = 18.sp,
                            color = TextWhite, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Matchly umożliwia dodanie dowolnej drużyny, z dowolnej dyscypliny. Kliknij przycisk +",
                            fontSize = 13.sp, color = TextGray, textAlign = TextAlign.Center)
                    }
                }
            } else {
                // Reprezentacje w wynikach wyszukiwania
                if (searchQuery.isNotEmpty() && filteredNational.isNotEmpty()) {
                    item { SectionHeader("🌍", "Reprezentacje") }
                    items(filteredNational) { team ->
                        TeamListItem(
                            team = team,
                            isFavorite = team.id == favoriteTeam?.id,
                            onClick = {
                                when {
                                    team.id == favoriteTeam?.id -> {}
                                    favoriteTeam != null -> { pendingTeamToSelect = team; showPremiumReplaceDialog = true }
                                    else -> onTeamSelected(team)
                                }
                            },
                            onLongPress = { if (team.id == favoriteTeam?.id) showRemoveDialog = true }
                        )
                    }
                    item { Spacer(modifier = Modifier.height(20.dp)) }
                }

                // Lista alfabetyczna
                if (filteredClubs.isNotEmpty()) {
                    filteredClubs.groupBy { it.name.first().uppercaseChar() }
                        .toSortedMap().forEach { (letter, teams) ->
                            item {
                                Row(modifier = Modifier.padding(vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically) {
                                    Text(letter.toString(), fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold, color = Gold)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Box(modifier = Modifier
                                        .weight(1f)
                                        .height(1.dp)
                                        .background(GoldGradientLeft))
                                }
                            }
                            items(teams) { team ->
                                val displayName = MatchPreferences.getCustomDisplayName(
                                    context, team.id) ?: team.name
                                TeamListItem(
                                    team = team.copy(name = displayName),
                                    isFavorite = team.id == favoriteTeam?.id,
                                    onClick = {
                                        when {
                                            team.id == favoriteTeam?.id -> {}
                                            favoriteTeam != null -> { pendingTeamToSelect = team; showPremiumReplaceDialog = true }
                                            else -> onTeamSelected(team)
                                        }
                                    },
                                    onLongPress = { if (team.id == favoriteTeam?.id) showRemoveDialog = true }
                                )
                            }
                        }
                }
            }

            item { Spacer(modifier = Modifier.height(100.dp)) }
        }

        // FAB
        Box(modifier = Modifier
            .align(Alignment.BottomEnd)
            .padding(24.dp)
            .shadow(12.dp, CircleShape)
            .size(60.dp)
            .clip(CircleShape)
            .background(Brush.radialGradient(listOf(GoldLight, GoldDark)))
            .clickable { showAddCustomDialog = true },
            contentAlignment = Alignment.Center) {
            Text("+", fontSize = 28.sp, color = NavyDark, fontWeight = FontWeight.Bold)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PremiumTeamCard(
    team: Team,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onLongPress: () -> Unit
) {
    Box(modifier = Modifier
        .fillMaxWidth()
        .shadow(8.dp, RoundedCornerShape(20.dp))
        .clip(RoundedCornerShape(20.dp))
        .background(CardGradient)
        .combinedClickable(onClick = onClick, onLongClick = onLongPress)
    ) {
        Box(modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(GoldGradient))
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(Brush.radialGradient(listOf(Gold.copy(alpha = 0.3f), NavyDark))),
                contentAlignment = Alignment.Center) {
                Text(team.shortName.take(3), fontSize = 13.sp,
                    fontWeight = FontWeight.Bold, color = Gold)
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(team.name, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Gold)
                Spacer(modifier = Modifier.height(2.dp))
                Text("${team.country} ${team.league}", fontSize = 12.sp, color = TextGray)
                Spacer(modifier = Modifier.height(6.dp))
                Box(modifier = Modifier
                    .height(1.dp)
                    .fillMaxWidth(0.6f)
                    .background(GoldGradientLeft))
                Spacer(modifier = Modifier.height(6.dp))
                Text(when (team.type) {
                    TeamType.CLUB -> "⚽ Klub"
                    TeamType.NATIONAL -> "🌍 Reprezentacja"
                    TeamType.CUSTOM -> "📋 Własna drużyna"
                }, fontSize = 11.sp, color = TextGray)
            }
            Image(
                painter = painterResource(id = R.drawable.ic_favorite_border),
                contentDescription = "ulubiona",
                modifier = Modifier.size(24.dp),
                colorFilter = androidx.compose.ui.graphics.ColorFilter
                    .tint(Gold)
            )
        }
    }
}

// ── Element listy drużyny ─────────────────────────────────────

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TeamListItem(
    team: Team,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onLongPress: () -> Unit = {}
) {
    Row(modifier = Modifier
        .fillMaxWidth()
        .combinedClickable(onClick = onClick, onLongClick = onLongPress)
        .padding(vertical = 10.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically) {

        Box(modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(
                if (isFavorite)
                    Brush.radialGradient(listOf(Gold.copy(alpha = 0.4f), NavyCard))
                else Brush.radialGradient(listOf(NavyBorder, NavyCard))
            ),
            contentAlignment = Alignment.Center) {
            Text(team.shortName.take(3).uppercase(), fontSize = 10.sp,
                fontWeight = FontWeight.Bold, color = if (isFavorite) Gold else TextGray)
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(team.name, fontSize = 14.sp,
                    fontWeight = if (isFavorite) FontWeight.Bold else FontWeight.Normal,
                    color = if (isFavorite) Gold else TextWhite)
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text("${team.country}  ${team.league}", fontSize = 11.sp, color = TextGray)
        }

        if (isFavorite) {
            Image(
                painter = painterResource(id = R.drawable.ic_favorite_border),
                contentDescription = "ulubiona",
                modifier = Modifier.size(24.dp),
                colorFilter = androidx.compose.ui.graphics.ColorFilter
                    .tint(Gold)
            )
        }
    }
    Box(modifier = Modifier
        .fillMaxWidth()
        .height(1.dp)
        .background(NavyBorder.copy(alpha = 0.5f)))
}

// ── Dialog Premium ────────────────────────────────────────────

@Composable
fun PremiumDialog(
    onDismiss: () -> Unit,
    onNavigateToPremium: () -> Unit = {}
) {
    Dialog(onDismissRequest = onDismiss) {
        Box(modifier = Modifier
            .clip(RoundedCornerShape(24.dp))
            .background(NavyCard)
            .padding(2.dp)) {
            Box(modifier = Modifier
                .clip(RoundedCornerShape(22.dp))
                .background(CardGradient)) {
                Column(modifier = Modifier.padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(GoldGradient))
                    Spacer(modifier = Modifier.height(20.dp))
                    Text("Obecnie aplikacja pozwala dodać tylko 1 własną drużynę.",
                        fontSize = 13.sp, color = TextGray, textAlign = TextAlign.Center)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("OK", fontSize = 13.sp, color = TextGray,
                        modifier = Modifier.clickable { onDismiss() })
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(GoldGradient))
                }
            }
        }
    }
}

// ── Formularz dodawania własnej drużyny ───────────────────────

@Composable
fun AddCustomTeamDialog(
    hasExistingFavorite: Boolean,
    onDismiss: () -> Unit,
    onTeamAdded: (Team) -> Unit
) {
    var teamName by remember { mutableStateOf("") }
    var teamShortName by remember { mutableStateOf("") }
    var leagueName by remember { mutableStateOf("") }
    var nameError by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Box(modifier = Modifier
            .clip(RoundedCornerShape(24.dp))
            .background(NavyCard)) {
            Column(modifier = Modifier.padding(24.dp)) {
                Box(modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(GoldGradient))
                Spacer(modifier = Modifier.height(16.dp))
                Text("Dodaj własną drużynę", fontSize = 20.sp,
                    fontWeight = FontWeight.Bold, color = Gold)
                Text("Dowolna dyscyplina, dowolna liga lub rozgrywki!",
                    fontSize = 12.sp, color = TextGray)
                Spacer(modifier = Modifier.height(20.dp))

                // Pola formularza
                CustomField("Nazwa drużyny *", teamName, "np. Legia Warszawa", nameError) {
                    teamName = it; nameError = false }
                if (nameError) Text("Nazwa jest wymagana", fontSize = 11.sp, color = Color.Red)
                Spacer(modifier = Modifier.height(12.dp))
                CustomField("Skrót (3 litery)", teamShortName, "np. LEG") {
                    if (it.length <= 3) teamShortName = it.uppercase() }
                Spacer(modifier = Modifier.height(12.dp))
                CustomField("Liga / Rozgrywki", leagueName, "np. Ekstraklasa") { leagueName = it }
                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(NavyDark)
                        .clickable { onDismiss() }
                        .padding(vertical = 14.dp), contentAlignment = Alignment.Center) {
                        Text("Anuluj", color = TextGray, fontSize = 13.sp)
                    }
                    Box(modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Brush.horizontalGradient(listOf(GoldDark, Gold)))
                        .clickable {
                            if (teamName.isBlank()) nameError = true
                            else onTeamAdded(
                                Team(
                                    id = (System.currentTimeMillis() % Int.MAX_VALUE).toInt(),
                                    name = teamName.trim(),
                                    shortName = teamShortName.ifBlank {
                                        teamName.take(3).uppercase()
                                    },
                                    league = leagueName.ifBlank { "Własna liga" },
                                    country = "🏳️", type = TeamType.CUSTOM
                                )
                            )
                        }
                        .padding(vertical = 14.dp), contentAlignment = Alignment.Center) {
                        Text("Dodaj", color = NavyDark, fontSize = 13.sp,
                            fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
