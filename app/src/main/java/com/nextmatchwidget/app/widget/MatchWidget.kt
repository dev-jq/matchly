package com.nextmatchwidget.app.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import com.nextmatchwidget.app.data.ALL_TEAMS
import com.nextmatchwidget.app.data.MatchPreferences
import com.nextmatchwidget.app.R
import com.nextmatchwidget.app.api.translateCompetition
import com.nextmatchwidget.app.api.translateStage
import com.nextmatchwidget.app.data.loadTeamId
import com.nextmatchwidget.app.data.loadTeamType
import com.nextmatchwidget.app.data.loadCustomTeams
import com.nextmatchwidget.app.data.TeamType
import com.nextmatchwidget.app.model.MatchStatus
import com.nextmatchwidget.app.model.getPolishTvChannel
import com.nextmatchwidget.app.repository.MatchRepository
import com.nextmatchwidget.app.repository.MatchResult
import java.text.SimpleDateFormat
import java.util.*

private val GoldGlance = ColorProvider(Color(0xFFD4AF37))
private val WhiteGlance = ColorProvider(Color.White)
private val GrayGlance = ColorProvider(Color(0xFF8888AA))
private val GreenGlance = ColorProvider(Color(0xFF4CAF50))
private val FinishedGray = ColorProvider(Color(0xFF666688))
private val OrangeGlance = ColorProvider(Color(0xFFFFAA00))
private val OrangeRefresh = ColorProvider(Color(0xFFFF6B35))
private val GoldBorder = ColorProvider(Color(0xAAD4AF37))
private val SeparatorColor = ColorProvider(Color(0xFF444466))

// Helper tłumaczeń — widget nie może używać stringResource()
internal fun str(context: Context, pl: String, en: String): String =
    if (MatchPreferences.appLanguage(context) == "en") en else pl

internal fun isEn(context: Context) = MatchPreferences.appLanguage(context) == "en"

internal data class MatchTeamInfo(
    val myName: String,
    val rivalName: String,
    val isHome: Boolean,
    val isTournament: Boolean = false
)

// Helper ikona wyjazdu z ustawień
internal fun getAwayIconRes(context: Context): Int = when (MatchPreferences.getAwayIcon(context)) {
    MatchPreferences.AwayIcon.PLANE -> R.drawable.ic_flight_takeoff
    MatchPreferences.AwayIcon.BUS -> R.drawable.ic_transport_bus
    MatchPreferences.AwayIcon.CAR -> R.drawable.ic_transport_car
}

private val teamNameTranslations = mapOf(
    // Reprezentacje MŚ 2026
    "portugal" to "Portugalia",
    "germany" to "Niemcy",
    "france" to "Francja",
    "england" to "Anglia",
    "netherlands" to "Holandia",
    "poland" to "Polska",
    "argentina" to "Argentyna",
    "brazil" to "Brazylia",
    "italy" to "Włochy",
    "spain" to "Hiszpania",
    "usa" to "USA",
    "united states" to "USA",
    "mexico" to "Meksyk",
    "japan" to "Japonia",
    "korea republic" to "Korea Pd.",
    "south korea" to "Korea Pd.",
    "morocco" to "Maroko",
    "croatia" to "Chorwacja",
    "uruguay" to "Urugwaj",
    "serbia" to "Serbia",
    "senegal" to "Senegal",
    "cameroon" to "Kamerun",
    "canada" to "Kanada",
    "austria" to "Austria",
    "switzerland" to "Szwajcaria",
    "belgium" to "Belgia",
    "denmark" to "Dania",
    "norway" to "Norwegia",
    "sweden" to "Szwecja",
    "ukraine" to "Ukraina",
    "turkey" to "Turcja",
    "czechia" to "Czechy",
    "czech republic" to "Czechy",
    "romania" to "Rumunia",
    "hungary" to "Węgry",
    "scotland" to "Szkocja",
    "wales" to "Walia",
    "egypt" to "Egipt",
    "ghana" to "Ghana",
    "nigeria" to "Nigeria",
    "algeria" to "Algieria",
    "colombia" to "Kolumbia",
    "ecuador" to "Ekwador",
    "paraguay" to "Paragwaj",
    "chile" to "Chile",
    "saudi arabia" to "Arabia Saudyjska",
    "iran" to "Iran",
    "iraq" to "Irak",
    "jordan" to "Jordania",
    "qatar" to "Katar",
    "uzbekistan" to "Uzbekistan",
    "new zealand" to "Nowa Zelandia",
    "south africa" to "RPA",
    "dr congo" to "DR Konga",
    "ivory coast" to "Wybrzeże Kości Słoniowej",
    "cape verde" to "Wyspy Zielonego Przylądka",
    "haiti" to "Haiti",
    "panama" to "Panama",
    "curacao" to "Curaçao",
    "bosnia and herzegovina" to "Bośnia i Hercegowina",
    // Kluby — popularne
    "real madrid" to "Real Madryt",
    "atletico madrid" to "Atletico Madryt",
    "inter milan" to "Inter Mediolan",
    "ac milan" to "AC Milan",
    "juventus" to "Juventus",
    "paris saint-germain" to "PSG",
    "manchester city" to "Man. City",
    "manchester united" to "Man. United",
    "fc barcelona" to "FC Barcelona",
    "liverpool" to "Liverpool",
    "arsenal" to "Arsenal",
    "chelsea" to "Chelsea",
    "tottenham hotspur" to "Tottenham",
    "bayern munich" to "Bayern",
    "borussia dortmund" to "Dortmund",
)

