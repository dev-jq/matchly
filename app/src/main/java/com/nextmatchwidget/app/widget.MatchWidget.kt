package com.nextmatchwidget.app.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.ActionParameters
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.*
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.nextmatchwidget.app.ALL_TEAMS
import com.nextmatchwidget.app.MatchPreferences
import com.nextmatchwidget.app.R
import com.nextmatchwidget.app.api.translateStage
import com.nextmatchwidget.app.loadTeamId
import com.nextmatchwidget.app.model.MatchStatus
import com.nextmatchwidget.app.model.getPolishTvChannel
import com.nextmatchwidget.app.repository.MatchRepository
import com.nextmatchwidget.app.repository.MatchResult
import java.text.SimpleDateFormat
import java.util.*

// ── Kolory ────────────────────────────────────────────────────
private val GoldGlance = ColorProvider(Color(0xFFD4AF37))
private val WhiteGlance = ColorProvider(Color.White)
private val GrayGlance = ColorProvider(Color(0xFF8888AA))
private val GreenGlance = ColorProvider(Color(0xFF4CAF50))
private val FinishedGray = ColorProvider(Color(0xFF666688))
private val OrangeGlance = ColorProvider(Color(0xFFFFAA00))
private val OrangeRefresh = ColorProvider(Color(0xFFFF6B35))
private val GoldBorder = ColorProvider(Color(0xAAD4AF37))
private val SeparatorColor = ColorProvider(Color(0xFF444466))

// ── Model danych meczu ────────────────────────────────────────
private data class MatchTeamInfo(
    val myName: String,
    val rivalName: String,
    val isHome: Boolean
)

// ── Dopasowanie drużyny po ID i nazwie ────────────────────────
private fun getMatchTeamInfo(context: Context, homeTeam: String, awayTeam: String): MatchTeamInfo {
    val teamId = loadTeamId(context)
    if (teamId == -1) return MatchTeamInfo(homeTeam, awayTeam, true)

    val myTeam = ALL_TEAMS.find { it.id == teamId }
        ?: return MatchTeamInfo(homeTeam, awayTeam, true)

    // Edycja nazwy zakomentowana — wrócimy w Premium
    // val myDisplayName = MatchPreferences.getCustomDisplayName(context, myTeam.id) ?: myTeam.name
    val myDisplayName = myTeam.name

    // Normalizacja — usuwa znaki diakrytyczne przed porównaniem
    // Rozwiązuje "Barça" != "Barca" itp.
    fun normalize(s: String): String = s.lowercase()
        .replace("ç", "c").replace("ã", "a").replace("á", "a")
        .replace("é", "e").replace("è", "e").replace("ê", "e")
        .replace("í", "i").replace("ó", "o").replace("ú", "u")
        .replace("ñ", "n").replace("ü", "u").replace("ö", "o")
        .replace("ä", "a").trim()

    val normHome = normalize(homeTeam)
    val normAway = normalize(awayTeam)
    val normMyName = normalize(myTeam.name)
    val normMyShort = normalize(myTeam.shortName)

    fun matchesMyTeam(normApiName: String): Boolean {
        if (normApiName == normMyShort) return true
        if (normApiName.contains(normMyShort) || normMyShort.contains(normApiName)) return true
        val myPrefix = normMyName.take(4)
        val apiPrefix = normApiName.take(4)
        if (myPrefix.length >= 4 && apiPrefix.length >= 4 && myPrefix == apiPrefix) return true
        return when (teamId) {
            81  -> normApiName.contains("barca") || normApiName.contains("barcelona") || normApiName == "fcb"
            86  -> normApiName.contains("real madrid") || normApiName == "rma"
            65  -> normApiName.contains("man city") || normApiName.contains("manchester city") || normApiName == "mci"
            66  -> normApiName.contains("man utd") || normApiName.contains("manchester united") || normApiName == "mun"
            64  -> normApiName.contains("liverpool") || normApiName == "liv"
            57  -> normApiName.contains("arsenal") || normApiName == "ars"
            5   -> normApiName.contains("bayern") || normApiName == "bay"
            116 -> normApiName.contains("psg") || normApiName.contains("paris")
            102 -> normApiName.contains("inter") || normApiName == "int"
            100 -> normApiName.contains("ac milan") || normApiName == "mil"
            99  -> normApiName.contains("juventus") || normApiName == "juv"
            78  -> normApiName.contains("atletico") || normApiName.contains("atleti") || normApiName == "atm"
            else -> false
        }
    }

    val homeMatchesMine = matchesMyTeam(normHome)
    val awayMatchesMine = matchesMyTeam(normAway)

    return when {
        homeMatchesMine && !awayMatchesMine -> MatchTeamInfo(myDisplayName, awayTeam, true)
        awayMatchesMine && !homeMatchesMine -> MatchTeamInfo(myDisplayName, homeTeam, false)
        homeMatchesMine -> MatchTeamInfo(myDisplayName, awayTeam, true)
        else -> MatchTeamInfo(homeTeam, awayTeam, true)
    }
}

