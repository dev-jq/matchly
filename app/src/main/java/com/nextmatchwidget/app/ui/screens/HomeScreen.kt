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

// Ekran główny.

@Composable
fun HomeScreen(
    favoriteTeam: Team?,
    customTeams: List<Team>,
    onMenuToggle: () -> Unit,
    onNavigateToTeams: () -> Unit,
    onAddCustomTeam: () -> Unit,
    onNavigateToMatches: () -> Unit,
    onShowAd: () -> Unit = {}
) {
    val context = LocalContext.current

    LazyColumn(modifier = Modifier
        .fillMaxSize()
        .padding(horizontal = 20.dp)) {
        item {
            Spacer(modifier = Modifier.height(20.dp))
            AppHeader(onMenuToggle = onMenuToggle)
            Spacer(modifier = Modifier.height(24.dp))
        }

        // Karty główne
        item {
            Row(modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)) {

                // LEWY — Moja drużyna (serce SVG)
                Box(modifier = Modifier
                    .weight(1f)
                    .shadow(8.dp, RoundedCornerShape(20.dp))
                    .clip(RoundedCornerShape(20.dp))
                    .background(CardGradient)
                    .clickable { onNavigateToTeams() }
                ) {
                    Box(modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(GoldGradient))
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(Gold.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center) {
                                Image(
                                    painter = painterResource(id = R.drawable.ic_favorite_border),
                                    contentDescription = "ulubiona",
                                    modifier = Modifier.size(18.dp),
                                    colorFilter = androidx.compose.ui.graphics.ColorFilter
                                        .tint(Gold)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Obserwowana drużyna", fontSize = 12.sp,
                                color = TextGray, fontWeight = FontWeight.Medium)
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        if (favoriteTeam != null) {
                            Text(favoriteTeam.name, fontSize = 15.sp,
                                fontWeight = FontWeight.Bold, color = TextWhite)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text("${favoriteTeam.country} ${favoriteTeam.league}",
                                fontSize = 11.sp, color = TextGray)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(when (favoriteTeam.type) {
                                TeamType.CLUB -> "⚽ Klub"
                                TeamType.NATIONAL -> "🌍 Reprezentacja"
                                TeamType.CUSTOM -> "📋 Własna"
                            }, fontSize = 10.sp, color = Gold)
                        } else {
                            Text("Nie masz wybranej drużyny do obserwowania", fontSize = 13.sp, color = TextGray)
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Box(modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Brush.horizontalGradient(listOf(GoldDark, Gold)))
                            .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center) {
                            Text(if (favoriteTeam != null) "Zmień" else "Wybierz drużynę",
                                fontSize = 11.sp, color = NavyDark, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // PRAWY — Własna drużyna / terminarz drużyny
                val hasCustomTeam = customTeams.isNotEmpty()
                val customTeam = customTeams.firstOrNull()
                val customMatches = if (customTeam != null)
                    loadCustomMatches(context, customTeam.id) else emptyList()
                val nextMatch = customMatches
                    .filter { it.date >= SimpleDateFormat("yyyy-MM-dd",
                        Locale.getDefault()).format(Date()) }
                    .sortedBy { "${it.date} ${it.time}" }
                    .firstOrNull()

                Box(modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 160.dp)
                    .shadow(8.dp, RoundedCornerShape(20.dp))
                    .clip(RoundedCornerShape(20.dp))
                    .background(CardGradient)
                    .clickable {
                        if (hasCustomTeam) onNavigateToMatches()
                        else onAddCustomTeam()
                    }
                ) {
                    Box(modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(GoldGradient))
                    Column(
                        modifier = Modifier
                            .padding(16.dp)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(Gold.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center) {
                                Text(if (hasCustomTeam) "📅" else "➕", fontSize = 16.sp)
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(if (hasCustomTeam) "Własny terminarz" else "Własna drużyna",
                                fontSize = 12.sp, color = TextGray, fontWeight = FontWeight.Medium)
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        if (hasCustomTeam && customTeam != null) {
                            Text(customTeam.name, fontSize = 15.sp,
                                fontWeight = FontWeight.Bold, color = TextWhite)
                            Spacer(modifier = Modifier.height(4.dp))
                            if (nextMatch != null) {
                                Text("${nextMatch.homeTeam} vs ${nextMatch.awayTeam}",
                                    fontSize = 11.sp, color = TextLight,
                                    maxLines = 1)
                                Text("${nextMatch.date} • ${nextMatch.time}",
                                    fontSize = 10.sp, color = TextGray)
                            } else {
                                Text("Brak zaplanowanych meczów",
                                    fontSize = 11.sp, color = TextGray)
                            }
                        } else {
                            Text("Własna drużyna", fontSize = 15.sp,
                                fontWeight = FontWeight.Bold, color = TextWhite)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("Dowolna dyscyplina i terminarz w apce!",
                                fontSize = 11.sp, color = TextGray)
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Box(modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Brush.horizontalGradient(listOf(GoldDark, Gold)))
                            .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center) {
                            Text(
                                if (hasCustomTeam) "Uzupełnij" else "Dodaj",
                                fontSize = 11.sp,
                                color = NavyDark,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(28.dp))
        }

        // Sekcja Jak dodać widget
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier
                    .width(3.dp)
                    .height(18.dp)
                    .background(
                        Brush.verticalGradient(listOf(Gold, GoldDark)),
                        RoundedCornerShape(2.dp)
                    ))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Jak dodać widget?", fontSize = 15.sp,
                    fontWeight = FontWeight.Bold, color = Gold)
            }
            Spacer(modifier = Modifier.height(16.dp))

            // Siatka 2x2 kroków
            val steps = listOf(
                Triple("📱", "Przytrzymaj", "ekran główny"),
                Triple("▦", "Wybierz", "'Widgety'"),
                Triple("🔍️", "Znajdź", "Matchly"),
                Triple("👆", "Przeciągnij", "na ekran")
            )

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                steps.chunked(2).forEach { rowItems ->
                    Row(modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        rowItems.forEach { (icon, title, subtitle) ->
                            Box(modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(NavyCard)
                                .padding(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(Gold.copy(alpha = 0.12f)),
                                        contentAlignment = Alignment.Center) {
                                        Text(icon, fontSize = 18.sp, color = TextWhite)
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(title, fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold, color = TextWhite)
                                        Text(subtitle, fontSize = 10.sp, color = TextGray)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(28.dp))
        }

        // Reklama
        item {
            val isPremium = MatchPreferences.isPremium(context)
            if (!isPremium) {
                AndroidView(
                    modifier = Modifier
                        .fillMaxWidth()
                        .wrapContentHeight()
                        .clip(RoundedCornerShape(12.dp)),
                    factory = { ctx ->
                        com.google.android.gms.ads.AdView(ctx).apply {
                            setAdSize(com.google.android.gms.ads.AdSize.MEDIUM_RECTANGLE)
                            adUnitId = BuildConfig.ADMOB_BANNER_ID
                            loadAd(com.google.android.gms.ads.AdRequest.Builder().build())
                        }
                    }
                )
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}

// ── Teams Screen ──────────────────────────────────────────────