internal fun translateTeamName(name: String, lang: String): String {
    if (lang != "pl") return name // EN — zostaw bez zmian
    return teamNameTranslations[name.lowercase()] ?: name
}

private fun isTournamentMatch(competition: String): Boolean {
    val c = competition.lowercase()
    return c.contains("world cup") || c.contains("mistrzostwa") ||
            c.contains("fifa") ||
            c.contains("champions league") || c.contains("europa league") ||
            c.contains("european championship") || c.contains("euro ") ||
            c.contains("nations league") || c.contains("copa america") ||
            c.contains("gold cup") || c.contains("confederations")
}

internal fun getMatchTeamInfo(
    context: Context,
    homeTeam: String,
    awayTeam: String,
    competition: String = "",
    teamId: Int = loadTeamId(context),
    teamType: TeamType = loadTeamType(context)
): MatchTeamInfo {
    if (teamId == -1) return MatchTeamInfo(homeTeam, awayTeam, true)

    // ── Custom drużyna
    if (teamType == TeamType.CUSTOM) {
        val customTeams = loadCustomTeams(context)
        val myCustomTeam = customTeams.find { it.id == teamId }
        if (myCustomTeam != null) {
            val isHome = homeTeam == myCustomTeam.name
            return MatchTeamInfo(
                myName = myCustomTeam.name,
                rivalName = if (isHome) awayTeam else homeTeam,
                isHome = isHome
            )
        }
    }

    val myTeam = ALL_TEAMS.find { it.id == teamId } ?: return MatchTeamInfo(homeTeam, awayTeam, true)
    val myDisplayName = myTeam.name

    fun normalize(s: String): String = s.lowercase()
        .replace("ç","c").replace("ã","a").replace("á","a")
        .replace("é","e").replace("è","e").replace("ê","e")
        .replace("í","i").replace("ó","o").replace("ú","u")
        .replace("ñ","n").replace("ü","u").replace("ö","o")
        .replace("ä","a").trim()

    val normHome = normalize(homeTeam)
    val normAway = normalize(awayTeam)
    val normMyName = normalize(myTeam.name)
    val normMyShort = normalize(myTeam.shortName)

    fun matchesMyTeam(n: String): Boolean {
        if (myTeam.type == TeamType.NATIONAL) {
            // Pobierz prawdziwą nazwę z API cache (ustawioną przez fetchAndCacheWCTeams)
            val realName = MatchRepository.getWCTeamName(context, myTeam.shortName)
            if (realName != null) {
                val normRealName = normalize(realName)
                return n == normRealName || n == normalize(realName.split(" ").last())
            }
            // Fallback
            return when (teamId) {
                760 -> n == "esp" || n == "spain"
                759 -> n == "ger" || n == "germany"
                773 -> n == "fra" || n == "france"
                770 -> n == "eng" || n == "england"
                765 -> n == "por" || n == "portugal"
                764 -> n == "ned" || n == "netherlands"
                794 -> n == "pol" || n == "poland"
                762 -> n == "arg" || n == "argentina"
                769 -> n == "bra" || n == "brazil"
                771 -> n == "ita" || n == "italy"
                else -> n == normMyShort
            }
        }
        // Kluby
        if (n == normMyShort) return true
        if (n.contains(normMyShort) || normMyShort.contains(n)) return true
        val mp = normMyName.take(4); val ap = n.take(4)
        if (mp.length >= 4 && ap.length >= 4 && mp == ap) return true
        return when (teamId) {
            81  -> n.contains("barca") || n.contains("barcelona") || n == "fcb"
            86  -> n.contains("real madrid") || n == "rma"
            65  -> n.contains("manchester city") || n.contains("man city") || n == "mci"
            66  -> n.contains("manchester united") || n.contains("man utd") || n == "mun"
            64  -> n.contains("liverpool") || n == "liv"
            57  -> n.contains("arsenal") || n == "ars"
            5   -> n.contains("bayern") || n == "bay"
            116 -> n.contains("paris") || n == "psg"
            102 -> n.contains("inter milan") || n == "int"
            100 -> n.contains("ac milan") || n == "mil"
            99  -> n.contains("juventus") || n == "juv"
            78  -> n.contains("atletico") || n == "atm"
            else -> false
        }
    }

    val hm = matchesMyTeam(normHome)
    val am = matchesMyTeam(normAway)
    val isTournament = isTournamentMatch(competition)
    val lang = MatchPreferences.appLanguage(context)
    return when {
        hm && !am -> MatchTeamInfo(myDisplayName, translateTeamName(awayTeam, lang), true, isTournament)
        am && !hm -> MatchTeamInfo(myDisplayName, translateTeamName(homeTeam, lang), false, isTournament)
        hm        -> MatchTeamInfo(myDisplayName, translateTeamName(awayTeam, lang), true, isTournament)
        else      -> MatchTeamInfo(homeTeam, awayTeam, true, isTournament)
    }
}

