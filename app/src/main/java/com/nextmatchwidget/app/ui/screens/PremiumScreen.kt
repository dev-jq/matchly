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
import com.nextmatchwidget.app.ui.components.*
import com.nextmatchwidget.app.ui.theme.*
import com.nextmatchwidget.app.widget.MatchWidget
import com.nextmatchwidget.app.widget.MatchWidgetLarge
import com.nextmatchwidget.app.widget.MatchWidgetSmall

// Ekran Premium.

@Composable
fun PremiumScreen(onMenuToggle: () -> Unit, onPurchase: () -> Unit = {}) {
    Column(modifier = Modifier
        .fillMaxSize()
        .padding(20.dp)) {
        Spacer(modifier = Modifier.height(20.dp))
        AppHeader(onMenuToggle = onMenuToggle)
        Spacer(modifier = Modifier.height(40.dp))
        PremiumFeatureCard()
    }
}

@Composable
fun PremiumFeatureCard() {
    Box(modifier = Modifier
        .fillMaxWidth()
        .shadow(16.dp, RoundedCornerShape(24.dp))
        .clip(RoundedCornerShape(24.dp))
        .background(CardGradient)) {
        Box(modifier = Modifier
            .fillMaxWidth()
            .height(2.dp)
            .background(GoldGradient))
        Column(modifier = Modifier.padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            Text("👑", fontSize = 56.sp)
            Spacer(modifier = Modifier.height(16.dp))
            Text("Matchly Premium", fontSize = 24.sp,
                fontWeight = FontWeight.Bold, color = Gold)
            Spacer(modifier = Modifier.height(24.dp))
            listOf(
                "Własna drużyna z dowolnej dyscypliny (rozgrywek) oraz możliwość dodania 50 meczów w terminarzu",
                "Dowolna własna grafika w widgecie (widget 4x2)",
                "Przypisanie nazwy kanału TV transmitującego mecz",
                "Brak reklam"
            ).forEach { feature ->
                Row(modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Text("✦", fontSize = 12.sp, color = Gold)
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(feature, fontSize = 14.sp, color = TextLight)
                }
            }
            Spacer(modifier = Modifier.height(28.dp))
            Box(modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(SolidColor(Gold))
                //.clickable { onPurchase() }
                .padding(vertical = 16.dp),
                contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("👑 KUP PREMIUM", fontSize = 16.sp,
                        fontWeight = FontWeight.Bold, color = NavyDark, letterSpacing = 2.sp)
                    Text("4,99 € — płatność jednorazowa", fontSize = 12.sp,
                        color = NavyDark.copy(alpha = 0.8f))
                }
            }
        }
    }
}