// ── Tło widgetu z uwzględnieniem przezroczystości ─────────────
private fun widgetBg(context: Context): ColorProvider {
    val alpha = (MatchPreferences.bgTransparency(context) * 220).toInt().coerceIn(50, 220)
    return ColorProvider(Color(android.graphics.Color.argb(alpha, 0x0D, 0x0D, 0x2B)))
}

// ── Format godziny (24h / 12h) ────────────────────────────────
private fun formatTime(context: Context, time24h: String): String {
    if (MatchPreferences.use24h(context)) return time24h
    return try {
        val parser = SimpleDateFormat("HH:mm", Locale.getDefault())
        val formatter = SimpleDateFormat("h:mm a", Locale.ENGLISH)
        val date = parser.parse(time24h) ?: return time24h
        formatter.format(date)
    } catch (e: Exception) { time24h }
}


// ── Helper: ikona wyjazdu z ustawień ─────────────────────────
private fun getAwayIconRes(context: Context): Int {
    return when (MatchPreferences.getAwayIcon(context)) {
        com.nextmatchwidget.app.MatchPreferences.AwayIcon.PLANE -> R.drawable.ic_flight_takeoff
        com.nextmatchwidget.app.MatchPreferences.AwayIcon.BUS -> R.drawable.ic_transport_bus
        com.nextmatchwidget.app.MatchPreferences.AwayIcon.CAR -> R.drawable.ic_transport_car
    }
}

// ═══════════════════════════════════════════════════════════
// WIDGET 4x1 — Free
// ═══════════════════════════════════════════════════════════
class MatchWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val result = MatchRepository(context).getNextMyTeamMatch()
        provideContent { Widget4x1(context, result) }
    }
}

class MatchWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MatchWidget()
}

@Composable
private fun Widget4x1(context: Context, result: MatchResult) {
    val showLogo = MatchPreferences.showLogo(context)

    Box(
        modifier = GlanceModifier.fillMaxSize()
            .background(widgetBg(context))
            .cornerRadius(16.dp)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        when (result) {
            is MatchResult.NoTeamSelected ->
                InfoMessage("⚽", "Set your favorite team in the app")
            is MatchResult.Error ->
                InfoMessage("⚠️", result.message)
            is MatchResult.NoInternet ->
                if (result.cachedMatch != null)
                    MatchContent4x1(context, result.cachedMatch, showLogo)
                else InfoMessage("📡", "No connection")
            is MatchResult.Success ->
                MatchContent4x1(context, result.match, showLogo)
        }
    }
}