internal fun widgetBg(context: Context, env: WidgetEnv? = null): ColorProvider {
    val isPremium = MatchPreferences.isPremium(context)
    // Ustawienia widgetu (2.3.0) mają pierwszeństwo przed globalnymi
    val transparency = env?.transparency ?: MatchPreferences.bgTransparency(context)
    return if (isPremium) {
        // Premium: własny kolor z ustawień
        val color = env?.bgColor ?: MatchPreferences.getWidgetBgColor(context)
        val alpha = (transparency * 255).toInt().coerceIn(50, 255)
        val r = android.graphics.Color.red(color)
        val g = android.graphics.Color.green(color)
        val b = android.graphics.Color.blue(color)
        ColorProvider(Color(android.graphics.Color.argb(alpha, r, g, b)))
    } else {
        // Free: stały granat z przezroczystością
        val alpha = (transparency * 220).toInt().coerceIn(50, 220)
        ColorProvider(Color(android.graphics.Color.argb(alpha, 0x0D, 0x0D, 0x2B)))
    }
}

internal fun formatTime(context: Context, time24h: String): String {
    if (MatchPreferences.use24h(context)) return time24h
    return try {
        val p = SimpleDateFormat("HH:mm", Locale.getDefault())
        val f = SimpleDateFormat("h:mm a", Locale.ENGLISH)
        f.format(p.parse(time24h) ?: return time24h)
    } catch (e: Exception) { time24h }
}

// ═══ WIDGET 4x1 — Free ═══════════════════════════════════════
class MatchWidget : GlanceAppWidget() {
    override val sizeMode: androidx.glance.appwidget.SizeMode = androidx.glance.appwidget.SizeMode.Exact
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val env = WidgetEnv.load(context, id)
        val result = MatchRepository(context).getNextMatch(env.teamId, env.teamType)
        provideContent {
            val (e, r) = rememberWidgetData(context, id, env, result)
            CompositionLocalProvider(LocalWidgetEnv provides e) {
                if (e.isV2) Widget4x1V2(context, r) else Widget4x1(context, r)
            }
        }
    }
}
class MatchWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MatchWidget()
    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        appWidgetIds.forEach { com.nextmatchwidget.app.data.WidgetConfigStore.delete(context, it) }
    }
}

@Composable
private fun Widget4x1(context: Context, result: MatchResult) {
    Box(modifier = GlanceModifier.fillMaxSize().background(widgetBackground(context))
        .cornerRadius(16.dp).padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.CenterStart) {
        when (result) {
            is MatchResult.NoTeamSelected ->
                InfoMessage("⚽", str(context, "Ustaw drużynę w aplikacji", "Set team in app"))
            is MatchResult.Error -> {
                when {
                    result.message.startsWith("THROTTLED:") -> {
                        val minutes = result.message.substringAfter("THROTTLED:")
                        InfoMessage("⏳",
                            str(context,
                                "Odśwież za $minutes min • 👑 Premium bez limitu",
                                "Refresh in $minutes min • 👑 Premium = unlimited"))
                    }
                    result.message == "NO_MATCHES" ->
                        InfoMessage("📅",
                            str(context, "Brak nadchodzących meczów", "No upcoming matches"))
                    else ->
                        InfoMessage("⚠️",
                            str(context, "Brak danych", "No data"))
                }
            }
            is MatchResult.NoInternet ->
                if (result.cachedMatch != null) MatchContent4x1(context, result.cachedMatch, MatchPreferences.showLogo(context))
                else InfoMessage("📡", str(context, "Brak połączenia", "No connection"))
            is MatchResult.Success ->
                MatchContent4x1(context, result.match, MatchPreferences.showLogo(context))
        }
    }
}

