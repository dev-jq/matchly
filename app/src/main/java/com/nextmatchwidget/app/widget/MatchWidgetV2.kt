package com.nextmatchwidget.app.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.clickable
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.layout.*
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.nextmatchwidget.app.R
import com.nextmatchwidget.app.api.translateCompetition
import com.nextmatchwidget.app.api.translateStage
import com.nextmatchwidget.app.data.MatchPreferences
import com.nextmatchwidget.app.data.loadTeamId
import com.nextmatchwidget.app.model.Match
import com.nextmatchwidget.app.model.MatchStatus
import com.nextmatchwidget.app.model.getPolishTvChannel
import com.nextmatchwidget.app.repository.MatchResult
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

// ═══════════════════════════════════════════════════════════════
// Widgety — szablon V2 (wybierany w Ustawieniach; domyślny pozostaje Klasyczny).
// Te same dane, tło, przezroczystość, logo i ikona wyjazdu co w szablonie klasycznym.
// ═══════════════════════════════════════════════════════════════

private val V2Gold = ColorProvider(Color(0xFFD9B65D))
private val V2Text = ColorProvider(Color(0xFFF4F5F8))
private val V2TextSecondary = ColorProvider(Color(0xFF929CB0))
private val V2DividerColor = ColorProvider(Color(0xFF28334A))
private val V2OnGold = ColorProvider(Color(0xFF0B1020))
private val V2Live = ColorProvider(Color(0xFF4CC38A))

/** Rozgrywki + kolejka/etap, np. „PRIMERA DIVISION” i „17. kolejka”. */
private fun competitionLabels(context: Context, match: Match): Pair<String, String?> {
    val lang = MatchPreferences.appLanguage(context)
    val competition = (translateCompetition(match.competition, lang) ?: match.competition).uppercase()
    val round = when {
        match.stage != null && match.stage != "REGULAR_SEASON" -> translateStage(match.stage, lang)
        match.matchday != null -> if (lang == "en") "Matchday ${match.matchday}" else "${match.matchday}. kolejka"
        else -> null
    }
    return competition to round
}

private fun teamLogo(context: Context): ImageProvider {
    val customLogoPath = MatchPreferences.getCustomLogoUri(context, loadTeamId(context))
    return customLogoPath?.let {
        try { android.graphics.BitmapFactory.decodeFile(it)?.let { bm -> ImageProvider(bm) } } catch (e: Exception) { null }
    } ?: ImageProvider(R.drawable.matchly_logo)
}

private fun isLiveNow(match: Match) =
    match.status == MatchStatus.LIVE || (match.status == MatchStatus.SCHEDULED && isMatchLiveByTime(match.utcDate))

private fun scoreText(match: Match): String =
    if (match.homeScore != null && match.awayScore != null) " ${match.homeScore}:${match.awayScore}" else ""

/** Krótka data dla 2×1: „dziś”, „jutro”, „sob., 19 gru”. */
private fun shortDate(context: Context, utcDate: String): String {
    val en = isEn(context)
    val (dateText, _, _) = formatSmartDate(utcDate, context)
    return when (dateText) {
        "dziś", "today", "jutro", "tomorrow" -> dateText
        else -> try {
            val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
            val date = parser.parse(utcDate) ?: return dateText
            SimpleDateFormat("EEE, d MMM", if (en) Locale.ENGLISH else Locale("pl", "PL"))
                .apply { timeZone = TimeZone.getDefault() }.format(date)
        } catch (e: Exception) { dateText }
    }
}

// ── Elementy wspólne V2 ───────────────────────────────────────

@Composable
private fun V2Icon(res: Int, size: Int, tint: ColorProvider) {
    Image(provider = ImageProvider(res), contentDescription = null,
        modifier = GlanceModifier.width(size.dp).height(size.dp), colorFilter = ColorFilter.tint(tint))
}

@Composable
private fun V2Refresh(size: Int) {
    Image(provider = ImageProvider(R.drawable.ic_refresh), contentDescription = "refresh",
        modifier = GlanceModifier.width(size.dp).height(size.dp).clickable(onClick = actionRunCallback<RefreshAction>()),
        colorFilter = ColorFilter.tint(V2TextSecondary))
}

