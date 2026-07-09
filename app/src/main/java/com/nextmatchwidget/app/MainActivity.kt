package com.nextmatchwidget.app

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
import com.nextmatchwidget.app.repository.MatchRepository
import com.nextmatchwidget.app.widget.MatchWidget
import com.nextmatchwidget.app.widget.MatchWidgetLarge
import com.nextmatchwidget.app.widget.MatchWidgetSmall
import com.nextmatchwidget.app.MatchPreferences.AwayIcon
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.google.android.gms.ads.MobileAds

// ── Paleta kolorów ────────────────────────────────────────────
val NavyDark = Color(0xFF060618)
val NavyMid = Color(0xFF0D0D2B)
val NavyLight = Color(0xFF141435)
val NavyCard = Color(0xFF1A1A45)
val NavyBorder = Color(0xFF252558)
val Gold = Color(0xFFD4AF37)
val GoldLight = Color(0xFFFFD700)
val GoldDark = Color(0xFFA0822A)
val GoldMuted = Color(0xFF8B6914)
val TextWhite = Color(0xFFFFFFFF)
val TextGray = Color(0xFF8888AA)
val TextLight = Color(0xFFCCCCDD)

val GoldGradient = Brush.horizontalGradient(listOf(
    Color.Transparent, Gold.copy(alpha = 0.8f), Gold, Gold.copy(alpha = 0.8f), Color.Transparent
))
val GoldGradientLeft = Brush.horizontalGradient(listOf(
    Gold, Gold.copy(alpha = 0.5f), Color.Transparent
))
val CardGradient = Brush.verticalGradient(listOf(NavyCard, NavyLight))
val BgGradient = Brush.verticalGradient(listOf(NavyDark, NavyMid, NavyLight))

// ── Modele danych ─────────────────────────────────────────────
enum class TeamType { CLUB, NATIONAL, CUSTOM }

data class CustomMatch(
    val id: Long = System.currentTimeMillis(),
    val homeTeam: String,
    val awayTeam: String,
    val date: String,      // format: "2026-06-15"
    val time: String,      // format: "21:00"
    val competition: String,
    val tvChannel: String,
    val teamId: Int        // do której drużyny należy
)

data class Team(
    val id: Int,
    val name: String,
    val shortName: String,
    val league: String,
    val country: String,
    val type: TeamType = TeamType.CLUB,
    val csvUri: String? = null
)