@Composable
private fun MatchContent4x1(context: Context, match: com.nextmatchwidget.app.model.Match, showLogo: Boolean) {
    val info = widgetTeamInfo(context, match)
    Row(modifier = GlanceModifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
        if (showLogo) {
            Image(provider = ImageProvider(R.drawable.matchly_logo), contentDescription = "logo",
                modifier = GlanceModifier.width(36.dp).height(36.dp))
            if (!info.isHome) {
                Spacer(modifier = GlanceModifier.width(4.dp))
                Text("|", style = TextStyle(color = SeparatorColor, fontSize = 16.sp))
            }
            Spacer(modifier = GlanceModifier.width(8.dp))
        }
        Column(modifier = GlanceModifier.defaultWeight()) {
            TeamsRow(context, info, 13.sp, 12.sp, 11.sp)
            Spacer(modifier = GlanceModifier.height(3.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                MatchStatusText(match.status, match.utcDate, context, 11.sp, scoreSuffix(match))
            }
        }
        Box(modifier = GlanceModifier.width(26.dp).fillMaxHeight(), contentAlignment = Alignment.TopCenter) {
            Image(provider = ImageProvider(R.drawable.ic_refresh), contentDescription = "refresh",
                modifier = GlanceModifier.width(16.dp).height(16.dp).clickable(onClick = actionRunCallback<RefreshAction>()))
        }
    }
}

// ═══ WIDGET 2x1 — Small ══════════════════════════════════════
class MatchWidgetSmall : GlanceAppWidget() {
    override val sizeMode: androidx.glance.appwidget.SizeMode = androidx.glance.appwidget.SizeMode.Exact
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val env = WidgetEnv.load(context, id)
        val result = MatchRepository(context).getNextMatch(env.teamId, env.teamType)
        provideContent {
            val (e, r) = rememberWidgetData(context, id, env, result)
            CompositionLocalProvider(LocalWidgetEnv provides e) {
                if (e.isV2) Widget2x1V2(context, r) else Widget2x1(context, r)
            }
        }
    }
}
class MatchWidgetSmallReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MatchWidgetSmall()
    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        appWidgetIds.forEach { com.nextmatchwidget.app.data.WidgetConfigStore.delete(context, it) }
    }
}

@Composable
private fun Widget2x1(context: Context, result: MatchResult) {
    Box(modifier = GlanceModifier.fillMaxSize().background(widgetBackground(context))
        .cornerRadius(14.dp).padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.CenterStart) {
        when (result) {
            is MatchResult.NoTeamSelected -> SmallInfoRow(str(context, "Ustaw drużynę", "Set team"))
            is MatchResult.Error -> {
                when {
                    result.message.startsWith("THROTTLED:") -> {
                        val minutes = result.message.substringAfter("THROTTLED:")
                        InfoMessage("⏳",
                            str(context,
                                "Odśwież za $minutes min • 👑 Premium bez limitu",
                                "Refresh in $minutes min • 👑 Premium = unlimited"))
                    }
                    result.message == "NO_MATCHES" ->
                        InfoMessage("📅",
                            str(context, "Brak nadchodzących meczów", "No upcoming matches"))
                    else ->
                        InfoMessage("⚠️",
                            str(context, "Brak danych", "No data"))
                }
            }
            is MatchResult.NoInternet ->
                if (result.cachedMatch != null) SmallContent(context, result.cachedMatch)
                else SmallInfoRow("Offline")
            is MatchResult.Success -> SmallContent(context, result.match)
        }
    }
}

@Composable
private fun SmallInfoRow(message: String) {
    Row(modifier = GlanceModifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
        Text(message, style = TextStyle(color = GrayGlance, fontSize = 11.sp),
            modifier = GlanceModifier.defaultWeight())
        Image(provider = ImageProvider(R.drawable.ic_refresh), contentDescription = "refresh",
            modifier = GlanceModifier.width(14.dp).height(14.dp).clickable(onClick = actionRunCallback<RefreshAction>()))
    }
}

