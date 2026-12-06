package com.nextmatchwidget.app.ui.components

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
import androidx.compose.ui.graphics.SolidColor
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
import com.nextmatchwidget.app.ui.screens.*
import com.nextmatchwidget.app.ui.theme.*
import com.nextmatchwidget.app.widget.MatchWidget
import com.nextmatchwidget.app.widget.MatchWidgetLarge
import com.nextmatchwidget.app.widget.MatchWidgetSmall

// Wspólne komponenty UI (wygląd bez zmian — przeniesione z MainActivity.kt).

@Composable
fun GoldDivider() {
    Box(modifier = Modifier
        .fillMaxWidth()
        .height(1.dp)
        .background(Gold.copy(alpha = 0.15f)))
}

@Composable
fun GoldLineDivider() {
    Box(modifier = Modifier
        .fillMaxWidth()
        .height(1.dp)
        .background(GoldGradient))
}

@Composable
fun MenuItemRow(
    icon: String,
    title: String,
    badge: String? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(icon, fontSize = 18.sp)
        Spacer(modifier = Modifier.width(12.dp))
        Text(title, fontSize = 14.sp, color = TextWhite,
            modifier = Modifier.weight(1f))
        // Badge ze skrótem drużyny
        if (badge != null) {
            Text("($badge)", fontSize = 12.sp, color = Gold,
                fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun AppHeader(onMenuToggle: () -> Unit, subtitle: String = "Następny mecz w zasięgu wzroku") {
    val context = LocalContext.current
    val isPremium = MatchPreferences.isPremium(context)
    Column {
        Row(modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Logo aplikacji 2.0 (osobny plik — widgety nadal używają R.drawable.matchly_logo)
                Image(
                    painter = painterResource(id = R.drawable.matchly_logo_app),
                    contentDescription = "Matchly logo",
                    modifier = Modifier.size(56.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text("Matchly", fontSize = 28.sp, fontWeight = FontWeight.ExtraBold,
                        color = TextWhite, letterSpacing = (-0.5).sp)
                    Row(verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(subtitle, fontSize = 11.sp, color = TextGray, letterSpacing = 0.5.sp)
                        val isPremium = MatchPreferences.isPremium(LocalContext.current)
                        if (isPremium) {
                            MatchlyPremiumBadge()
                        } else {
                            Box(modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(NavyBorder)
                                .padding(horizontal = 6.dp, vertical = 2.dp)) {
                                Text("Free", fontSize = 9.sp, color = TextGray, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
            Box(modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(NavyCard)
                .clickable { onMenuToggle() },
                contentAlignment = Alignment.Center) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    repeat(3) {
                        Box(modifier = Modifier
                            .width(18.dp)
                            .height(2.dp)
                            .background(Gold, RoundedCornerShape(1.dp)))
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        GoldLineDivider()
    }
}

@Composable
fun SectionHeader(icon: String, title: String) {
    Row(verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(vertical = 10.dp)) {
        Box(modifier = Modifier
            .width(3.dp)
            .height(18.dp)
            .background(
                SolidColor(Gold),
                RoundedCornerShape(2.dp)
            ))
        Spacer(modifier = Modifier.width(8.dp))
        Text(icon, fontSize = 16.sp, color = Gold)
        Spacer(modifier = Modifier.width(6.dp))
        Text(title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Gold,
            letterSpacing = 0.5.sp)
    }
}

@Composable
fun EmptySection(text: String) {
    Box(modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(12.dp))
        .background(NavyCard.copy(alpha = 0.6f))
        .padding(20.dp),
        contentAlignment = Alignment.Center) {
        Text(text, color = TextGray, fontSize = 13.sp, textAlign = TextAlign.Center)
    }
}

// ── Home Screen ───────────────────────────────────────────────

@Composable
fun CustomField(
    label: String, value: String, placeholder: String,
    isError: Boolean = false, onValueChange: (String) -> Unit
) {
    Text(label, fontSize = 12.sp, color = Gold)
    Spacer(modifier = Modifier.height(6.dp))
    OutlinedTextField(
        value = value, onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        placeholder = { Text(placeholder, color = TextGray, fontSize = 13.sp) },
        isError = isError,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Gold, unfocusedBorderColor = NavyBorder,
            focusedTextColor = TextWhite, unfocusedTextColor = TextWhite, cursorColor = Gold,
            focusedContainerColor = NavyDark, unfocusedContainerColor = NavyDark,
            errorBorderColor = Color.Red),
        shape = RoundedCornerShape(12.dp), singleLine = true)
}

// ── Settings Screen ───────────────────────────────────────────

@Composable
fun SettingRow(icon: String, title: String, subtitle: String,
               checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(modifier = Modifier
        .fillMaxWidth()
        .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Text(icon, fontSize = 20.sp)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 14.sp, color = TextWhite, fontWeight = FontWeight.Medium)
            Text(subtitle, fontSize = 11.sp, color = TextGray)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = NavyDark,
                checkedTrackColor = Gold, uncheckedThumbColor = TextGray,
                uncheckedTrackColor = NavyBorder))
    }
}

@Composable
fun SettingRowLocked(
    icon: String, title: String, subtitle: String,
    checked: Boolean, isPremium: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(modifier = Modifier
        .fillMaxWidth()
        .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Text(icon, fontSize = 20.sp, modifier = Modifier.alpha(if (isPremium) 1f else 0.5f))
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 14.sp,
                color = if (isPremium) TextWhite else TextGray,
                fontWeight = FontWeight.Medium)
            Text(subtitle, fontSize = 11.sp, color = TextGray)
        }
        Switch(
            checked = checked && isPremium,
            onCheckedChange = { if (isPremium) onCheckedChange(it) },
            enabled = isPremium,
            colors = SwitchDefaults.colors(
                checkedThumbColor = NavyDark,
                checkedTrackColor = Gold,
                uncheckedThumbColor = TextGray,
                uncheckedTrackColor = NavyBorder,
                disabledUncheckedTrackColor = NavyBorder.copy(alpha = 0.4f)
            )
        )
    }
}

// ── Pozostałe ekrany ──────────────────────────────────────────

@Composable
fun BannerAdView() {
    val context = LocalContext.current
    val isPremium = MatchPreferences.isPremium(context)
    if (isPremium) return // premium = brak reklam

    AndroidView(
        modifier = Modifier
            .fillMaxWidth()
            .wrapContentHeight(),
        factory = { ctx ->
            com.google.android.gms.ads.AdView(ctx).apply {
                setAdSize(com.google.android.gms.ads.AdSize.MEDIUM_RECTANGLE)
                // BuildConfig.ADMOB_BANNER_ID = test ID w debug, prawdziwe w release
                adUnitId = com.nextmatchwidget.app.BuildConfig.ADMOB_BANNER_ID
                loadAd(com.google.android.gms.ads.AdRequest.Builder().build())
            }
        }
    )
}
