package com.nextmatchwidget.app.ui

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
import com.nextmatchwidget.app.ui.screens.*
import com.nextmatchwidget.app.ui.theme.*
import com.nextmatchwidget.app.widget.MatchWidget
import com.nextmatchwidget.app.widget.MatchWidgetLarge
import com.nextmatchwidget.app.widget.MatchWidgetSmall

// Główny kontener aplikacji: nawigacja, menu, reklamy, billing.

@Composable
fun MatchlyApp() {
    val context = LocalContext.current
    var interstitialAd by remember {
        mutableStateOf<com.google.android.gms.ads.interstitial.InterstitialAd?>(null)
    }

    fun loadInterstitial() {
        if (MatchPreferences.isPremium(context)) return
        com.google.android.gms.ads.interstitial.InterstitialAd.load(
            context,
            BuildConfig.ADMOB_INTERSTITIAL_ID,
            com.google.android.gms.ads.AdRequest.Builder().build(),
            object : com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: com.google.android.gms.ads.interstitial.InterstitialAd) {
                    interstitialAd = ad
                }
                override fun onAdFailedToLoad(error: com.google.android.gms.ads.LoadAdError) {
                    interstitialAd = null
                }
            }
        )
    }

    LaunchedEffect(Unit) { loadInterstitial() }

    val showAd: () -> Unit = {
        val activity = context as? ComponentActivity
        if (activity != null && interstitialAd != null && !MatchPreferences.isPremium(context)) {
            interstitialAd!!.show(activity)
            interstitialAd = null
            loadInterstitial()
        }
    }

    var currentScreen by remember { mutableStateOf("home") }
    var favoriteTeam by remember {
        mutableStateOf(
            ALL_TEAMS.find { it.id == loadTeamId(context) }
                ?: loadCustomTeams(context).find { it.id == loadTeamId(context) }
        )
    }
    var customTeams by remember { mutableStateOf(loadCustomTeams(context)) }
    var showAddCustomFromHome by remember { mutableStateOf(false) }
    val billingManager = remember {
        BillingManager(context).also { it.init() }
    }

    DisposableEffect(Unit) {
        billingManager.onPremiumStateChanged = { isPremium ->
            // Po zakupie — wymus rekomposycję
            // (recomposition nastąpi automatycznie bo isPremium czyta z prefs)
        }
        onDispose { billingManager.destroy() }
    }

    val moreScreens = setOf("settings", "premium", "about", "privacy", "support")
    val selectedTab = when (currentScreen) {
        "teams" -> MatchlyTab.TEAMS
        "matches" -> MatchlyTab.MATCHES
        "home" -> MatchlyTab.START
        else -> MatchlyTab.MORE
    }

    // Wstecz: podstrona „Więcej” → lista „Więcej”, pozostałe zakładki → Start
    BackHandler(enabled = currentScreen != "home") {
        currentScreen = if (currentScreen in moreScreens) "more" else "home"
    }

    Scaffold(
        containerColor = MatchlyColors.Background,
        contentWindowInsets = WindowInsets.statusBars,
        bottomBar = {
            MatchlyBottomBar(selected = selectedTab) { tab ->
                currentScreen = when (tab) {
                    MatchlyTab.START -> "home"
                    MatchlyTab.TEAMS -> "teams"
                    MatchlyTab.MATCHES -> "matches"
                    MatchlyTab.MORE -> "more"
                }
            }
        }
    ) { innerPadding ->
    Box(modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)) {
        when (currentScreen) {
            "home" -> HomeScreen(
                favoriteTeam = favoriteTeam,
                customTeams = customTeams,
                onNavigateToTeams = { currentScreen = "teams" },
                onAddCustomTeam = {
                    if (customTeams.size < com.nextmatchwidget.app.data.MatchPreferences.maxCustomTeams(context)) {
                        showAddCustomFromHome = true
                    } else currentScreen = "teams"
                },
                onNavigateToMatches = { currentScreen = "matches" },
                onNavigateToSettings = { currentScreen = "settings" },
                onShowAd = showAd
            )
            "teams" -> TeamsScreen(
                favoriteTeam = favoriteTeam,
                customTeams = customTeams,
                onMenuToggle = {},
                onNavigateToPremium = { currentScreen = "premium" },
                onTeamSelected = { team ->
                    showAd()
                    favoriteTeam = team
                    saveTeamId(context, team.id)
                    saveTeamType(context, team.type)
                    // czyść cache
                    context.getSharedPreferences("match_cache_${team.id}", Context.MODE_PRIVATE)
                        .edit().clear().apply()
                    context.getSharedPreferences("match_cache",
                        Context.MODE_PRIVATE).edit().clear().apply()
                    val scope = (context as? ComponentActivity)?.lifecycleScope
                    scope?.launch {
                        try {
                            val manager = GlanceAppWidgetManager(context)
                            manager.getGlanceIds(MatchWidget::class.java)
                                .forEach { MatchWidget().update(context, it) }
                            manager.getGlanceIds(MatchWidgetSmall::class.java)
                                .forEach { MatchWidgetSmall().update(context, it) }
                            manager.getGlanceIds(MatchWidgetLarge::class.java)
                                .forEach { MatchWidgetLarge().update(context, it) }
                        } catch (e: Exception) { }
                    }
                    currentScreen = "home"
                },
                onTeamRemoved = { favoriteTeam = null; clearTeamId(context) },
                onCustomTeamAdded = { team ->
                    showAd()
                    val updated = customTeams + team
                    customTeams = updated
                    saveCustomTeams(context, updated)
                    // Automatycznie ustaw jako ulubioną jeśli pierwsza custom
                    if (favoriteTeam == null) {
                        favoriteTeam = team
                        saveTeamId(context, team.id)
                        saveTeamType(context, TeamType.CUSTOM)
                    }
                },
                onCustomTeamEdited = { updatedTeams ->
                    customTeams = updatedTeams
                    saveCustomTeams(context, updatedTeams)
                    val updatedFav = updatedTeams.find { it.id == favoriteTeam?.id }
                    if (updatedFav != null) favoriteTeam = updatedFav
                },
            )
            // Terminarz: obserwowany klub (ręczne mecze spoza API, np. Puchar Króla) + własne drużyny
            "matches" -> {
                val scheduleTeams = listOfNotNull(favoriteTeam?.takeIf { it.type != com.nextmatchwidget.app.data.TeamType.CUSTOM }) + customTeams
                if (scheduleTeams.isEmpty()) {
                    MatchesEmptyScreen(onAddCustomTeam = { showAddCustomFromHome = true })
                } else {
                    MatchesScreen(
                        customTeams = scheduleTeams,
                        onShowAd = showAd,
                        onNavigateToPremium = { currentScreen = "premium" }
                    )
                }
            }
            "more" -> MoreScreen(
                onOpenSettings = { currentScreen = "settings" },
                onOpenPremium = { currentScreen = "premium" },
                onOpenAbout = { currentScreen = "about" },
                onOpenPrivacy = { currentScreen = "privacy" },
                onOpenSupport = { currentScreen = "support" },
            )
            "settings" -> SettingsScreen(onBack = { currentScreen = "more" })
            "premium" -> PremiumScreen(
               onBack = { currentScreen = "more" },
               //onPurchase = {
                   //val activity = context as? Activity
                   //activity?.let { billingManager.purchasePremium(it) }
               //}
           )
            "about" -> AboutScreen(onBack = { currentScreen = "more" })
            "privacy" -> PrivacyScreen(onBack = { currentScreen = "more" })
            "support" -> SupportScreen(onBack = { currentScreen = "more" })
        }

        // Dialog dodawania własnej drużyny z HomeScreen
        if (showAddCustomFromHome) {
            AddCustomTeamDialog(
                hasExistingFavorite = favoriteTeam != null,
                onDismiss = { showAddCustomFromHome = false },
                onTeamAdded = { team ->
                    showAd()
                    showAddCustomFromHome = false
                    val updated = customTeams + team
                    customTeams = updated
                    saveCustomTeams(context, updated)
                    if (favoriteTeam == null) {
                        favoriteTeam = team
                        saveTeamId(context, team.id)
                        saveTeamType(context, team.type)
                    }
                }
            )
        }
    }
    }
}

// ── Komponenty wspólne ────────────────────────────────────────