// Układ Small: Wiersz 1 ♡ MójTeam (+ikona wyjazdu), Wiersz 2 vs Rywal, Wiersz 3 status/data
@Composable
private fun SmallContent(context: Context, match: com.nextmatchwidget.app.model.Match) {
    val info = widgetTeamInfo(context, match)
    Row(modifier = GlanceModifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = GlanceModifier.defaultWeight()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(provider = ImageProvider(R.drawable.ic_favorite_border), contentDescription = "fav",
                    modifier = GlanceModifier.width(11.dp).height(11.dp))
                Spacer(modifier = GlanceModifier.width(3.dp))
                Text(info.myName, style = TextStyle(color = WhiteGlance, fontSize = 14.sp))
                if (!info.isHome && !info.isTournament) {
                    Spacer(modifier = GlanceModifier.width(3.dp))
                    Image(provider = ImageProvider(getAwayIconRes(context)), contentDescription = "away",
                        modifier = GlanceModifier.width(11.dp).height(11.dp))
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("vs  ", style = TextStyle(color = GrayGlance, fontSize = 10.sp))
                Text(info.rivalName, style = TextStyle(color = WhiteGlance, fontSize = 12.sp))
            }
            Spacer(modifier = GlanceModifier.height(3.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                MatchStatusTextShort(match.status, match.utcDate, context, scoreSuffix(match))
            }
        }
        Box(modifier = GlanceModifier.width(22.dp).fillMaxHeight(), contentAlignment = Alignment.TopCenter) {
            Image(provider = ImageProvider(R.drawable.ic_refresh), contentDescription = "refresh",
                modifier = GlanceModifier.width(14.dp).height(14.dp).clickable(onClick = actionRunCallback<RefreshAction>()))
        }
    }
}

// ═══ WIDGET 4x2 — Premium Large ══════════════════════════════
class MatchWidgetLarge : GlanceAppWidget() {
    override val sizeMode: androidx.glance.appwidget.SizeMode = androidx.glance.appwidget.SizeMode.Exact
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val env = WidgetEnv.load(context, id)
        val result = MatchRepository(context).getNextMatch(env.teamId, env.teamType)
        provideContent {
            val (e, r) = rememberWidgetData(context, id, env, result)
            CompositionLocalProvider(LocalWidgetEnv provides e) {
                if (e.isV2) Widget4x2V2(context, r) else Widget4x2(context, r)
            }
        }
    }
}
class MatchWidgetLargeReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MatchWidgetLarge()
    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        appWidgetIds.forEach { com.nextmatchwidget.app.data.WidgetConfigStore.delete(context, it) }
    }
}

@Composable
private fun Widget4x2(context: Context, result: MatchResult) {
    val showTv = MatchPreferences.showTvChannel(context)
    val showLogo = MatchPreferences.showLogo(context)
    val logoWidth = 38.dp
    val logoGap = 8.dp

    Box(modifier = GlanceModifier.fillMaxSize().background(widgetBackground(context))
        .cornerRadius(16.dp).padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.TopStart) {

        val match = when (result) {
            is MatchResult.Success -> result.match
            is MatchResult.NoInternet -> result.cachedMatch
            else -> null
        }

        if (match == null) {
            val msg: String = when (result) {
                is MatchResult.Error -> when {
                    result.message.startsWith("THROTTLED:") -> {
                        val minutes = result.message.substringAfter("THROTTLED:")
                        str(context,
                            "Odśwież za $minutes min • 👑 Premium bez limitu",
                            "Refresh in $minutes min • 👑 Premium = unlimited")
                    }
                    result.message == "NO_MATCHES" ->
                        str(context, "Brak nadchodzących meczów", "No upcoming matches")
                    else ->
                        str(context, "Brak danych", "No data")
                }
                is MatchResult.NoTeamSelected ->
                    str(context, "Ustaw drużynę w aplikacji", "Set team in app")
                else ->
                    str(context, "Brak danych dla wybranej drużyny", "No data for selected team")
            }
            InfoMessage(icon = "⚽", message = msg)
            return@Box
        }

        val lang = MatchPreferences.appLanguage(context)
        val info = widgetTeamInfo(context, match)
        val tvChannel = getPolishTvChannel(match.competition)
        val competition = translateCompetition(match.competition, lang)
        val roundInfo: String? = when {
            match.stage != null && match.stage != "REGULAR_SEASON" -> translateStage(match.stage, lang)
            match.matchday != null -> if (lang == "en") "Matchday ${match.matchday}" else "${match.matchday}. kolejka"
            else -> null
        }

        Column(modifier = GlanceModifier.fillMaxSize()) {
            // Linia 0: Rozgrywki + kolejka + refresh
            Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                if (showLogo) {
                    Box(modifier = GlanceModifier.width(logoWidth + logoGap).height(1.dp).background(GoldBorder)) {}
                    Spacer(modifier = GlanceModifier.width(logoGap))
                }
                Text(("$competition").uppercase(), style = TextStyle(color = GoldGlance, fontSize = 9.sp, fontWeight = FontWeight.Bold))
                if (roundInfo != null) Text("  •  $roundInfo", style = TextStyle(color = GoldBorder, fontSize = 9.sp))
                Spacer(modifier = GlanceModifier.width(6.dp))
                Box(modifier = GlanceModifier.defaultWeight().height(if (showLogo) 1.dp else 0.dp).background(GoldBorder)) {}
                Spacer(modifier = GlanceModifier.width(8.dp))
                Image(provider = ImageProvider(R.drawable.ic_refresh), contentDescription = "refresh",
                    modifier = GlanceModifier.width(14.dp).height(14.dp).clickable(onClick = actionRunCallback<RefreshAction>()))
            }

            Spacer(modifier = GlanceModifier.height(8.dp))

            // Linia 1: Logo + Drużyny
            Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                if (showLogo) {
                    val customLogoPath = MatchPreferences.getCustomLogoUri(context, widgetTeamId(context))
                    val logoProvider = customLogoPath?.let {
                        try { android.graphics.BitmapFactory.decodeFile(it)?.let { bm -> ImageProvider(bm) } }
                        catch (e: Exception) { null }
                    } ?: ImageProvider(R.drawable.matchly_logo)
                    Image(provider = logoProvider, contentDescription = "logo",
                        modifier = GlanceModifier.width(logoWidth).height(logoWidth))
                    if (!info.isHome) {
                        Spacer(modifier = GlanceModifier.width(4.dp))
                        Text("|", style = TextStyle(color = SeparatorColor, fontSize = 18.sp))
                    }
                    Spacer(modifier = GlanceModifier.width(logoGap))
                }
                Column(modifier = GlanceModifier.defaultWeight()) {
                    TeamsRow(context, info, 14.sp, 13.sp, 12.sp)
                    Spacer(modifier = GlanceModifier.height(3.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        MatchStatusText(match.status, match.utcDate, context, 11.sp, scoreSuffix(match))
                        if (showTv && match.status != MatchStatus.LIVE &&
                            match.status != MatchStatus.PAUSED && !isMatchLiveByTime(match.utcDate))
                            Text("  •  $tvChannel", style = TextStyle(color = GrayGlance, fontSize = 10.sp))
                    }
                }
            }
        }
        // Overlay — renderuje się NA WIERZCHU meczu (z-index)
        if (!MatchPreferences.isPremium(context)) {
            Box(
                modifier = GlanceModifier.fillMaxSize()
                    .background(ColorProvider(Color(0x80000000))), // 50% czarne
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("👑", style = TextStyle(fontSize = 24.sp))
                    Spacer(modifier = GlanceModifier.height(4.dp))
                    Text(str(context, "Widget Premium", "Premium Widget"),
                        style = TextStyle(color = GoldGlance, fontSize = 13.sp,
                            fontWeight = FontWeight.Bold))
                    Text(str(context, "Odblokuj dostęp", "Unlock access"),
                        style = TextStyle(color = WhiteGlance, fontSize = 10.sp))
                }
            }
        }
    }
}