@Composable
private fun MatchContent4x1(
    context: Context,
    match: com.nextmatchwidget.app.model.Match,
    showLogo: Boolean
) {
    val info = getMatchTeamInfo(context, match.homeTeam, match.awayTeam)
    val isFinished = match.status == MatchStatus.FINISHED
    val refreshColor = if (isFinished) OrangeRefresh else ColorProvider(Color(0xFF666688))

    Row(
        modifier = GlanceModifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Logo Matchly (lub własna grafika w przyszłości)
        if (showLogo) {
            Image(
                provider = ImageProvider(R.drawable.matchly_logo),
                contentDescription = "logo",
                modifier = GlanceModifier.width(36.dp).height(36.dp)
            )
            if (!info.isHome) {
                Spacer(modifier = GlanceModifier.width(4.dp))
                Text("|", style = TextStyle(color = SeparatorColor, fontSize = 16.sp))
            }
            Spacer(modifier = GlanceModifier.width(8.dp))
        }

        Column(modifier = GlanceModifier.defaultWeight()) {
            // Wiersz 1: Drużyny
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (info.isHome) {
                    Image(provider = ImageProvider(R.drawable.ic_favorite_border),
                        contentDescription = "fav",
                        modifier = GlanceModifier.width(11.dp).height(11.dp))
                    Spacer(modifier = GlanceModifier.width(3.dp))
                    Text(info.myName, style = TextStyle(color = WhiteGlance, fontSize = 13.sp))
                    Text("  -  ", style = TextStyle(color = GrayGlance, fontSize = 11.sp))
                    Text(info.rivalName, style = TextStyle(color = WhiteGlance, fontSize = 12.sp))
                } else {
                    Text(info.rivalName, style = TextStyle(color = WhiteGlance, fontSize = 12.sp))
                    Text("  -  ", style = TextStyle(color = GrayGlance, fontSize = 11.sp))
                    Image(provider = ImageProvider(R.drawable.ic_favorite_border),
                        contentDescription = "fav",
                        modifier = GlanceModifier.width(11.dp).height(11.dp))
                    Spacer(modifier = GlanceModifier.width(3.dp))
                    Text(info.myName, style = TextStyle(color = WhiteGlance, fontSize = 13.sp))
                    Spacer(modifier = GlanceModifier.width(3.dp))
                    Image(provider = ImageProvider(getAwayIconRes(context)),
                        contentDescription = "away",
                        modifier = GlanceModifier.width(11.dp).height(11.dp))
                }
            }

            Spacer(modifier = GlanceModifier.height(3.dp))

            // Wiersz 2: Status / Data — bez TV (4x1 free)
            Row(verticalAlignment = Alignment.CenterVertically) {
                MatchStatusText(match.status, match.utcDate, context, fontSize = 11.sp)
            }
        }

        // Refresh — prawy górny róg
        Box(
            modifier = GlanceModifier.width(26.dp).fillMaxHeight(),
            contentAlignment = Alignment.TopCenter
        ) {
            Image(
                provider = ImageProvider(R.drawable.ic_refresh),
                contentDescription = "refresh",
                modifier = GlanceModifier.width(16.dp).height(16.dp)
                    .clickable(onClick = actionRunCallback<RefreshAction>())
            )
        }
    }
}

// ═══════════════════════════════════════════════════════════
// WIDGET 2x1 — Small (BEZ logo, BEZ TV — zawsze)
// ═══════════════════════════════════════════════════════════
class MatchWidgetSmall : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val result = MatchRepository(context).getNextMyTeamMatch()
        provideContent { Widget2x1(context, result) }
    }
}

class MatchWidgetSmallReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MatchWidgetSmall()
}

@Composable
private fun Widget2x1(context: Context, result: MatchResult) {
    Box(
        modifier = GlanceModifier.fillMaxSize()
            .background(widgetBg(context))
            .cornerRadius(14.dp)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        when (result) {
            is MatchResult.NoTeamSelected -> SmallInfoRow("Set team in app")
            is MatchResult.Error -> SmallInfoRow("No data")
            is MatchResult.NoInternet ->
                if (result.cachedMatch != null) SmallContent(context, result.cachedMatch)
                else SmallInfoRow("Offline")
            is MatchResult.Success -> SmallContent(context, result.match)
        }
    }
}