val ALL_TEAMS = listOf(
    // --- KLUBY ---
    Team(100, "AC Milan", "MIL", "Serie A", "🇮🇹"),
    Team(113, "AC Fiorentina", "FIO", "Serie A", "🇮🇹"),
    Team(117, "AS Monaco", "ASM", "Ligue 1", "🇫🇷"),
    Team(97, "AS Roma", "ROM", "Serie A", "🇮🇹"),
    Team(57, "Arsenal", "ARS", "Premier League", "🏴󠁧󠁢󠁥󠁮󠁧󠁿"),
    Team(58, "Aston Villa", "AVL", "Premier League", "🏴󠁧󠁢󠁥󠁮󠁧󠁿"),
    Team(109, "Atalanta BC", "ATA", "Serie A", "🇮🇹"),
    Team(77, "Athletic Club", "ATH", "La Liga", "🇪🇸"),
    Team(78, "Atlético Madryt", "ATM", "La Liga", "🇪🇸"),
    Team(4, "Bayer Leverkusen", "LEV", "Bundesliga", "🇩🇪"),
    Team(5, "Bayern Monachium", "BAY", "Bundesliga", "🇩🇪"),
    Team(263, "Borussia Dortmund", "BVB", "Bundesliga", "🇩🇪"),
    Team(61, "Chelsea", "CHE", "Premier League", "🏴󠁧󠁢󠁥󠁮󠁧󠁿"),
    Team(62, "Everton", "EVE", "Premier League", "🏴󠁧󠁢󠁥󠁮󠁧󠁿"),
    Team(81, "FC Barcelona", "FCB", "La Liga", "🇪🇸"),
    Team(108, "FC Lazio", "LAZ", "Serie A", "🇮🇹"),
    Team(102, "Inter Mediolan", "INT", "Serie A", "🇮🇹"),
    Team(99, "Juventus FC", "JUV", "Serie A", "🇮🇹"),
    Team(64, "Liverpool", "LIV", "Premier League", "🏴󠁧󠁢󠁥󠁮󠁧󠁿"),
    Team(65, "Manchester City", "MCI", "Premier League", "🏴󠁧󠁢󠁥󠁮󠁧󠁿"),
    Team(66, "Manchester United", "MUN", "Premier League", "🏴󠁧󠁢󠁥󠁮󠁧󠁿"),
    Team(67, "Newcastle United", "NEW", "Premier League", "🏴󠁧󠁢󠁥󠁮󠁧󠁿"),
    Team(120, "Olympique Lyonnais", "OL", "Ligue 1", "🇫🇷"),
    Team(119, "Olympique Marseille", "OM", "Ligue 1", "🇫🇷"),
    Team(116, "Paris Saint-Germain", "PSG", "Ligue 1", "🇫🇷"),
    Team(98, "RC Celta de Vigo", "CEL", "La Liga", "🇪🇸"),
    Team(89, "RCD Espanyol", "ESP", "La Liga", "🇪🇸"),
    Team(721, "RB Leipzig", "RBL", "Bundesliga", "🇩🇪"),
    Team(90, "Real Betis", "BET", "La Liga", "🇪🇸"),
    Team(86, "Real Madrid", "RMA", "La Liga", "🇪🇸"),
    Team(92, "Real Sociedad", "RSO", "La Liga", "🇪🇸"),
    Team(103, "SSC Napoli", "NAP", "Serie A", "🇮🇹"),
    Team(107, "Sevilla FC", "SEV", "La Liga", "🇪🇸"),
    Team(73, "Tottenham Hotspur", "TOT", "Premier League", "🏴󠁧󠁢󠁥󠁮󠁧󠁿"),
    Team(95, "Valencia CF", "VAL", "La Liga", "🇪🇸"),
    Team(12, "VfB Stuttgart", "VFB", "Bundesliga", "🇩🇪"),
    Team(94, "Villarreal CF", "VIL", "La Liga", "🇪🇸"),

    // --- REPREZENTACJE: MŚ 2026 ---
    Team(770, "Anglia", "ENG", "MS 2026", "🏴󠁧󠁢󠁥󠁮󠁧󠁿", TeamType.NATIONAL),
    Team(830, "Arabia Saudyjska", "KSA", "MS 2026", "🇸🇦", TeamType.NATIONAL),
    Team(762, "Argentyna", "ARG", "MS 2026", "🇦🇷", TeamType.NATIONAL),
    Team(815, "Austria", "AUT", "MS 2026", "🇦🇹", TeamType.NATIONAL),
    Team(805, "Belgia", "BEL", "MS 2026", "🇧🇪", TeamType.NATIONAL),
    Team(1831, "Bośnia i Hercegowina", "BIH", "MS 2026", "🇧🇦", TeamType.NATIONAL),
    Team(769, "Brazylia", "BRA", "MS 2026", "🇧🇷", TeamType.NATIONAL),
    Team(780, "Chorwacja", "CRO", "MS 2026", "🇭🇷", TeamType.NATIONAL),
    Team(1837, "Curaçao", "CUW", "MS 2026", "🇨🇼", TeamType.NATIONAL),
    Team(818, "Czechy", "CZE", "MS 2026", "🇨🇿", TeamType.NATIONAL),
    Team(782, "Dania", "DEN", "MS 2026", "🇩🇰", TeamType.NATIONAL),
    Team(1835, "Demokratyczna Republika Konga", "COD", "MS 2026", "🇨🇩", TeamType.NATIONAL),
    Team(825, "Ekwador", "ECU", "MS 2026", "🇪🇨", TeamType.NATIONAL),
    Team(774, "Egipt", "EGY", "MS 2026", "🇪🇬", TeamType.NATIONAL),
    Team(773, "Francja", "FRA", "MS 2026", "🇫🇷", TeamType.NATIONAL),
    Team(813, "Ghana", "GHA", "MS 2026", "🇬🇭", TeamType.NATIONAL),
    Team(5522, "Haiti", "HAI", "MS 2026", "🇭🇹", TeamType.NATIONAL),
    Team(764, "Holandia", "NED", "MS 2026", "🇳🇱", TeamType.NATIONAL),
    Team(760, "Hiszpania", "ESP", "MS 2026", "🇪🇸", TeamType.NATIONAL),
    Team(1839, "Irak", "IRQ", "MS 2026", "🇮🇶", TeamType.NATIONAL),
    Team(822, "Iran", "IRN", "MS 2026", "🇮🇷", TeamType.NATIONAL),
    Team(827, "Japonia", "JPN", "MS 2026", "🇯🇵", TeamType.NATIONAL),
    Team(1841, "Jordania", "JOR", "MS 2026", "🇯🇴", TeamType.NATIONAL),
    Team(808, "Kamerun", "CMR", "MS 2026", "🇨🇲", TeamType.NATIONAL),
    Team(795, "Kanada", "CAN", "MS 2026", "🇨🇦", TeamType.NATIONAL),
    Team(1840, "Katar", "QAT", "MS 2026", "🇶🇦", TeamType.NATIONAL),
    Team(816, "Kolumbia", "COL", "MS 2026", "🇨🇴", TeamType.NATIONAL),
    Team(828, "Korea Pd.", "KOR", "MS 2026", "🇰🇷", TeamType.NATIONAL),
    Team(801, "Maroko", "MAR", "MS 2026", "🇲🇦", TeamType.NATIONAL),
    Team(772, "Meksyk", "MEX", "MS 2026", "🇲🇽", TeamType.NATIONAL),
    Team(759, "Niemcy", "GER", "MS 2026", "🇩🇪", TeamType.NATIONAL),
    Team(784, "Norwegia", "NOR", "MS 2026", "🇳🇴", TeamType.NATIONAL),
    Team(11634, "Nowa Zelandia", "NZL", "MS 2026", "🇳🇿", TeamType.NATIONAL),
    Team(11641, "Panama", "PAN", "MS 2026", "🇵🇦", TeamType.NATIONAL),
    Team(832, "Paragwaj", "PAR", "MS 2026", "🇵🇾", TeamType.NATIONAL),
    Team(765, "Portugalia", "POR", "MS 2026", "🇵🇹", TeamType.NATIONAL),
    Team(809, "RPA", "RSA", "MS 2026", "🇿🇦", TeamType.NATIONAL),
    Team(5524, "Republika Zielonego Przylądka", "CPV", "MS 2026", "🇨🇻", TeamType.NATIONAL),
    Team(807, "Senegal", "SEN", "MS 2026", "🇸🇳", TeamType.NATIONAL),
    Team(804, "Szkocja", "SCO", "MS 2026", "🏴󠁧󠁢󠁳󠁣󠁴󠁿", TeamType.NATIONAL),
    Team(785, "Szwecja", "SWE", "MS 2026", "🇸🇪", TeamType.NATIONAL),
    Team(798, "Szwajcaria", "SUI", "MS 2026", "🇨🇭", TeamType.NATIONAL),
    Team(802, "Turcja", "TUR", "MS 2026", "🇹🇷", TeamType.NATIONAL),
    Team(790, "Ukraina", "UKR", "MS 2026", "🇺🇦", TeamType.NATIONAL),
    Team(768, "USA", "USA", "MS 2026", "🇺🇸", TeamType.NATIONAL),
    Team(799, "Urugwaj", "URU", "MS 2026", "🇺🇾", TeamType.NATIONAL),
    Team(1838, "Uzbekistan", "UZB", "MS 2026", "🇺🇿", TeamType.NATIONAL),
    Team(1834, "Wybrzeże Kości Słoniowej", "CIV", "MS 2026", "🇨🇮", TeamType.NATIONAL),

    // --- REPREZENTACJE: pozostałe ---
    Team(810, "Algieria", "ALG", "", "🇩🇿", TeamType.NATIONAL),
    Team(763, "Chile", "CHI", "", "🇨🇱", TeamType.NATIONAL),
    Team(775, "Nigeria", "NGA", "", "🇳🇬", TeamType.NATIONAL),
    Team(794, "Polska", "POL", "", "🇵🇱", TeamType.NATIONAL),
    Team(800, "Rumunia", "ROU", "", "🇷🇴", TeamType.NATIONAL),
    Team(777, "Serbia", "SRB", "", "🇷🇸", TeamType.NATIONAL),
    Team(803, "Tunezja", "TUN", "", "🇹🇳", TeamType.NATIONAL),
    Team(767, "Walia", "WAL", "", "🏴󠁧󠁢󠁷󠁬󠁳󠁿", TeamType.NATIONAL),
    Team(781, "Węgry", "HUN", "", "🇭🇺", TeamType.NATIONAL),
    Team(771, "Włochy", "ITA", "", "🇮🇹", TeamType.NATIONAL)
).sortedBy { it.name }