// Współdzielony komponent rzędu drużyn
@Composable
private fun TeamsRow(
    context: Context,
    info: MatchTeamInfo,
    mySize: androidx.compose.ui.unit.TextUnit,
    rivalSize: androidx.compose.ui.unit.TextUnit,
    sepSize: androidx.compose.ui.unit.TextUnit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (info.isHome) {
            Image(provider = ImageProvider(R.drawable.ic_favorite_border), contentDescription = "fav",
                modifier = GlanceModifier.width(11.dp).height(11.dp))
            Spacer(modifier = GlanceModifier.width(3.dp))
            Text(info.myName, style = TextStyle(color = WhiteGlance, fontSize = mySize))
            Text("  -  ", style = TextStyle(color = GrayGlance, fontSize = sepSize))
            Text(info.rivalName, style = TextStyle(color = WhiteGlance, fontSize = rivalSize))
        } else {
            Text(info.rivalName, style = TextStyle(color = WhiteGlance, fontSize = rivalSize))
            Text("  -  ", style = TextStyle(color = GrayGlance, fontSize = sepSize))
            Image(provider = ImageProvider(R.drawable.ic_favorite_border), contentDescription = "fav",
                modifier = GlanceModifier.width(11.dp).height(11.dp))
            Spacer(modifier = GlanceModifier.width(3.dp))
            Text(info.myName, style = TextStyle(color = WhiteGlance, fontSize = mySize))

            if (!info.isTournament) {
                Spacer(modifier = GlanceModifier.width(3.dp))
                Image(provider = ImageProvider(getAwayIconRes(context)), contentDescription = "away",
                    modifier = GlanceModifier.width(11.dp).height(11.dp))
            }
        }
    }
}

private fun scoreSuffix(match: com.nextmatchwidget.app.model.Match): String =
    if (match.homeScore != null && match.awayScore != null) " ${match.homeScore}:${match.awayScore}" else ""

