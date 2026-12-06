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

// Ustawienia aplikacji i widgetów.

@Composable
fun SettingsScreen(onMenuToggle: () -> Unit) {
    val context = LocalContext.current
    var showLogo by remember { mutableStateOf(MatchPreferences.showLogo(context)) }
    var showTv by remember { mutableStateOf(MatchPreferences.showTvChannel(context)) }
    var showVenue by remember { mutableStateOf(MatchPreferences.showVenue(context)) }
    var use24h by remember { mutableStateOf(MatchPreferences.use24h(context)) }
    var awayIconPref by remember { mutableStateOf(MatchPreferences.getAwayIcon(context)) }
    var savedSnackbar by remember { mutableStateOf("") }
    var bgAlpha by remember { mutableStateOf(MatchPreferences.bgTransparency(context)) }
    var language by remember { mutableStateOf(MatchPreferences.appLanguage(context)) }
    val isPremium = MatchPreferences.isPremium(context)
    var selectedColor by remember {
        mutableStateOf(MatchPreferences.getWidgetBgColor(context))
    }

    LazyColumn(modifier = Modifier
        .fillMaxSize()
        .padding(horizontal = 20.dp)) {
        item {
            Spacer(modifier = Modifier.height(20.dp))
            AppHeader(onMenuToggle = onMenuToggle)
            Spacer(modifier = Modifier.height(24.dp))
        }

        item {
            if (savedSnackbar.isNotEmpty()) {
                LaunchedEffect(savedSnackbar) {
                    kotlinx.coroutines.delay(2500)
                    savedSnackbar = ""
                }
                Box(modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Gold.copy(alpha = 0.2f))
                    .padding(14.dp)) {
                    Text(savedSnackbar, fontSize = 13.sp, color = Gold,
                        fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
        }

        item {
            // Karta ustawień widgetu
            Box(modifier = Modifier
                .fillMaxWidth()
                .shadow(8.dp, RoundedCornerShape(20.dp))
                .clip(RoundedCornerShape(20.dp))
                .background(CardGradient)) {
                Box(modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(GoldGradient))
                Column(modifier = Modifier.padding(20.dp)) {
                    Text("Wygląd widgetu", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Gold)
                    Spacer(modifier = Modifier.height(16.dp))
                    SettingRow("🖼", "Logo", "Grafika w widgecie", showLogo) {
                        showLogo = it; MatchPreferences.setShowLogo(context, it)
                        savedSnackbar = "✓ Zapisano"
                    }
                    GoldDivider()
                    SettingRow("🕐", "Format 24h", "21:30 zamiast 9:30 PM", use24h) {
                        use24h = it; MatchPreferences.setUse24h(context, it)
                        savedSnackbar = "✓ Zapisano"
                    }
                    SettingRowLocked("📺", "Kanał TV 👑", "Nazwa stacji w widgecie", showTv, isPremium) {
                        showTv = it; MatchPreferences.setShowTvChannel(context, it)
                        savedSnackbar = "✓ Zapisano"
                    }
                    GoldDivider()
                    SettingRowLocked("📍", "Lokalizacja 👑", "Miasto i stadion (4x2)", showVenue, isPremium) {
                        showVenue = it; MatchPreferences.setShowVenue(context, it)
                        savedSnackbar = "✓ Zapisano"
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        item {
            // Kolor tła widgetu — tylko Premium
            Box(modifier = Modifier.fillMaxWidth()
                .shadow(8.dp, RoundedCornerShape(20.dp))
                .clip(RoundedCornerShape(20.dp))
                .background(CardGradient)
                .alpha(if (isPremium) 1f else 0.6f) // przygaszone gdy Free
            ) {
                Box(modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(GoldGradient))
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("🎨  Kolor tła widgetu", fontSize = 16.sp,
                            fontWeight = FontWeight.Bold, color = Gold)
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(Brush.horizontalGradient(listOf(GoldDark, Gold)))
                            .padding(horizontal = 6.dp, vertical = 2.dp)) {
                            Text("👑", fontSize = 9.sp, color = NavyDark)
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    // 6 predefiniowanych kolorów
                    val colors = listOf(
                        android.graphics.Color.argb(220, 0x0D, 0x0D, 0x2B) to "Granat",
                        android.graphics.Color.argb(220, 0x1A, 0x1A, 0x1A) to "Czerń",
                        android.graphics.Color.argb(220, 0x0D, 0x2B, 0x0D) to "Zieleń",
                        android.graphics.Color.argb(220, 0x2B, 0x0D, 0x0D) to "Burgund",
                        android.graphics.Color.argb(220, 0x2B, 0x1A, 0x00) to "Brąz",
                        android.graphics.Color.argb(220, 0x00, 0x1A, 0x2B) to "Petrol"
                    )
                    var selectedColor by remember {
                        mutableStateOf(MatchPreferences.getWidgetBgColor(context))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        colors.forEach { (colorInt, name) ->
                            val col = Color(colorInt.toLong() and 0xFFFFFFFFL)
                            Box(modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(col)
                                .then(
                                    if (selectedColor == colorInt)
                                        Modifier.border(2.dp, Gold, RoundedCornerShape(8.dp))
                                    else Modifier
                                )
                                .clickable {
                                    if (!isPremium) return@clickable
                                    selectedColor = colorInt
                                    MatchPreferences.setWidgetBgColor(context, colorInt)
                                    savedSnackbar = "✓ Zapisano"
                                })
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Zmiany widoczne po odświeżeniu widgetu ↺",
                        fontSize = 10.sp, color = TextGray)
                }
            }
            Spacer(modifier = Modifier.height(16.dp))

            // Przezroczystość
            Box(modifier = Modifier
                .fillMaxWidth()
                .shadow(8.dp, RoundedCornerShape(20.dp))
                .clip(RoundedCornerShape(20.dp))
                .background(CardGradient)) {
                Box(modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(GoldGradient))
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("🎨", fontSize = 20.sp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Przezroczystość tła", fontSize = 14.sp,
                                color = TextWhite, fontWeight = FontWeight.Medium)
                            Text("${(bgAlpha * 100).toInt()}%",
                                fontSize = 12.sp, color = TextGray)
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Slider(value = bgAlpha,
                        onValueChange = { bgAlpha = it; MatchPreferences.setBgTransparency(context, it) },
                        valueRange = 0.3f..1.0f,
                        colors = SliderDefaults.colors(thumbColor = Gold,
                            activeTrackColor = Gold, inactiveTrackColor = NavyBorder))
                }
            }
            Spacer(modifier = Modifier.height(16.dp))

            // Ikona wyjazdu — samolot FREE, bus/auto PREMIUM
            Box(
                modifier = Modifier.fillMaxWidth()
                    .shadow(8.dp, RoundedCornerShape(20.dp))
                    .clip(RoundedCornerShape(20.dp))
                    .background(CardGradient)
            ) {
                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(GoldGradient))
                Column(modifier = Modifier.padding(20.dp)) {
                    Text("✈️  Ikona wyjazdu", fontSize = 16.sp,
                        fontWeight = FontWeight.Bold, color = Gold)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Wyświetlana gdy drużyna gra na wyjeździe",
                        fontSize = 11.sp, color = TextGray)
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            AwayIcon.PLANE to "✈️ Samolot",
                            AwayIcon.BUS to "🚌 Autokar",
                            AwayIcon.CAR to "🚗 Auto"
                        ).forEach { (icon, label) ->
                            val locked = icon != AwayIcon.PLANE && !isPremium
                            Box(
                                modifier = Modifier.weight(1f).clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (awayIconPref == icon && !locked)
                                            Brush.horizontalGradient(listOf(GoldDark, Gold))
                                        else Brush.horizontalGradient(listOf(NavyBorder, NavyBorder))
                                    )
                                    .clickable {
                                        if (!locked) {
                                            awayIconPref = icon
                                            MatchPreferences.setAwayIcon(context, icon)
                                            savedSnackbar = "✓ Zapisano"
                                        }
                                    }
                                    .padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    if (locked) "$label 👑" else label,
                                    fontSize = 11.sp,
                                    color = if (awayIconPref == icon && !locked) NavyDark
                                    else if (locked) TextGray.copy(alpha = 0.5f)
                                    else TextGray,
                                    fontWeight = if (awayIconPref == icon && !locked)
                                        FontWeight.Bold else FontWeight.Normal,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))

            // Własna grafika — widget Premium 4x2
            val teamId = loadTeamId(context)
            var logoPath by remember {
                mutableStateOf(
                    if (teamId != -1) MatchPreferences.getCustomLogoUri(context, teamId) else null
                )
            }
            var showLogoConfirmDialog by remember { mutableStateOf(false) }
            var pendingLogoUri by remember { mutableStateOf<android.net.Uri?>(null) }

            val logoLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.GetContent()
            ) { uri ->
                uri?.let {
                    pendingLogoUri = it
                    showLogoConfirmDialog = true
                }
            }

            // Dialog potwierdzenia praw
            if (showLogoConfirmDialog && pendingLogoUri != null) {
                Dialog(onDismissRequest = { showLogoConfirmDialog = false; pendingLogoUri = null }) {
                    Box(modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(NavyCard)) {
                        Column(modifier = Modifier.padding(24.dp)) {
                            Box(modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(GoldGradient))
                            Spacer(modifier = Modifier.height(16.dp))
                            Text("⚖️  Oświadczenie", fontSize = 16.sp,
                                fontWeight = FontWeight.Bold, color = Gold)
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                "Wgrywając tę grafikę oświadczam, że:\n\n" +
                                        "• Posiadam pełne prawa autorskie lub licencję\n" +
                                        "• Grafika nie narusza praw osób trzecich\n" +
                                        "• Biorę pełną odpowiedzialność za użycie tej grafiki\n\n" +
                                        "Matchly nie ponosi odpowiedzialności za treść wgranej grafiki.",
                                fontSize = 12.sp, color = TextLight
                            )
                            Spacer(modifier = Modifier.height(20.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Box(modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(NavyDark)
                                    .clickable {
                                        showLogoConfirmDialog = false; pendingLogoUri = null
                                    }
                                    .padding(vertical = 12.dp),
                                    contentAlignment = Alignment.Center) {
                                    Text("Anuluj", color = TextGray, fontSize = 13.sp)
                                }
                                Box(modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Brush.horizontalGradient(listOf(GoldDark, Gold)))
                                    .clickable {
                                        val savedPath = MatchPreferences.saveCustomLogoFromUri(
                                            context, teamId, pendingLogoUri!!
                                        )
                                        if (savedPath != null) logoPath = savedPath
                                        showLogoConfirmDialog = false
                                        pendingLogoUri = null
                                    }
                                    .padding(vertical = 12.dp),
                                    contentAlignment = Alignment.Center) {
                                    Text("Akceptuję i wgraj", color = NavyDark,
                                        fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            Box(modifier = Modifier
                .fillMaxWidth()
                .shadow(8.dp, RoundedCornerShape(20.dp))
                .clip(RoundedCornerShape(20.dp))
                .background(CardGradient)) {
                Box(modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(GoldGradient))
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("🖼️", fontSize = 20.sp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Zastąp grafikę z logo Matchly", fontSize = 14.sp,
                                color = TextWhite, fontWeight = FontWeight.Medium)
                            Text("Widoczna w widgecie Premium 4x2",
                                fontSize = 11.sp, color = TextGray)
                        }
                        Box(modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Brush.horizontalGradient(listOf(GoldDark, Gold)))
                            .padding(horizontal = 8.dp, vertical = 3.dp)) {
                            Text("👑 Premium", fontSize = 10.sp, color = NavyDark,
                                fontWeight = FontWeight.Bold)
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(NavyDark), contentAlignment = Alignment.Center) {
                            if (logoPath != null) {
                                Image(
                                    painter = rememberAsyncImagePainter(logoPath),
                                    contentDescription = "Grafika",
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(12.dp)))
                            } else {
                                Text("🖼️", fontSize = 24.sp)
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Box(modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(Gold.copy(alpha = 0.15f))
                                .clickable { logoLauncher.launch("image/*") }
                                .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center) {
                                Text(if (logoPath != null) "Zmień własną grafikę"
                                else "Wgraj własną grafikę",
                                    fontSize = 13.sp, color = Gold, fontWeight = FontWeight.Bold)
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("Oświadczam, że posiadam prawa do tej grafiki",
                                fontSize = 10.sp, color = TextGray)
                        }
                        if (logoPath != null) {
                            Box(modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color.Red.copy(alpha = 0.2f))
                                .clickable {
                                    MatchPreferences.clearCustomLogo(context, teamId)
                                    logoPath = null
                                }
                                .padding(horizontal = 8.dp, vertical = 6.dp)) {
                                Text("✕", fontSize = 14.sp, color = Color.Red.copy(alpha = 0.8f))
                            }
                        }
                    }
                    if (logoPath != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("✓ Grafika zostanie użyta w widgecie Premium po odświeżeniu",
                            fontSize = 11.sp, color = Gold)
                    }
                }
            }
        }

        item {
            // Język
            Box(modifier = Modifier
                .fillMaxWidth()
                .shadow(8.dp, RoundedCornerShape(20.dp))
                .clip(RoundedCornerShape(20.dp))
                .background(CardGradient)) {
                Box(modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(GoldGradient))
                Column(modifier = Modifier.padding(20.dp)) {
                    Text("🌍  Język widgetu", fontSize = 16.sp,
                        fontWeight = FontWeight.Bold, color = Gold)
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        listOf("pl" to "🇵🇱  PL", "en" to "🏴  EN")
                            .forEach { (code, label) ->
                                Box(modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (language == code)
                                            Brush.horizontalGradient(listOf(GoldDark, Gold))
                                        else Brush.horizontalGradient(
                                            listOf(
                                                NavyBorder,
                                                NavyBorder
                                            )
                                        )
                                    )
                                    .clickable {
                                        language = code
                                        MatchPreferences.setAppLanguage(context, code)
                                        (context as? ComponentActivity)?.recreate()
                                    }
                                    .padding(vertical = 12.dp),
                                    contentAlignment = Alignment.Center) {
                                    Text(label, fontSize = 13.sp,
                                        color = if (language == code) NavyDark else TextGray,
                                        fontWeight = if (language == code) FontWeight.Bold
                                        else FontWeight.Normal)
                                }
                            }
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        item {
            Box(modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Gold.copy(alpha = 0.08f))
                .padding(16.dp)) {
                Text("Zmiany zostaną zastosowane po odswieżeniu widgetu",
                    fontSize = 12.sp, color = TextGray, textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth())
            }
            Spacer(modifier = Modifier.height(30.dp))
        }
    }
}
