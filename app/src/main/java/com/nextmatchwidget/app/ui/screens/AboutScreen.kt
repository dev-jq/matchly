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

// Informacje o aplikacji.

@Composable
fun AboutScreen(onMenuToggle: () -> Unit) {
    Column(modifier = Modifier
        .fillMaxSize()
        .padding(20.dp)) {
        Spacer(modifier = Modifier.height(20.dp))
        AppHeader(onMenuToggle = onMenuToggle)
        Spacer(modifier = Modifier.height(40.dp))
        Box(modifier = Modifier
            .fillMaxWidth()
            .shadow(8.dp, RoundedCornerShape(20.dp))
            .clip(RoundedCornerShape(20.dp))
            .background(CardGradient)) {
            Box(modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(GoldGradient))
            Column(modifier = Modifier.padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Matchly", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Gold)
                Text("v${BuildConfig.VERSION_NAME}", fontSize = 13.sp, color = TextGray)
                Spacer(modifier = Modifier.height(16.dp))
                GoldLineDivider()
                Spacer(modifier = Modifier.height(16.dp))
                Text("Następny mecz w zasięgu wzroku", fontSize = 14.sp,
                    color = TextLight, textAlign = TextAlign.Center)
                Spacer(modifier = Modifier.height(8.dp))
                Text("2026 Matchly. Wszelkie prawa zastrzeżone.",
                    fontSize = 11.sp, color = TextGray, textAlign = TextAlign.Center)
            }
        }
    }
}