// Status meczu z tłumaczeniem PL/EN
@Composable
private fun MatchStatusText(
    status: MatchStatus,
    utcDate: String,
    context: Context,
    fontSize: androidx.compose.ui.unit.TextUnit,
    score: String = ""
) {
    val en = isEn(context)
    when {
        status == MatchStatus.PAUSED ->
            Text(if (en) "⏸ HALF TIME" else "⏸ PRZERWA",
                style = TextStyle(color = OrangeGlance, fontSize = fontSize, fontWeight = FontWeight.Bold))
        status == MatchStatus.FINISHED ->
            Text((if (en) "⚫ FINISHED" else "⚫ ZAKONCZONY") + score,
                style = TextStyle(color = FinishedGray, fontSize = fontSize))
        status == MatchStatus.LIVE || (status == MatchStatus.SCHEDULED && isMatchLiveByTime(utcDate)) ->
            Text("🟢 LIVE$score",
                style = TextStyle(color = GreenGlance, fontSize = fontSize, fontWeight = FontWeight.Bold))
        status == MatchStatus.POSTPONED ->
            Text(if (en) "⚠️ POSTPONED" else "⚠️ PRZELOZONY",
                style = TextStyle(color = OrangeGlance, fontSize = fontSize))
        status == MatchStatus.SUSPENDED ->
            Text(if (en) "🔴 SUSPENDED" else "🔴 WSTRZYMANY",
                style = TextStyle(color = ColorProvider(Color(0xFFFF4444)), fontSize = fontSize))
        status == MatchStatus.CANCELLED ->
            Text(if (en) "❌ CANCELLED" else "❌ ODWOLANY",
                style = TextStyle(color = FinishedGray, fontSize = fontSize))
        else -> {
            val (dateText, timeText, isToday) = formatSmartDate(utcDate, context)
            Text(dateText, style = TextStyle(color = if (isToday) GoldGlance else WhiteGlance, fontSize = fontSize))
            Text("  •  ${formatTime(context, timeText)}", style = TextStyle(color = GrayGlance, fontSize = fontSize))
        }
    }
}