@Composable
private fun SmallInfoRow(message: String) {
    Row(
        modifier = GlanceModifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(message, style = TextStyle(color = GrayGlance, fontSize = 11.sp),
            modifier = GlanceModifier.defaultWeight())
        Image(
            provider = ImageProvider(R.drawable.ic_refresh),
            contentDescription = "refresh",
            modifier = GlanceModifier.width(14.dp).height(14.dp)
                .clickable(onClick = actionRunCallback<RefreshAction>())
        )
    }
}

// Układ Small — Twoja zmiana zachowana:
// Wiersz 1: ♡ MójTeam (+ ✈ jeśli wyjazd)
// Wiersz 2: vs Rywal
// Wiersz 3: Data / Status
@Composable
private fun SmallContent(context: Context, match: com.nextmatchwidget.app.model.Match) {
    val info = getMatchTeamInfo(context, match.homeTeam, match.awayTeam)

    Row(
        modifier = GlanceModifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = GlanceModifier.defaultWeight()) {

            // Wiersz 1: Moja drużyna z serduszkiem
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(provider = ImageProvider(R.drawable.ic_favorite_border),
                    contentDescription = "fav",
                    modifier = GlanceModifier.width(11.dp).height(11.dp))
                Spacer(modifier = GlanceModifier.width(3.dp))
                Text(info.myName, style = TextStyle(color = WhiteGlance, fontSize = 14.sp))
                if (!info.isHome) {
                    Spacer(modifier = GlanceModifier.width(3.dp))
                    Image(provider = ImageProvider(getAwayIconRes(context)),
                        contentDescription = "away",
                        modifier = GlanceModifier.width(11.dp).height(11.dp))
                }
            }

            // Wiersz 2: Rywal
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("vs  ", style = TextStyle(color = GrayGlance, fontSize = 10.sp))
                Text(info.rivalName, style = TextStyle(color = WhiteGlance, fontSize = 12.sp))
            }

            Spacer(modifier = GlanceModifier.height(3.dp))

            // Wiersz 3: Status / Data
            Row(verticalAlignment = Alignment.CenterVertically) {
                MatchStatusText(match.status, match.utcDate, context, fontSize = 10.sp)
            }
        }

        // Refresh — górny prawy
        Box(modifier = GlanceModifier.width(22.dp).fillMaxHeight(),
            contentAlignment = Alignment.TopCenter) {
            Image(provider = ImageProvider(R.drawable.ic_refresh),
                contentDescription = "refresh",
                modifier = GlanceModifier.width(14.dp).height(14.dp)
                    .clickable(onClick = actionRunCallback<RefreshAction>()))
        }
    }
}

// ═══════════════════════════════════════════════════════════
// WIDGET 4x2 — Premium Large
// ═══════════════════════════════════════════════════════════
class MatchWidgetLarge : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val result = MatchRepository(context).getNextMyTeamMatch()
        provideContent { Widget4x2(context, result) }
    }
}

class MatchWidgetLargeReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MatchWidgetLarge()
}

