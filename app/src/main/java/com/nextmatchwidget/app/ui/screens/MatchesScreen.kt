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

// Terminarz własnej drużyny.

// ── Matches Screen ──────────────────────────────────────────────
@Composable
fun MatchesScreen(
    customTeams: List<Team>,
    onMenuToggle: () -> Unit,
    onShowAd: () -> Unit = {}
) {
    val context = LocalContext.current
    val isPremium = MatchPreferences.isPremium(context)
    val matchLimit = if (isPremium) 50 else 5
    var selectedTeam by remember { mutableStateOf(customTeams.firstOrNull()) }
    val teamId = selectedTeam?.id ?: -1
    var matches by remember(teamId) {
        mutableStateOf(if (teamId != -1) loadCustomMatches(context, teamId) else emptyList())
    }
    var showAddDialog by remember { mutableStateOf(false) }
    var editMatch by remember { mutableStateOf<CustomMatch?>(null) }
    var showDeleteConfirm by remember { mutableStateOf<CustomMatch?>(null) }
    var showLimitDialog by remember { mutableStateOf(false) }

    // Dialog dodawania/edycji meczu
    if (showAddDialog || editMatch != null) {
        AddMatchDialog(
            teamName = selectedTeam?.name ?: "",
            existingMatch = editMatch,
            onDismiss = { showAddDialog = false; editMatch = null },
            onSave = { match ->
                onShowAd()
                val updated = if (editMatch != null) {
                    matches.map { if (it.id == match.id) match else it }
                } else {
                    matches + match
                }
                matches = updated
                saveCustomMatches(context, teamId, updated)
                showAddDialog = false
                editMatch = null
            }
        )
    }

    // Dialog potwierdzenia usunięcia
    if (showDeleteConfirm != null) {
        val matchToDelete = showDeleteConfirm!!
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = null },
            containerColor = NavyCard,
            title = { Text("Usuń mecz", color = TextWhite, fontWeight = FontWeight.Bold) },
            text = { Text("${matchToDelete.homeTeam} vs ${matchToDelete.awayTeam}",
                color = TextGray) },
            confirmButton = {
                Box(modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.Red.copy(alpha = 0.7f))
                    .clickable {
                        val updated = matches.filter { it.id != matchToDelete.id }
                        matches = updated
                        saveCustomMatches(context, teamId, updated)
                        showDeleteConfirm = null
                    }
                    .padding(horizontal = 16.dp, vertical = 8.dp)) {
                    Text("Usuń", color = TextWhite, fontSize = 13.sp)
                }
            },
            dismissButton = {
                Box(modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(NavyDark)
                    .clickable { showDeleteConfirm = null }
                    .padding(horizontal = 16.dp, vertical = 8.dp)) {
                    Text("Anuluj", color = TextGray, fontSize = 13.sp)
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

            if (selectedTeam == null) {
                item {
                    EmptySection("Najpierw wybierz 'Dodaj drużynę'")
                }
            } else {
                // Info o drużynie
                item {
                    val team = selectedTeam ?: return@item

                    Box(modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(CardGradient)
                    ) {
                        Box(modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(GoldGradient))
                        Row(modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(Gold.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center) {
                                Text(team.shortName.take(3),
                                    fontSize = 11.sp, color = Gold,
                                    fontWeight = FontWeight.Bold)
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(team.name, fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold, color = Gold)
                                Text("${team.country} ${team.league}",
                                    fontSize = 12.sp, color = TextGray)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("${matches.size} / $matchLimit", fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (matches.size >= matchLimit) Color(0xFFFF5555) else Gold)
                                Text("meczów", fontSize = 10.sp, color = TextGray)
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        val progress = (matches.size.toFloat() / matchLimit).coerceIn(0f, 1f)
                        Box(modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(NavyBorder)) {
                            Box(modifier = Modifier
                                .fillMaxWidth(progress)
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(
                                    if (progress >= 1f)
                                        Brush.horizontalGradient(
                                            listOf(
                                                Color(0xFFFF5555),
                                                Color(0xFFFF5555)
                                            )
                                        )
                                    else Brush.horizontalGradient(listOf(GoldDark, GoldLight))
                                ))
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Wersja Free = 5 meczów. 👑 Premium = 50 meczów.", fontSize = 11.sp, color = Gold)

                    if (matches.size >= matchLimit && !isPremium) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Limit osiągnięty. 👑 Premium = 50 meczów.",
                            fontSize = 11.sp, color = Color(0xFFFF5555))
                    }
                    Spacer(modifier = Modifier.height(20.dp))
                }

                if (matches.isEmpty()) {
                    item {
                        Column(modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("📅", fontSize = 48.sp)
                            Spacer(modifier = Modifier.height(16.dp))
                            Text("Brak meczów", fontSize = 18.sp,
                                fontWeight = FontWeight.Bold, color = TextWhite)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Dodaj mecze drużyny ręcznie",
                                fontSize = 13.sp, color = TextGray,
                                textAlign = TextAlign.Center)
                        }
                    }
                } else {
                    item {
                        SectionHeader("📅", "Zaplanowane mecze")
                        Text("Przytrzymaj mecz na liście, aby usunąć",
                            fontSize = 11.sp, color = TextGray)
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    // Sortuj po dacie
                    val sortedMatches = matches.sortedBy { "${it.date} ${it.time}" }

                    items(sortedMatches) { match ->
                        MatchListItem(
                            match = match,
                            onEdit = { editMatch = it },
                            onDelete = { showDeleteConfirm = it }
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }

                item { Spacer(modifier = Modifier.height(100.dp)) }
            }
        }

        // FAB dodaj mecz
        if (selectedTeam != null) {
            val atLimit = matches.size >= matchLimit
            Box(modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(24.dp)
                .shadow(12.dp, CircleShape)
                .size(60.dp)
                .clip(CircleShape)
                .background(
                    if (atLimit) Brush.radialGradient(listOf(NavyBorder, NavyCard))
                    else Brush.radialGradient(listOf(GoldLight, GoldDark))
                )
                .clickable { if (atLimit) showLimitDialog = true else showAddDialog = true },
                contentAlignment = Alignment.Center) {
                Text(
                    if (atLimit) "👑" else "+",
                    fontSize = if (atLimit) 22.sp else 28.sp,
                    color = if (atLimit) Gold else NavyDark,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MatchListItem(
    match: CustomMatch,
    onEdit: (CustomMatch) -> Unit,
    onDelete: (CustomMatch) -> Unit
) {
    val context = LocalContext.current

    Box(modifier = Modifier
        .fillMaxWidth()
        .shadow(4.dp, RoundedCornerShape(16.dp))
        .clip(RoundedCornerShape(16.dp))
        .background(CardGradient)
        .combinedClickable(
            onClick = { onEdit(match) },
            onLongClick = { onDelete(match) }
        )
    ) {
        Box(modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(GoldGradient))
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    // Drużyny
                    Text(
                        "${match.homeTeam}  vs  ${match.awayTeam}",
                        fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextWhite
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    // Rozgrywki
                    Text(match.competition, fontSize = 11.sp, color = Gold)
                }
                // Edytuj przycisk
                Box(modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(Gold.copy(alpha = 0.15f))
                    .clickable { onEdit(match) }
                    .padding(horizontal = 10.dp, vertical = 6.dp)) {
                    Text("✎", fontSize = 14.sp, color = Gold)
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Box(modifier = Modifier
                .fillMaxWidth()
                .height(1.dp))
            Spacer(modifier = Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("📅 ${match.date}", fontSize = 12.sp, color = TextGray)
                Text("  •  ", fontSize = 12.sp, color = TextGray)
                Text("🕐 ${match.time}", fontSize = 12.sp, color = Gold,
                    fontWeight = FontWeight.Bold)
                Text("  •  ", fontSize = 12.sp, color = TextGray)
                if (MatchPreferences.isPremium(context)) {
                    Text("📺 ${match.tvChannel}", fontSize = 11.sp, color = TextGray)
                }
            }
        }
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun AddMatchDialog(
    teamName: String,
    existingMatch: CustomMatch? = null,
    onDismiss: () -> Unit,
    onSave: (CustomMatch) -> Unit
) {
    val context = LocalContext.current
    val teamId = loadTeamId(context)

    var isHome by remember { mutableStateOf(true) }
    var rival by remember { mutableStateOf("") }
    var rivalError by remember { mutableStateOf(false) }
    var competition by remember { mutableStateOf(existingMatch?.competition ?: "") }
    var tvChannel by remember { mutableStateOf(existingMatch?.tvChannel ?: "") }

    // DatePicker state
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    val initialMillis = remember {
        existingMatch?.date?.let {
            try { SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).parse(it)?.time }
            catch (e: Exception) { null }
        } ?: System.currentTimeMillis()
    }
    val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
    val initialHour = existingMatch?.time?.substringBefore(":")?.toIntOrNull() ?: 20
    val initialMinute = existingMatch?.time?.substringAfter(":")?.toIntOrNull() ?: 0
    val timePickerState = rememberTimePickerState(
        initialHour = initialHour, initialMinute = initialMinute, is24Hour = true)

    val selectedDate by remember(datePickerState.selectedDateMillis) {
        derivedStateOf {
            datePickerState.selectedDateMillis?.let {
                SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(it))
            } ?: existingMatch?.date ?: ""
        }
    }
    val selectedDateDisplay by remember(datePickerState.selectedDateMillis) {
        derivedStateOf {
            datePickerState.selectedDateMillis?.let {
                SimpleDateFormat("EEE, d MMM yyyy", Locale.getDefault()).format(Date(it))
            } ?: "Wybierz datę"
        }
    }
    val selectedTime by remember(timePickerState.hour, timePickerState.minute) {
        derivedStateOf { String.format("%02d:%02d", timePickerState.hour, timePickerState.minute) }
    }

    if (showDatePicker) {
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("OK", color = Gold) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Anuluj", color = TextGray) }
            }
        ) { DatePicker(state = datePickerState) }
    }

    if (showTimePicker) {
        Dialog(onDismissRequest = { showTimePicker = false }) {
            Box(modifier = Modifier
                .clip(RoundedCornerShape(20.dp))
                .background(NavyCard)
                .padding(24.dp)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Wybierz godzinę", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Gold)
                    Spacer(modifier = Modifier.height(16.dp))
                    TimePicker(state = timePickerState)
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(NavyDark)
                            .clickable { showTimePicker = false }
                            .padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                            Text("Anuluj", color = TextGray)
                        }
                        Box(modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Brush.horizontalGradient(listOf(GoldDark, Gold)))
                            .clickable { showTimePicker = false }
                            .padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                            Text("OK", color = NavyDark, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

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

                Text(
                    if (existingMatch != null) "Edytuj mecz" else "Dodaj mecz",
                    fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Gold
                )
                Spacer(modifier = Modifier.height(20.dp))

                // Toggle Dom/Wyjazd
                Text("Typ meczu", fontSize = 12.sp, color = Gold)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isHome) Gold else NavyBorder)
                            .clickable { isHome = true }
                            .padding(vertical = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("🏠 Dom", fontSize = 13.sp,
                            color = if (isHome) NavyDark else TextGray,
                            fontWeight = FontWeight.Bold)
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (!isHome) Gold else NavyBorder)
                            .clickable { isHome = false }
                            .padding(vertical = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("✈️ Wyjazd", fontSize = 13.sp,
                            color = if (!isHome) NavyDark else TextGray,
                            fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))

                Box(modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(NavyDark)
                    .padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.fillMaxWidth()) {
                        Text(
                            if (isHome) teamName else (rival.ifBlank { "Rywal" }),
                            fontSize = 13.sp, color = if (isHome) Gold else TextGray,
                            fontWeight = FontWeight.Bold
                        )
                        Text("  vs  ", fontSize = 11.sp, color = TextGray)
                        Text(
                            if (isHome) (rival.ifBlank { "Rywal" }) else teamName,
                            fontSize = 13.sp, color = if (!isHome) Gold else TextGray,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))

                // Pole rywal
                CustomField("Rywal *", rival, "np. FC Barcelona", rivalError) {
                    rival = it; rivalError = false
                }
                if (rivalError) Text("Wymagane", fontSize = 11.sp, color = Color.Red)
                Spacer(modifier = Modifier.height(10.dp))

                Text("Data meczu *", fontSize = 12.sp, color = Gold)
                Spacer(modifier = Modifier.height(6.dp))
                Box(modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(NavyDark)
                    .clickable { showDatePicker = true }
                    .padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("📅", fontSize = 18.sp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(selectedDateDisplay, fontSize = 13.sp,
                                color = if (selectedDate.isEmpty()) TextGray else TextWhite)
                            if (selectedDate.isNotEmpty())
                                Text(selectedDate, fontSize = 10.sp, color = TextGray)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))

                Text("Godzina *", fontSize = 12.sp, color = Gold)
                Spacer(modifier = Modifier.height(6.dp))
                Box(modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(NavyDark)
                    .clickable { showTimePicker = true }
                    .padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("🕐", fontSize = 18.sp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(selectedTime, fontSize = 16.sp, color = Gold, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))

                CustomField("Rozgrywki", competition, "np. La Liga, Ekstraklasa") {
                    competition = it }
                Spacer(modifier = Modifier.height(10.dp))

                if (MatchPreferences.isPremium(context)) {
                    CustomField("Kanał TV", tvChannel, "np. Canal+, Eleven Sports") {
                        tvChannel = it
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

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
                            rivalError = rival.isBlank()
                            if (!rivalError && selectedDate.isNotEmpty()) {
                                onSave(
                                    CustomMatch(
                                        id = existingMatch?.id ?: System.currentTimeMillis(),
                                        homeTeam = if (isHome) teamName else rival.trim(),
                                        awayTeam = if (isHome) rival.trim() else teamName,
                                        date = selectedDate,
                                        time = selectedTime,
                                        competition = competition.trim()
                                            .ifBlank { "Mecz towarzyski" },
                                        tvChannel = tvChannel.trim().ifBlank { "-" },
                                        teamId = teamId
                                    )
                                )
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

// ── Karta ulubionej drużyny (premium wygląd) ─────────────────
