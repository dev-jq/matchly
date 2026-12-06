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

// Polityka prywatności.

@Composable
fun PrivacyScreen(onMenuToggle: () -> Unit) {
    LazyColumn(modifier = Modifier
        .fillMaxSize()
        .padding(horizontal = 20.dp)) {
        item {
            Spacer(modifier = Modifier.height(20.dp))
            AppHeader(onMenuToggle = onMenuToggle)
            Spacer(modifier = Modifier.height(24.dp))
        }
        item {
            Box(modifier = Modifier
                .fillMaxWidth()
                .shadow(8.dp, RoundedCornerShape(20.dp))
                .clip(RoundedCornerShape(20.dp))
                .background(CardGradient)) {
                Box(modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(GoldGradient))
                Column(modifier = Modifier.padding(24.dp)) {
                    Text("Polityka prywatności", fontSize = 20.sp,
                        fontWeight = FontWeight.Bold, color = Gold)
                    Text("Matchly — ostatnia aktualizacja: maj 2026",
                        fontSize = 11.sp, color = TextGray)
                    Spacer(modifier = Modifier.height(20.dp))

                    PrivacySection("1. Jakie dane zbieramy",
                        "Matchly nie zbiera ani nie przechowuje danych osobowych uzytkownikow na zewnetrznych serwerach.\n\nWszystkie dane (wybrana drużyna, ustawienia, terminarz) sa przechowywane wylacznie lokalnie na Twoim urzadzeniu.")
                    PrivacySection("2. Dane zewnetrzne",
                        "Aplikacja korzysta z API football-data.org wylacznie w celu pobierania danych o meczach i druzanach. Twoje dane osobowe nie sa przesylane do tego serwisu.")
                    PrivacySection("3. Reklamy",
                        "Wersja darmowa moze wyswietlac reklamy za posrednictwem Google AdMob. Google moze uzywac identyfikatora reklamowego Twojego urzadzenia zgodnie ze swoja Polityka prywatności.")
                    PrivacySection("4. Uprawnienia aplikacji",
                        "Matchly wymaga dostepu do internetu (pobieranie danych o meczach) oraz do pamieci (wgrywanie wlasnej grafiki widgetu). Nie zadamy dostepu do kontaktow, lokalizacji ani innych danych.")
                    PrivacySection("5. Grafika uzytkownika",
                        "Jezeli wgrasz Własna grafike do widgetu, jest ona przechowywana wylacznie lokalnie. Oswiadczasz, ze posiadasz prawa do tej grafiki.")
                    PrivacySection("6. Kontakt",
                        "W sprawach prywatnosci skontaktuj sie: matchly.app@gmail.com")
                }
            }
            Spacer(modifier = Modifier.height(30.dp))
        }
    }
}

@Composable
private fun PrivacySection(title: String, content: String) {
    Text(title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextWhite)
    Spacer(modifier = Modifier.height(6.dp))
    Text(content, fontSize = 13.sp, color = TextGray, lineHeight = 20.sp)
    Spacer(modifier = Modifier.height(16.dp))
    Box(modifier = Modifier
        .fillMaxWidth()
        .height(1.dp)
        .background(NavyBorder.copy(alpha = 0.5f)))
    Spacer(modifier = Modifier.height(16.dp))
}