@Composable
private fun Widget4x2(context: Context, result: MatchResult) {
    // val showVenue = MatchPreferences.showVenue(context) // TODO: venue z API — zakomentowane
    val showTv = MatchPreferences.showTvChannel(context)
    val showLogo = MatchPreferences.showLogo(context)
    val logoWidth = 38.dp
    val logoGap = 8.dp

    Box(
        modifier = GlanceModifier.fillMaxSize()
            .background(widgetBg(context))
            .cornerRadius(16.dp)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.TopStart
    ) {
        // Blokada premium — overlay gdy użytkownik nie ma premium
        val isPremium = MatchPreferences.isPremium(context)
        if (!isPremium) {
            Box(
                modifier = GlanceModifier.fillMaxSize()
                    .background(ColorProvider(Color(0xCC0D0D2B))),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("👑", style = TextStyle(fontSize = 22.sp))
                    Spacer(modifier = GlanceModifier.height(4.dp))
                    Text("Premium Widget", style = TextStyle(
                        color = GoldGlance, fontSize = 12.sp, fontWeight = FontWeight.Bold))
                    Text("Unlock in app", style = TextStyle(
                        color = GrayGlance, fontSize = 10.sp))
                }
            }
            return@Box
        }

        val match = when (result) {
            is MatchResult.Success -> result.match
            is MatchResult.NoInternet -> result.cachedMatch
            else -> null
        }

        if (match == null) {
            InfoMessage("⚽", "Set your favorite team in the app")
            return@Box
        }

        val info = getMatchTeamInfo(context, match.homeTeam, match.awayTeam)
        val tvChannel = getPolishTvChannel(match.competition)

        // Numer kolejki lub faza turnieju — tylko jeśli dostępne z API
        val lang = MatchPreferences.appLanguage(context)
        val roundInfo: String? = when {
            match.stage != null && match.stage != "REGULAR_SEASON" ->
                translateStage(match.stage, lang)
            match.matchday != null -> if (lang == "en")
                "Matchday ${match.matchday}" else "${match.matchday}. kolejka"
            else -> null
        }

        Column(modifier = GlanceModifier.fillMaxSize()) {

            // ── LINIA 0: Rozgrywki + Refresh ─────────────────────────
            // Logika wyrównania:
            // - showLogo=true  → lewa linia szerokości logo, potem tekst (równo z drużynami)
            // - showLogo=false → brak lewej linii i brak prawej, tekst od lewej krawędzi
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (showLogo) {
                    // Lewa linia — dokładnie szerokości logo (38dp)
                    // Dzięki temu tekst rozgrywek zaczyna się równo z nazwami drużyn
                    Box(modifier = GlanceModifier.width(logoWidth + logoGap).height(1.dp)
                        .background(GoldBorder)) {}
                    Spacer(modifier = GlanceModifier.width(logoGap))
                }
                // Nazwa rozgrywek
                Text(match.competition.uppercase(), style = TextStyle(
                    color = GoldGlance, fontSize = 9.sp, fontWeight = FontWeight.Bold))
                // Numer kolejki / faza — tylko gdy dane z API dostępne
                if (roundInfo != null) {
                    Text("  •  $roundInfo", style = TextStyle(
                        color = GoldBorder, fontSize = 9.sp))
                }
                Spacer(modifier = GlanceModifier.width(6.dp))
                if (showLogo) {
                    // Prawa linia — tylko gdy jest logo (zachowuje symetrię)
                    Box(modifier = GlanceModifier.defaultWeight().height(1.dp)
                        .background(GoldBorder)) {}
                    Spacer(modifier = GlanceModifier.width(8.dp))
                } else {
                    // Bez logo — tylko spacer przed refresh
                    Box(modifier = GlanceModifier.defaultWeight().height(0.dp)) {}
                    Spacer(modifier = GlanceModifier.width(8.dp))
                }
                Image(provider = ImageProvider(R.drawable.ic_refresh),
                    contentDescription = "refresh",
                    modifier = GlanceModifier.width(14.dp).height(14.dp)
                        .clickable(onClick = actionRunCallback<RefreshAction>()))
            }

            Spacer(modifier = GlanceModifier.height(8.dp))

            // ── LINIA 1: Logo + Drużyny ───────────────────────────────
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (showLogo) {
                    // Własna grafika lub matchly_logo
                    val customLogoPath = MatchPreferences.getCustomLogoUri(
                        context, loadTeamId(context))
                    val logoProvider = if (customLogoPath != null) {
                        try {
                            val bitmap = android.graphics.BitmapFactory.decodeFile(customLogoPath)
                            if (bitmap != null) ImageProvider(bitmap)
                            else ImageProvider(R.drawable.matchly_logo)
                        } catch (e: Exception) { ImageProvider(R.drawable.matchly_logo) }
                    } else { ImageProvider(R.drawable.matchly_logo) }

                    Image(provider = logoProvider, contentDescription = "logo",
                        modifier = GlanceModifier.width(logoWidth).height(logoWidth))
                    if (!info.isHome) {
                        Spacer(modifier = GlanceModifier.width(4.dp))
                        Text("|", style = TextStyle(color = SeparatorColor, fontSize = 18.sp))
                    }
                    Spacer(modifier = GlanceModifier.width(logoGap))
                }

                Column(modifier = GlanceModifier.defaultWeight()) {
                    // Drużyny
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (info.isHome) {
                            Image(provider = ImageProvider(R.drawable.ic_favorite_border),
                                contentDescription = "fav",
                                modifier = GlanceModifier.width(11.dp).height(11.dp))
                            Spacer(modifier = GlanceModifier.width(3.dp))
                            Text(info.myName, style = TextStyle(
                                color = WhiteGlance, fontSize = 14.sp))
                            Text("  -  ", style = TextStyle(color = GrayGlance, fontSize = 12.sp))
                            Text(info.rivalName, style = TextStyle(
                                color = WhiteGlance, fontSize = 13.sp))
                        } else {
                            Text(info.rivalName, style = TextStyle(
                                color = WhiteGlance, fontSize = 13.sp))
                            Text("  -  ", style = TextStyle(color = GrayGlance, fontSize = 12.sp))
                            Image(provider = ImageProvider(R.drawable.ic_favorite_border),
                                contentDescription = "fav",
                                modifier = GlanceModifier.width(11.dp).height(11.dp))
                            Spacer(modifier = GlanceModifier.width(3.dp))
                            Text(info.myName, style = TextStyle(
                                color = WhiteGlance, fontSize = 14.sp))
                            Spacer(modifier = GlanceModifier.width(3.dp))
                            Image(provider = ImageProvider(getAwayIconRes(context)),
                                contentDescription = "away",
                                modifier = GlanceModifier.width(11.dp).height(11.dp))
                        }
                    }

                    Spacer(modifier = GlanceModifier.height(3.dp))

                    // Status + TV
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        MatchStatusText(match.status, match.utcDate, context, fontSize = 11.sp)
                        if (showTv &&
                            match.status != MatchStatus.LIVE &&
                            match.status != MatchStatus.PAUSED &&
                            !isMatchLiveByTime(match.utcDate)) {
                            Text("  •  $tvChannel", style = TextStyle(
                                color = GrayGlance, fontSize = 10.sp))
                        }
                    }
                }
            }
        }
    }
}