// ── SharedPreferences ─────────────────────────────────────────
fun saveTeamId(context: Context, teamId: Int) =
    context.getSharedPreferences("matchly_prefs", Context.MODE_PRIVATE)
        .edit().putInt("favorite_team_id", teamId).apply()

fun saveTeamType(context: Context, type: TeamType) {
    context.getSharedPreferences("matchly_settings", Context.MODE_PRIVATE)
        .edit().putString("team_type", type.name).apply()
}

fun loadTeamId(context: Context): Int =
    context.getSharedPreferences("matchly_prefs", Context.MODE_PRIVATE)
        .getInt("favorite_team_id", -1)

fun loadTeamType(context: Context): TeamType {
    val name = context.getSharedPreferences("matchly_settings", Context.MODE_PRIVATE)
        .getString("team_type", TeamType.CLUB.name)
    return try { TeamType.valueOf(name ?: TeamType.CLUB.name) }
    catch (e: Exception) { TeamType.CLUB }
}

fun clearTeamId(context: Context) =
    context.getSharedPreferences("matchly_prefs", Context.MODE_PRIVATE)
        .edit().remove("favorite_team_id").remove("favorite_team_type").apply()

fun saveCustomTeams(context: Context, teams: List<Team>) {
    val sb = StringBuilder("[")
    teams.forEachIndexed { i, t ->
        if (i > 0) sb.append(",")
        sb.append("""{"id":${t.id},"name":"${t.name}","shortName":"${t.shortName}","league":"${t.league}","country":"${t.country}","csvUri":"${t.csvUri ?: ""}"}""")
    }
    sb.append("]")
    context.getSharedPreferences("matchly_prefs", Context.MODE_PRIVATE)
        .edit().putString("custom_teams", sb.toString()).apply()
}