@Composable
private fun V2Divider() {
    Box(modifier = GlanceModifier.fillMaxWidth().height(1.dp).background(V2DividerColor)) {}
}

/** Nagłówek: ROZGRYWKI • kolejka ............ odśwież */
@Composable
private fun V2Header(context: Context, match: Match, fontSize: TextUnit, refreshSize: Int) {
    val (competition, round) = competitionLabels(context, match)
    Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(competition, maxLines = 1,
            style = TextStyle(color = V2Gold, fontSize = fontSize, fontWeight = FontWeight.Bold))
        if (round != null) {
            Text("  •  $round", maxLines = 1, style = TextStyle(color = V2TextSecondary, fontSize = fontSize))
        }
        Spacer(modifier = GlanceModifier.defaultWeight())
        V2Refresh(refreshSize)
    }
}

/** ♡ Moja drużyna – Rywal (gospodarz zawsze pierwszy, moja drużyna pogrubiona). */
@Composable
private fun V2Teams(context: Context, info: MatchTeamInfo, fontSize: TextUnit) {
    val my = TextStyle(color = V2Text, fontSize = fontSize, fontWeight = FontWeight.Bold)
    val rival = TextStyle(color = V2Text, fontSize = fontSize)
    val sep = TextStyle(color = V2TextSecondary, fontSize = fontSize)
    Row(verticalAlignment = Alignment.CenterVertically) {
        V2Icon(R.drawable.ic_favorite_border, 13, V2Gold)
        Spacer(modifier = GlanceModifier.width(5.dp))
        if (info.isHome) {
            Text(info.myName, maxLines = 1, style = my)
            Text("  –  ", style = sep)
            Text(info.rivalName, maxLines = 1, style = rival)
        } else {
            Text(info.rivalName, maxLines = 1, style = rival)
            Text("  –  ", style = sep)
            Text(info.myName, maxLines = 1, style = my)
            if (!info.isTournament) {
                Spacer(modifier = GlanceModifier.width(4.dp))
                V2Icon(getAwayIconRes(context), 12, V2TextSecondary)
            }
        }
    }
}