// ═══════════════════════════════════════════════════════════
// HELPER: Status meczu — wszystkie stany
// ═══════════════════════════════════════════════════════════
@Composable
private fun MatchStatusText(
    status: MatchStatus,
    utcDate: String,
    context: Context,
    fontSize: androidx.compose.ui.unit.TextUnit
) {
    when {
        status == MatchStatus.PAUSED ->
            Text("⏸ HALF TIME", style = TextStyle(
                color = ColorProvider(Color(0xFFFFAA00)),
                fontSize = fontSize, fontWeight = FontWeight.Bold))
        status == MatchStatus.LIVE || isMatchLiveByTime(utcDate) ->
            Text("🟢 LIVE", style = TextStyle(
                color = GreenGlance, fontSize = fontSize, fontWeight = FontWeight.Bold))
        status == MatchStatus.FINISHED ->
            Text("⚫ FINISHED", style = TextStyle(
                color = FinishedGray, fontSize = fontSize))
        status == MatchStatus.POSTPONED ->
            Text("⚠️ POSTPONED", style = TextStyle(
                color = ColorProvider(Color(0xFFFFAA00)), fontSize = fontSize))
        status == MatchStatus.SUSPENDED ->
            Text("🔴 SUSPENDED", style = TextStyle(
                color = ColorProvider(Color(0xFFFF4444)), fontSize = fontSize))
        status == MatchStatus.CANCELLED ->
            Text("❌ CANCELLED", style = TextStyle(
                color = FinishedGray, fontSize = fontSize))
        else -> {
            val (dateText, timeText, isToday) = formatSmartDate(utcDate)
            val formattedTime = formatTime(context, timeText)
            Text(dateText, style = TextStyle(
                color = if (isToday) GoldGlance else WhiteGlance,
                fontSize = fontSize))
            Text("  •  $formattedTime", style = TextStyle(
                color = GrayGlance, fontSize = fontSize))
        }
    }
}