@Composable
private fun MatchStatusTextShort(
    status: MatchStatus,
    utcDate: String,
    context: Context,
    score: String = ""
) {
    val en = isEn(context)
    when {
        status == MatchStatus.PAUSED ->
            Text(if (en) "⏸ HALF TIME" else "⏸ PRZERWA",
                style = TextStyle(color = OrangeGlance, fontSize = 10.sp, fontWeight = FontWeight.Bold))
        status == MatchStatus.FINISHED ->
            Text((if (en) "⚫ FINISHED" else "⚫ ZAKONCZONY") + score,
                style = TextStyle(color = FinishedGray, fontSize = 10.sp))
        status == MatchStatus.LIVE || (status == MatchStatus.SCHEDULED && isMatchLiveByTime(utcDate)) ->
            Text("🟢 LIVE$score",
                style = TextStyle(color = GreenGlance, fontSize = 10.sp, fontWeight = FontWeight.Bold))
        status == MatchStatus.POSTPONED ->
            Text(if (en) "⚠️ POSTPONED" else "⚠️ PRZELOZONY",
                style = TextStyle(color = OrangeGlance, fontSize = 10.sp))
        status == MatchStatus.SUSPENDED ->
            Text(if (en) "🔴 SUSPENDED" else "🔴 WSTRZYMANY",
                style = TextStyle(color = ColorProvider(Color(0xFFFF4444)), fontSize = 10.sp))
        status == MatchStatus.CANCELLED ->
            Text(if (en) "❌ CANCELLED" else "❌ ODWOLANY",
                style = TextStyle(color = FinishedGray, fontSize = 10.sp))
        else -> {
            // Skrócona data: "pon. 15 cze • 18:00"
            val (dateText, timeText, isToday) = formatSmartDate(utcDate, context)
            val shortDate = when (dateText) {
                "dziś", "today" -> if (en) "today" else "dziś"
                "jutro", "tomorrow" -> if (en) "tmrw" else "jutro"
                else -> {
                    // Skróć "poniedziałek, 15 cze" → "pon, 15 cze"
                    try {
                        val parser = SimpleDateFormat(
                            "yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.getDefault())
                        parser.timeZone = TimeZone.getTimeZone("UTC")
                        val date = parser.parse(utcDate)
                        val locale = if (en) Locale.ENGLISH else Locale("pl", "PL")
                        val fmt = SimpleDateFormat("EEE, d MMM", locale) // EEE = skrócony dzień "pon." / "Mon"
                        fmt.timeZone = TimeZone.getDefault()
                        val formatted = if (date != null) fmt.format(date) else dateText
                        formatted
                    } catch (e: Exception) { dateText }
                }
            }
            val formattedTime = formatTime(context, timeText)
            Text("$shortDate • $formattedTime",
                style = TextStyle(color = GrayGlance, fontSize = 10.sp))
        }
    }
}

// Refresh — czyści cache i aktualizuje wszystkie 3 widgety
class RefreshAction : ActionCallback {
    override suspend fun onAction(
        context: Context, glanceId: GlanceId, parameters: ActionParameters
    ) {
        val isPremium = MatchPreferences.isPremium(context)
        val prefs = context.getSharedPreferences("widget_refresh", Context.MODE_PRIVATE)
        val lastRefresh = prefs.getLong("last_refresh_${glanceId.hashCode()}", 0L)
        val now = System.currentTimeMillis()

        // Free: min 10 minut między odświeżeniami
        // Premium: bez limitu
        val cooldownMs = if (isPremium) 0L else 10 * 60 * 1000L
        val timeSinceLast = now - lastRefresh

        if (!isPremium && timeSinceLast < cooldownMs) {
            // Za szybko — pokaż info w widgecie zamiast odpytywać API
            val minutesLeft = ((cooldownMs - timeSinceLast) / 60000) + 1
            MatchWidget().updateAll(context) // przerenderuj z flagą
            MatchWidgetSmall().updateAll(context)
            // Zapisz flagę "throttled" z czasem
            prefs.edit()
                .putLong("throttled_until", now + cooldownMs - timeSinceLast)
                .apply()
            return
        }

        // OK — odśwież normalnie
        prefs.edit()
            .putLong("last_refresh_${glanceId.hashCode()}", now)
            .remove("throttled_until")
            .apply()

        MatchRepository.requestRefresh(context)
        refreshAllMatchWidgets(context)
    }
}

@Composable
private fun InfoMessage(icon: String, message: String) {
    Row(modifier = GlanceModifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
        //Text(icon, style = TextStyle(fontSize = 18.sp))
        //Spacer(modifier = GlanceModifier.width(8.dp))
        Text(message, style = TextStyle(color = GrayGlance, fontSize = 12.sp),
            modifier = GlanceModifier.defaultWeight())
        Image(provider = ImageProvider(R.drawable.ic_refresh), contentDescription = "refresh",
            modifier = GlanceModifier.width(16.dp).height(16.dp).clickable(onClick = actionRunCallback<RefreshAction>()))
    }
}

// formatSmartDate z obsługą strefy czasowej telefonu i języka
fun formatSmartDate(utcDate: String, context: Context? = null): Triple<String, String, Boolean> {
    return try {
        val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.getDefault())
        parser.timeZone = TimeZone.getTimeZone("UTC")
        val date = parser.parse(utcDate) ?: return Triple(utcDate, "", false)
        val userTz = TimeZone.getDefault() // Strefa telefonu — zawsze lokalna
        val now = Calendar.getInstance(userTz)
        val matchCal = Calendar.getInstance(userTz)
        matchCal.time = date
        val timeFormatter = SimpleDateFormat("HH:mm", Locale.getDefault())
        timeFormatter.timeZone = userTz
        val time = timeFormatter.format(date)
        val en = context?.let { MatchPreferences.appLanguage(it) == "en" } ?: false
        val locale = if (en) Locale.ENGLISH else Locale("pl", "PL")
        // EEEE = pełna nazwa dnia: "sobota" / "Saturday"
        val dateFormatter = SimpleDateFormat("EEEE, d MMMM", locale)
        dateFormatter.timeZone = userTz
        when {
            now.get(Calendar.DAY_OF_YEAR) == matchCal.get(Calendar.DAY_OF_YEAR) &&
                    now.get(Calendar.YEAR) == matchCal.get(Calendar.YEAR) ->
                Triple(if (en) "today" else "dziś", time, true)
            matchCal.get(Calendar.DAY_OF_YEAR) == now.get(Calendar.DAY_OF_YEAR) + 1 &&
                    now.get(Calendar.YEAR) == matchCal.get(Calendar.YEAR) ->
                Triple(if (en) "tomorrow" else "jutro", time, true)
            else -> Triple(dateFormatter.format(date), time, false)
        }
    } catch (e: Exception) { Triple(utcDate, "", false) }
}

fun formatMatchDate(utcDate: String): String {
    return try {
        val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.getDefault())
        parser.timeZone = TimeZone.getTimeZone("UTC")
        val date = parser.parse(utcDate) ?: return utcDate
        val formatter = SimpleDateFormat("EEEE, d MMM • HH:mm", Locale.getDefault())
        formatter.timeZone = TimeZone.getDefault()
        formatter.format(date)
    } catch (e: Exception) { utcDate }
}

fun isMatchLiveByTime(utcDate: String): Boolean {
    return try {
        val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.getDefault())
        parser.timeZone = TimeZone.getTimeZone("UTC")
        val matchTime = parser.parse(utcDate)?.time ?: return false
        (System.currentTimeMillis() - matchTime) / 60000 in 0..105
    } catch (e: Exception) { false }
}