/** Złota pigułka z ikoną zegara i godziną. */
@Composable
private fun V2TimePill(context: Context, time: String, fontSize: TextUnit) {
    Row(
        modifier = GlanceModifier.background(ImageProvider(R.drawable.widget_v2_pill_gold))
            .padding(horizontal = 9.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        V2Icon(R.drawable.ic_ms_schedule, 12, V2OnGold)
        Spacer(modifier = GlanceModifier.width(4.dp))
        Text(formatTime(context, time), style = TextStyle(color = V2OnGold, fontSize = fontSize, fontWeight = FontWeight.Bold))
    }
}

@Composable
private fun V2StatusPill(text: String, live: Boolean, fontSize: TextUnit) {
    Box(
        modifier = GlanceModifier.background(ImageProvider(if (live) R.drawable.widget_v2_pill_live else R.drawable.widget_v2_pill_muted))
            .padding(horizontal = 9.dp, vertical = 3.dp)
    ) {
        Text(text, style = TextStyle(color = if (live) V2OnGold else V2Text, fontSize = fontSize, fontWeight = FontWeight.Bold))
    }
}

/** Wiersz terminu: 📅 data | (godzina) — albo status meczu. */
@Composable
private fun V2When(context: Context, match: Match, fontSize: TextUnit, short: Boolean, showTv: Boolean = false) {
    val en = isEn(context)
    Row(verticalAlignment = Alignment.CenterVertically) {
        when {
            match.status == MatchStatus.PAUSED ->
                V2StatusPill((if (en) "HALF TIME" else "PRZERWA") + scoreText(match), live = false, fontSize = fontSize)
            isLiveNow(match) ->
                V2StatusPill((if (en) "LIVE" else "NA ŻYWO") + scoreText(match), live = true, fontSize = fontSize)
            match.status == MatchStatus.FINISHED ->
                V2StatusPill((if (en) "FULL TIME" else "KONIEC") + scoreText(match), live = false, fontSize = fontSize)
            match.status == MatchStatus.POSTPONED ->
                V2StatusPill(if (en) "POSTPONED" else "PRZEŁOŻONY", live = false, fontSize = fontSize)
            match.status == MatchStatus.SUSPENDED ->
                V2StatusPill(if (en) "SUSPENDED" else "WSTRZYMANY", live = false, fontSize = fontSize)
            match.status == MatchStatus.CANCELLED ->
                V2StatusPill(if (en) "CANCELLED" else "ODWOŁANY", live = false, fontSize = fontSize)
            else -> {
                val (dateText, timeText, isToday) = formatSmartDate(match.utcDate, context)
                V2Icon(R.drawable.ic_ms_calendar_month, 13, V2TextSecondary)
                Spacer(modifier = GlanceModifier.width(5.dp))
                Text(if (short) shortDate(context, match.utcDate) else dateText, maxLines = 1,
                    style = TextStyle(color = if (isToday) V2Gold else V2Text, fontSize = fontSize))
                Spacer(modifier = GlanceModifier.width(8.dp))
                Text("|", style = TextStyle(color = V2TextSecondary, fontSize = fontSize))
                Spacer(modifier = GlanceModifier.width(8.dp))
                V2TimePill(context, timeText, fontSize)
                if (showTv) {
                    Spacer(modifier = GlanceModifier.width(8.dp))
                    Text(getPolishTvChannel(match.competition), maxLines = 1,
                        style = TextStyle(color = V2TextSecondary, fontSize = fontSize))
                }
            }
        }
    }
}

/** Komunikat bez meczu (brak drużyny, brak meczów, offline). */
@Composable
private fun V2Message(context: Context, result: MatchResult, fontSize: TextUnit) {
    val msg = when (result) {
        is MatchResult.NoTeamSelected -> str(context, "Ustaw drużynę w aplikacji", "Set team in app")
        is MatchResult.NoInternet -> str(context, "Brak połączenia", "No connection")
        is MatchResult.Error -> when {
            result.message.startsWith("THROTTLED:") -> {
                val minutes = result.message.substringAfter("THROTTLED:")
                str(context, "Odśwież za $minutes min", "Refresh in $minutes min")
            }
            result.message == "NO_MATCHES" -> str(context, "Brak nadchodzących meczów", "No upcoming matches")
            else -> str(context, "Brak danych", "No data")
        }
        else -> str(context, "Brak danych", "No data")
    }
    Row(modifier = GlanceModifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
        V2Icon(R.drawable.ic_ms_calendar_month, 16, V2Gold)
        Spacer(modifier = GlanceModifier.width(8.dp))
        Text(msg, maxLines = 2, style = TextStyle(color = V2TextSecondary, fontSize = fontSize),
            modifier = GlanceModifier.defaultWeight())
        V2Refresh(16)
    }
}

private fun matchOf(result: MatchResult): Match? = when (result) {
    is MatchResult.Success -> result.match
    is MatchResult.NoInternet -> result.cachedMatch
    else -> null
}

// ═══ 4×1 V2 ══════════════════════════════════════════════════

@Composable
internal fun Widget4x1V2(context: Context, result: MatchResult) {
    Box(
        modifier = GlanceModifier.fillMaxSize().background(widgetBg(context)).cornerRadius(18.dp)
            .padding(horizontal = 14.dp, vertical = 7.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        val match = matchOf(result)
        if (match == null) { V2Message(context, result, 12.sp); return@Box }
        val info = getMatchTeamInfo(context, match.homeTeam, match.awayTeam, match.competition)
        val showLogo = MatchPreferences.showLogo(context)
        Column(modifier = GlanceModifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
            V2Header(context, match, 10.sp, 15)
            Spacer(modifier = GlanceModifier.height(4.dp))
            V2Divider()
            Spacer(modifier = GlanceModifier.height(5.dp))
            Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                if (showLogo) {
                    Image(provider = teamLogo(context), contentDescription = "logo",
                        modifier = GlanceModifier.width(38.dp).height(38.dp))
                    Spacer(modifier = GlanceModifier.width(10.dp))
                }
                Column(modifier = GlanceModifier.defaultWeight()) {
                    V2Teams(context, info, 14.sp)
                    Spacer(modifier = GlanceModifier.height(4.dp))
                    V2When(context, match, 12.sp, short = false)
                }
            }
        }
    }
}

// ═══ 2×1 V2 ══════════════════════════════════════════════════

@Composable
internal fun Widget2x1V2(context: Context, result: MatchResult) {
    Box(
        modifier = GlanceModifier.fillMaxSize().background(widgetBg(context)).cornerRadius(16.dp)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        val match = matchOf(result)
        if (match == null) { V2Message(context, result, 11.sp); return@Box }
        val info = getMatchTeamInfo(context, match.homeTeam, match.awayTeam, match.competition)
        Column(modifier = GlanceModifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
            Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                V2Icon(R.drawable.ic_favorite_border, 12, V2Gold)
                Spacer(modifier = GlanceModifier.width(4.dp))
                Text(info.myName, maxLines = 1, modifier = GlanceModifier.defaultWeight(),
                    style = TextStyle(color = V2Text, fontSize = 14.sp, fontWeight = FontWeight.Bold))
                V2Refresh(13)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("vs  ", style = TextStyle(color = V2TextSecondary, fontSize = 11.sp))
                Text(info.rivalName, maxLines = 1, style = TextStyle(color = V2Text, fontSize = 12.sp))
                if (!info.isHome && !info.isTournament) {
                    Spacer(modifier = GlanceModifier.width(4.dp))
                    V2Icon(getAwayIconRes(context), 11, V2TextSecondary)
                }
            }
            Spacer(modifier = GlanceModifier.height(4.dp))
            when {
                match.status == MatchStatus.SCHEDULED && !isLiveNow(match) || match.status == MatchStatus.UNKNOWN -> {
                    val (_, timeText, isToday) = formatSmartDate(match.utcDate, context)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(shortDate(context, match.utcDate), maxLines = 1,
                            style = TextStyle(color = if (isToday) V2Gold else V2TextSecondary, fontSize = 10.sp))
                        Spacer(modifier = GlanceModifier.width(6.dp))
                        V2TimePill(context, timeText, 10.sp)
                    }
                }
                else -> V2When(context, match, 10.sp, short = true)
            }
        }
    }
}