// ═══════════════════════════════════════════════════════════
// REFRESH ACTION
// ═══════════════════════════════════════════════════════════
class RefreshAction : ActionCallback {
    override suspend fun onAction(
        context: Context, glanceId: GlanceId, parameters: ActionParameters
    ) {
        MatchRepository(context).clearCache()
        MatchWidget().updateAll(context)
        MatchWidgetSmall().updateAll(context)
        MatchWidgetLarge().updateAll(context)
    }
}

@Composable
private fun InfoMessage(icon: String, message: String) {
    Row(modifier = GlanceModifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically) {
        Text(icon, style = TextStyle(fontSize = 18.sp))
        Spacer(modifier = GlanceModifier.width(8.dp))
        Text(message, style = TextStyle(color = GrayGlance, fontSize = 12.sp),
            modifier = GlanceModifier.defaultWeight())
        Image(provider = ImageProvider(R.drawable.ic_refresh),
            contentDescription = "refresh",
            modifier = GlanceModifier.width(16.dp).height(16.dp)
                .clickable(onClick = actionRunCallback<RefreshAction>()))
    }
}

// ── Dane stadionów (zakomentowane — API free nie zwraca stadionu)
// fun getVenueInfo(homeTeam: String): String { ... }

// ── Funkcje pomocnicze ────────────────────────────────────────
fun formatMatchDate(utcDate: String): String {
    return try {
        val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.getDefault())
        parser.timeZone = TimeZone.getTimeZone("UTC")
        val date = parser.parse(utcDate) ?: return utcDate
        val formatter = SimpleDateFormat("EEEE, d MMM • HH:mm", java.util.Locale.getDefault())
        formatter.timeZone = TimeZone.getTimeZone("Europe/Warsaw")
        formatter.format(date)
    } catch (e: Exception) { utcDate }
}

fun formatSmartDate(utcDate: String): Triple<String, String, Boolean> {
    return try {
        val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.getDefault())
        parser.timeZone = TimeZone.getTimeZone("UTC")
        val date = parser.parse(utcDate) ?: return Triple(utcDate, "", false)
        val now = Calendar.getInstance(TimeZone.getTimeZone("Europe/Warsaw"))
        val matchCal = Calendar.getInstance(TimeZone.getTimeZone("Europe/Warsaw"))
        matchCal.time = date
        val timeFormatter = SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
        timeFormatter.timeZone = TimeZone.getTimeZone("Europe/Warsaw")
        val time = timeFormatter.format(date)
        val dateFormatter = SimpleDateFormat("EEEE, d MMM", java.util.Locale.getDefault())
        dateFormatter.timeZone = TimeZone.getTimeZone("Europe/Warsaw")
        when {
            now.get(Calendar.DAY_OF_YEAR) == matchCal.get(Calendar.DAY_OF_YEAR) &&
                    now.get(Calendar.YEAR) == matchCal.get(Calendar.YEAR) ->
                Triple("today", time, true)
            matchCal.get(Calendar.DAY_OF_YEAR) == now.get(Calendar.DAY_OF_YEAR) + 1 &&
                    now.get(Calendar.YEAR) == matchCal.get(Calendar.YEAR) ->
                Triple("tomorrow", time, true)
            else -> Triple(dateFormatter.format(date), time, false)
        }
    } catch (e: Exception) { Triple(utcDate, "", false) }
}

fun isMatchLiveByTime(utcDate: String): Boolean {
    return try {
        val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.getDefault())
        parser.timeZone = TimeZone.getTimeZone("UTC")
        val matchTime = parser.parse(utcDate)?.time ?: return false
        val diff = (System.currentTimeMillis() - matchTime) / 60000
        diff in 0..105
    } catch (e: Exception) { false }
}