fun loadCustomTeams(context: Context): List<Team> {
    return try {
        val json = context.getSharedPreferences("matchly_prefs", Context.MODE_PRIVATE)
            .getString("custom_teams", "") ?: ""
        if (json.isEmpty()) return emptyList()
        val result = mutableListOf<Team>()
        val pattern = Regex(""""id":(\d+).*?"name":"([^"]+)".*?"shortName":"([^"]+)".*?"league":"([^"]+)".*?"country":"([^"]*)".*?"csvUri":"([^"]*)"""")
        pattern.findAll(json).forEach { m ->
            result.add(Team(
                id = m.groupValues[1].toIntOrNull() ?: 0,
                name = m.groupValues[2], shortName = m.groupValues[3],
                league = m.groupValues[4], country = m.groupValues[5],
                type = TeamType.CUSTOM,
                csvUri = m.groupValues[6].ifEmpty { null }
            ))
        }
        result
    } catch (e: Exception) { emptyList() }
}

fun saveCustomMatches(context: Context, teamId: Int, matches: List<CustomMatch>) {
    val sb = StringBuilder("[")
    matches.forEachIndexed { i, m ->
        if (i > 0) sb.append(",")
        sb.append("""{"id":${m.id},"homeTeam":"${m.homeTeam}","awayTeam":"${m.awayTeam}","date":"${m.date}","time":"${m.time}","competition":"${m.competition}","tvChannel":"${m.tvChannel}","teamId":${m.teamId}}""")
    }
    sb.append("]")
    context.getSharedPreferences("matchly_prefs", Context.MODE_PRIVATE)
        .edit().putString("custom_matches_$teamId", sb.toString()).apply()
}

fun loadCustomMatches(context: Context, teamId: Int): List<CustomMatch> {
    return try {
        val json = context.getSharedPreferences("matchly_prefs", Context.MODE_PRIVATE)
            .getString("custom_matches_$teamId", "") ?: ""
        if (json.isEmpty()) return emptyList()
        val result = mutableListOf<CustomMatch>()
        val pattern = Regex(""""id":(\d+).*?"homeTeam":"([^"]+)".*?"awayTeam":"([^"]+)".*?"date":"([^"]+)".*?"time":"([^"]+)".*?"competition":"([^"]+)".*?"tvChannel":"([^"]+)".*?"teamId":(\d+)""")
        pattern.findAll(json).forEach { m ->
            result.add(CustomMatch(
                id = m.groupValues[1].toLongOrNull() ?: 0,
                homeTeam = m.groupValues[2],
                awayTeam = m.groupValues[3],
                date = m.groupValues[4],
                time = m.groupValues[5],
                competition = m.groupValues[6],
                tvChannel = m.groupValues[7],
                teamId = m.groupValues[8].toIntOrNull() ?: 0
            ))
        }
        result
    } catch (e: Exception) { emptyList() }
}

// ── Activity ──────────────────────────────────────────────────
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        com.google.android.gms.ads.MobileAds.initialize(this) {}

        // Wyłącz edge-to-edge — content nie wchodzi pod status bar
        androidx.core.view.WindowCompat.setDecorFitsSystemWindows(window, true)

        lifecycleScope.launch {
            try {
                com.nextmatchwidget.app.repository.MatchRepository.fetchAndCacheWCTeams(this@MainActivity)
            } catch (e: Exception) { }
        }
        setContent { MatchlyApp() }
    }

    override fun attachBaseContext(newBase: Context) {
        val lang = newBase.getSharedPreferences("matchly_settings", Context.MODE_PRIVATE)
            .getString("language", "pl") ?: "pl"
        val locale = java.util.Locale(lang)
        java.util.Locale.setDefault(locale)
        val config = newBase.resources.configuration
        config.setLocale(locale)
        val context = newBase.createConfigurationContext(config)
        super.attachBaseContext(context)
    }
}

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
    var showMenu by remember { mutableStateOf(false) }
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

    BackHandler(enabled = currentScreen != "home") {
        currentScreen = "home"
    }

    Box(modifier = Modifier
        .fillMaxSize()
        .background(BgGradient)
        .windowInsetsPadding(WindowInsets.statusBars)) {
        when (currentScreen) {
            "home" -> HomeScreen(
                favoriteTeam = favoriteTeam,
                customTeams = customTeams,
                onMenuToggle = { showMenu = !showMenu },
                onNavigateToTeams = { currentScreen = "teams" },
                onAddCustomTeam = {
                    if (customTeams.size < 1) {
                        showAddCustomFromHome = true
                    }
                },
                onNavigateToMatches = { currentScreen = "matches" },
                onShowAd = showAd

            )
            "teams" -> TeamsScreen(
                favoriteTeam = favoriteTeam,
                customTeams = customTeams,
                onMenuToggle = { showMenu = !showMenu },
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
            "matches" -> MatchesScreen(
                customTeams = customTeams,
                onMenuToggle = { showMenu = !showMenu },
                onShowAd = showAd
            )
            "settings" -> SettingsScreen(onMenuToggle = { showMenu = !showMenu })
            "premium" -> PremiumScreen(
               onMenuToggle = { showMenu = !showMenu },
               //onPurchase = {
                   //val activity = context as? Activity
                   //activity?.let { billingManager.purchasePremium(it) }
               //}
           )
            "about" -> AboutScreen(onMenuToggle = { showMenu = !showMenu })
            "privacy" -> PrivacyScreen(onMenuToggle = { showMenu = !showMenu })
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

        // Menu
        if (showMenu) {
            Box(modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.6f))
                .clickable { showMenu = false })
            Column(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 70.dp, end = 16.dp)
                    .width(230.dp)
                    .shadow(16.dp, RoundedCornerShape(16.dp))
                    .clip(RoundedCornerShape(16.dp))
                    .background(NavyCard)
                    .padding(8.dp)
            ) {
                Box(modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(GoldGradient))
                Spacer(modifier = Modifier.height(8.dp))
                MenuItemRow("🏠", "Strona główna") { showMenu = false; currentScreen = "home" }
                GoldDivider()
                MenuItemRow("⚙️", "Ustawienia") { showMenu = false; currentScreen = "settings" }
                GoldDivider()
                MenuItemRow(
                    icon = "🤍",
                    title = buildString {
                        append("Wybór drużyny")
                        favoriteTeam?.let { append("  ") }
                    },
                    badge = favoriteTeam?.shortName
                ) { showMenu = false; currentScreen = "teams" }

                // Terminarz tylko gdy są własne drużyny
                if (customTeams.isNotEmpty()) {
                    GoldDivider()
                    MenuItemRow(
                        icon = "📅",
                        title = "Terminarz drużyny",
                        badge = customTeams.firstOrNull()?.shortName
                    ) { showMenu = false; currentScreen = "matches" }
                }

                if (!MatchPreferences.isPremium(context)) {
                    GoldDivider()
                    MenuItemRow("👑", "Premium") { showMenu = false; currentScreen = "premium" }
                }
                GoldDivider()
                MenuItemRow("ℹ️", "O aplikacji") { showMenu = false; currentScreen = "about" }
                GoldDivider()
                MenuItemRow("🔒", "Polityka prywatności") { showMenu = false; currentScreen = "privacy" }
                Spacer(modifier = Modifier.height(8.dp))
                Box(modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(GoldGradient))
            }
        }
    }
}

// ── Komponenty wspólne ────────────────────────────────────────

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
                Image(
                    painter = painterResource(id = R.drawable.matchly_logo),
                    contentDescription = "Matchly logo",
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text("Matchly", fontSize = 28.sp, fontWeight = FontWeight.Bold,
                        color = Gold)
                    Row(verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(subtitle, fontSize = 11.sp, color = TextGray, letterSpacing = 0.5.sp)
                        val isPremium = MatchPreferences.isPremium(LocalContext.current)
                        Box(modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (isPremium) GoldDark else NavyBorder)
                            .padding(horizontal = 6.dp, vertical = 2.dp)) {
                            Text(if (isPremium) "👑 Premium" else "Free",
                                fontSize = 9.sp,
                                color = if (isPremium) NavyDark else TextGray,
                                fontWeight = FontWeight.Bold)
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
                Brush.verticalGradient(listOf(Gold, GoldDark)),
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
                .background(Brush.horizontalGradient(listOf(GoldDark, Gold, GoldLight)))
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