// ═══ 4×2 V2 (Premium) ═════════════════════════════════════════

@Composable
internal fun Widget4x2V2(context: Context, result: MatchResult) {
    Box(
        modifier = GlanceModifier.fillMaxSize().background(widgetBg(context)).cornerRadius(20.dp)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.TopStart
    ) {
        val match = matchOf(result)
        if (match == null) {
            V2Message(context, result, 12.sp)
        } else {
            val info = getMatchTeamInfo(context, match.homeTeam, match.awayTeam, match.competition)
            val showLogo = MatchPreferences.showLogo(context)
            val showTv = MatchPreferences.showTvChannel(context)
            Column(modifier = GlanceModifier.fillMaxSize()) {
                V2Header(context, match, 11.sp, 16)
                Spacer(modifier = GlanceModifier.height(6.dp))
                V2Divider()
                Spacer(modifier = GlanceModifier.defaultWeight())
                Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    if (showLogo) {
                        Image(provider = teamLogo(context), contentDescription = "logo",
                            modifier = GlanceModifier.width(56.dp).height(56.dp))
                        Spacer(modifier = GlanceModifier.width(14.dp))
                    }
                    Column(modifier = GlanceModifier.defaultWeight()) {
                        V2Teams(context, info, 16.sp)
                        Spacer(modifier = GlanceModifier.height(8.dp))
                        V2When(context, match, 13.sp, short = false, showTv = showTv)
                    }
                }
                Spacer(modifier = GlanceModifier.defaultWeight())
            }
        }
        // Jak w szablonie klasycznym: 4×2 to widget Premium
        if (!MatchPreferences.isPremium(context)) {
            Box(modifier = GlanceModifier.fillMaxSize().background(ColorProvider(Color(0x99000000))),
                contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    V2Icon(R.drawable.ic_ms_workspace_premium, 24, V2Gold)
                    Spacer(modifier = GlanceModifier.height(4.dp))
                    Text(str(context, "Widget Premium", "Premium Widget"),
                        style = TextStyle(color = V2Gold, fontSize = 13.sp, fontWeight = FontWeight.Bold))
                }
            }
        }
    }
}
