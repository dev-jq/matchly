package com.nextmatchwidget.app.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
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
// Widgety — szablon „Premium” (w kodzie: V2; wybierany w Ustawieniach, domyślny pozostaje Klasyczny).
// Układ responsywny: wymiary liczone z rzeczywistego rozmiaru widgetu (LocalSize + SizeMode.Exact),
// bez sztywnych wysokości kontenerów. Te same dane i ustawienia co szablon klasyczny.
// Glance ma tylko Normal / Medium / Bold — „SemiBold” z projektu = Medium.
// ═══════════════════════════════════════════════════════════════

private val V2Gold = ColorProvider(Color(0xFFD9B65D))
private val V2Text = ColorProvider(Color(0xFFF4F5F8))
private val V2TextSecondary = ColorProvider(Color(0xFF929CB0))
private val V2DividerColor = ColorProvider(Color(0xFF28334A))
private val V2OnGold = ColorProvider(Color(0xFF0B1020))

/** Wymiary jednego wariantu układu. */
private data class V2Dims(
    val padH: Dp,
    val padV: Dp,
    val showHeader: Boolean,
    val headerSp: Float,
    val refreshIcon: Dp,
    val refreshTouch: Dp,
    val sepGap: Dp,
    val logo: Dp,
    val logoGap: Dp,
    val teamsSp: Float,
    val dateSp: Float,
    val timeSp: Float,
    val icon: Dp,
    val pillHeight: Dp,
    val pillPadH: Dp,
    val teamsDateGap: Dp,
)

// Pełny wariant 4×1 (wartości z projektu), kompaktowy dla niższych widgetów i bez nagłówka dla bardzo niskich
private val Dims4x1 = V2Dims(12.dp, 10.dp, true, 11f, 16.dp, 32.dp, 6.dp, 44.dp, 10.dp, 14f, 12f, 13f, 12.dp, 24.dp, 8.dp, 4.dp)
private val Dims4x1Compact = V2Dims(12.dp, 6.dp, true, 10f, 14.dp, 28.dp, 4.dp, 36.dp, 8.dp, 13f, 11f, 12f, 12.dp, 20.dp, 7.dp, 3.dp)
private val Dims4x1Tiny = Dims4x1Compact.copy(showHeader = false, teamsSp = 12f)
private val Dims4x2 = V2Dims(16.dp, 12.dp, true, 12f, 18.dp, 36.dp, 8.dp, 56.dp, 14.dp, 16f, 13f, 14f, 14.dp, 28.dp, 10.dp, 8.dp)

/**
 * Wariant 4×1 z dostępnej wysokości. LocalSize to obszar widgetu po paddingu launchera.
 * Pełny układ potrzebuje ok. 100 dp (nagłówek + separator + herb 44 + padding 2×10), kompaktowy ok. 76 dp.
 */
private fun dims4x1(size: DpSize): V2Dims = when {
    size.height >= 100.dp -> Dims4x1
    size.height >= 76.dp -> Dims4x1Compact
    else -> Dims4x1Tiny
}

private fun fontScale(context: Context) = context.resources.configuration.fontScale

/** Przybliżona szerokość znaku czcionki systemowej. */
private fun charW(sp: Float, scale: Float, bold: Boolean) = sp * (if (bold) 0.60f else 0.54f) * scale

/** Ile znaków zmieści się w szerokości. */
private fun fitChars(width: Dp, sp: Float, scale: Float, bold: Boolean = false): Int =
    (width.value / charW(sp, scale, bold)).toInt().coerceAtLeast(3)

private fun textWidth(text: String, sp: Float, scale: Float, bold: Boolean = false): Dp =
    (text.length * charW(sp, scale, bold)).dp

private fun ellipsize(s: String, max: Int): String =
    if (s.length <= max) s else s.take((max - 1).coerceAtLeast(1)).trimEnd() + "…"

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

/** Krótka data: „dziś”, „jutro”, „sob., 19 gru”. */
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

// ── Elementy wspólne ──────────────────────────────────────────

@Composable
private fun V2Icon(res: Int, size: Dp, tint: ColorProvider) {
    Image(provider = ImageProvider(res), contentDescription = null,
        modifier = GlanceModifier.width(size).height(size), colorFilter = ColorFilter.tint(tint))
}

/** Odświeżanie: mała ikona, większy obszar dotyku. */
@Composable
private fun V2Refresh(icon: Dp, touch: Dp, touchHeight: Dp = touch) {
    Box(
        modifier = GlanceModifier.width(touch).height(touchHeight).clickable(onClick = actionRunCallback<RefreshAction>()),
        contentAlignment = Alignment.CenterEnd
    ) {
        Image(provider = ImageProvider(R.drawable.ic_refresh), contentDescription = "refresh",
            modifier = GlanceModifier.width(icon).height(icon), colorFilter = ColorFilter.tint(V2TextSecondary))
    }
}

@Composable
private fun V2Divider() {
    Box(modifier = GlanceModifier.fillMaxWidth().height(1.dp).background(V2DividerColor)) {}
}

/** Nagłówek: ROZGRYWKI • kolejka ............ odśwież */
@Composable
private fun V2Header(context: Context, match: Match, d: V2Dims, contentWidth: Dp) {
    val (competition, round) = competitionLabels(context, match)
    val scale = fontScale(context)
    val roundText = round?.let { "  •  $it" }
    val roundWidth = roundText?.let { textWidth(it, d.headerSp, scale) } ?: 0.dp
    val maxComp = fitChars(contentWidth - d.refreshTouch - roundWidth, d.headerSp, scale, bold = true)
    Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(ellipsize(competition, maxComp), maxLines = 1,
            style = TextStyle(color = V2Gold, fontSize = d.headerSp.sp, fontWeight = FontWeight.Medium))
        if (roundText != null) {
            Text(roundText, maxLines = 1, style = TextStyle(color = V2TextSecondary, fontSize = d.headerSp.sp))
        }
        Spacer(modifier = GlanceModifier.defaultWeight())
        V2Refresh(d.refreshIcon, d.refreshTouch, touchHeight = d.refreshIcon + 8.dp)
    }
}

/** ♡ gospodarz – gość; obserwowana drużyna pogrubiona, długie nazwy skracane (najpierw rywal). */
@Composable
private fun V2Teams(context: Context, info: MatchTeamInfo, sp: Float, iconSize: Dp, width: Dp) {
    val scale = fontScale(context)
    val awayIcon = !info.isHome && !info.isTournament
    val fixed = iconSize + 5.dp + textWidth("  –  ", sp, scale) + (if (awayIcon) iconSize + 4.dp else 0.dp)
    val total = fitChars(width - fixed, sp, scale, bold = true)
    var my = info.myName
    var rival = info.rivalName
    if (my.length + rival.length > total) {
        rival = ellipsize(rival, (total - my.length).coerceAtLeast(total / 2))
        my = ellipsize(my, (total - rival.length).coerceAtLeast(total / 2))
    }
    val myStyle = TextStyle(color = V2Text, fontSize = sp.sp, fontWeight = FontWeight.Bold)
    val rivalStyle = TextStyle(color = V2Text, fontSize = sp.sp)
    val sepStyle = TextStyle(color = V2TextSecondary, fontSize = sp.sp)
    Row(verticalAlignment = Alignment.CenterVertically) {
        V2Icon(R.drawable.ic_favorite_border, iconSize, V2Gold)
        Spacer(modifier = GlanceModifier.width(5.dp))
        if (info.isHome) {
            Text(my, maxLines = 1, style = myStyle)
            Text("  –  ", maxLines = 1, style = sepStyle)
            Text(rival, maxLines = 1, style = rivalStyle)
        } else {
            Text(rival, maxLines = 1, style = rivalStyle)
            Text("  –  ", maxLines = 1, style = sepStyle)
            Text(my, maxLines = 1, style = myStyle)
            if (awayIcon) {
                Spacer(modifier = GlanceModifier.width(4.dp))
                V2Icon(getAwayIconRes(context), iconSize, V2TextSecondary)
            }
        }
    }
}

/** Złota pigułka z zegarem i godziną (stała wysokość; zaokrąglenie 12 dp w drawable). */
@Composable
private fun V2TimePill(context: Context, time: String, d: V2Dims) {
    Row(
        modifier = GlanceModifier.height(d.pillHeight)
            .background(ImageProvider(R.drawable.widget_v2_pill_gold))
            .padding(horizontal = d.pillPadH),
        verticalAlignment = Alignment.CenterVertically
    ) {
        V2Icon(R.drawable.ic_ms_schedule, d.icon, V2OnGold)
        Spacer(modifier = GlanceModifier.width(4.dp))
        Text(formatTime(context, time), maxLines = 1,
            style = TextStyle(color = V2OnGold, fontSize = d.timeSp.sp, fontWeight = FontWeight.Bold))
    }
}

@Composable
private fun V2StatusPill(text: String, live: Boolean, d: V2Dims) {
    Row(
        modifier = GlanceModifier.height(d.pillHeight)
            .background(ImageProvider(if (live) R.drawable.widget_v2_pill_live else R.drawable.widget_v2_pill_muted))
            .padding(horizontal = d.pillPadH),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text, maxLines = 1, style = TextStyle(color = if (live) V2OnGold else V2Text,
            fontSize = d.dateSp.sp, fontWeight = FontWeight.Bold))
    }
}

/** Wiersz terminu: kalendarz + data, pigułka z godziną (albo status). Data skracana, gdy brak miejsca. */
@Composable
private fun V2When(context: Context, match: Match, d: V2Dims, width: Dp, showTv: Boolean = false) {
    val en = isEn(context)
    Row(verticalAlignment = Alignment.CenterVertically) {
        when {
            match.status == MatchStatus.PAUSED ->
                V2StatusPill((if (en) "HALF TIME" else "PRZERWA") + scoreText(match), live = false, d = d)
            isLiveNow(match) ->
                V2StatusPill((if (en) "LIVE" else "NA ŻYWO") + scoreText(match), live = true, d = d)
            match.status == MatchStatus.FINISHED ->
                V2StatusPill((if (en) "FULL TIME" else "KONIEC") + scoreText(match), live = false, d = d)
            match.status == MatchStatus.POSTPONED ->
                V2StatusPill(if (en) "POSTPONED" else "PRZEŁOŻONY", live = false, d = d)
            match.status == MatchStatus.SUSPENDED ->
                V2StatusPill(if (en) "SUSPENDED" else "WSTRZYMANY", live = false, d = d)
            match.status == MatchStatus.CANCELLED ->
                V2StatusPill(if (en) "CANCELLED" else "ODWOŁANY", live = false, d = d)
            else -> {
                val scale = fontScale(context)
                val (dateText, timeText, isToday) = formatSmartDate(match.utcDate, context)
                val time = formatTime(context, timeText)
                val pillWidth = d.icon + 4.dp + textWidth(time, d.timeSp, scale, bold = true) + d.pillPadH * 2
                val tv: String? = if (showTv) getPolishTvChannel(match.competition) else null
                val tvWidth = tv?.let { 10.dp + textWidth(it, d.dateSp, scale) } ?: 0.dp
                val baseNeeded = d.icon + 5.dp + 10.dp + pillWidth
                val fullFits = baseNeeded + textWidth(dateText, d.dateSp, scale) <= width
                val date = if (fullFits) dateText else shortDate(context, match.utcDate)
                val showTvNow = tv != null && baseNeeded + textWidth(date, d.dateSp, scale) + tvWidth <= width
                V2Icon(R.drawable.ic_ms_calendar_month, d.icon, V2TextSecondary)
                Spacer(modifier = GlanceModifier.width(5.dp))
                Text(date, maxLines = 1, style = TextStyle(color = if (isToday) V2Gold else V2Text, fontSize = d.dateSp.sp))
                Spacer(modifier = GlanceModifier.width(10.dp))
                V2TimePill(context, timeText, d)
                if (showTvNow) {
                    Spacer(modifier = GlanceModifier.width(10.dp))
                    Text(tv!!, maxLines = 1, style = TextStyle(color = V2TextSecondary, fontSize = d.dateSp.sp))
                }
            }
        }
    }
}

/** Komunikat bez meczu (brak drużyny, brak meczów, offline). */
@Composable
private fun V2Message(context: Context, result: MatchResult, d: V2Dims) {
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
    Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        V2Icon(R.drawable.ic_ms_calendar_month, 16.dp, V2Gold)
        Spacer(modifier = GlanceModifier.width(8.dp))
        Text(msg, maxLines = 2, style = TextStyle(color = V2TextSecondary, fontSize = d.dateSp.sp),
            modifier = GlanceModifier.defaultWeight())
        V2Refresh(d.refreshIcon, d.refreshTouch)
    }
}

private fun matchOf(result: MatchResult): Match? = when (result) {
    is MatchResult.Success -> result.match
    is MatchResult.NoInternet -> result.cachedMatch
    else -> null
}

/** Układ 4×1 / 4×2: nagłówek, separator, herb + drużyny + termin. Wysokość wynika z treści. */
@Composable
private fun V2MainLayout(context: Context, result: MatchResult, d: V2Dims, size: DpSize, corner: Dp, showTv: Boolean) {
    Box(
        modifier = GlanceModifier.fillMaxSize().background(widgetBg(context)).cornerRadius(corner)
            .padding(horizontal = d.padH, vertical = d.padV),
        contentAlignment = Alignment.CenterStart
    ) {
        val match = matchOf(result)
        if (match == null) {
            V2Message(context, result, d)
        } else {
            val info = getMatchTeamInfo(context, match.homeTeam, match.awayTeam, match.competition)
            val showLogo = MatchPreferences.showLogo(context)
            val contentWidth = size.width - d.padH * 2
            val textAreaWidth = contentWidth - (if (showLogo) d.logo + d.logoGap else 0.dp) -
                (if (d.showHeader) 0.dp else d.refreshTouch)

            Column(modifier = GlanceModifier.fillMaxWidth()) {
                if (d.showHeader) {
                    V2Header(context, match, d, contentWidth)
                    Spacer(modifier = GlanceModifier.height(d.sepGap))
                    V2Divider()
                    Spacer(modifier = GlanceModifier.height(d.sepGap))
                }
                Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    if (showLogo) {
                        Image(provider = teamLogo(context), contentDescription = "logo",
                            contentScale = ContentScale.Fit,
                            modifier = GlanceModifier.width(d.logo).height(d.logo))
                        Spacer(modifier = GlanceModifier.width(d.logoGap))
                    }
                    Column(modifier = GlanceModifier.defaultWeight()) {
                        V2Teams(context, info, d.teamsSp, d.icon, textAreaWidth)
                        Spacer(modifier = GlanceModifier.height(d.teamsDateGap))
                        V2When(context, match, d, textAreaWidth, showTv)
                    }
                    // Bez nagłówka odświeżanie trafia do wiersza treści
                    if (!d.showHeader) V2Refresh(d.refreshIcon, d.refreshTouch)
                }
            }
        }
    }
}

// ═══ 4×1 ═════════════════════════════════════════════════════

@Composable
internal fun Widget4x1V2(context: Context, result: MatchResult) {
    val size = LocalSize.current
    V2MainLayout(context, result, dims4x1(size), size, corner = 18.dp, showTv = false)
}

// ═══ 4×2 (widget Premium) ════════════════════════════════════

@Composable
internal fun Widget4x2V2(context: Context, result: MatchResult) {
    val size = LocalSize.current
    // 4×2 zwykle ma dużo wysokości; na niskich ekranach używa wymiarów 4×1
    val d = if (size.height >= 130.dp) Dims4x2 else dims4x1(size)
    Box(modifier = GlanceModifier.fillMaxSize()) {
        V2MainLayout(context, result, d, size, corner = 20.dp, showTv = MatchPreferences.showTvChannel(context))
        if (!MatchPreferences.isPremium(context)) {
            Box(modifier = GlanceModifier.fillMaxSize().cornerRadius(20.dp).background(ColorProvider(Color(0x99000000))),
                contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    V2Icon(R.drawable.ic_ms_workspace_premium, 24.dp, V2Gold)
                    Spacer(modifier = GlanceModifier.height(4.dp))
                    Text(str(context, "Widget Premium", "Premium Widget"),
                        style = TextStyle(color = V2Gold, fontSize = 13.sp, fontWeight = FontWeight.Bold))
                }
            }
        }
    }
}

// ═══ 2×1 ═════════════════════════════════════════════════════

@Composable
internal fun Widget2x1V2(context: Context, result: MatchResult) {
    val size = LocalSize.current
    val compact = size.height < 86.dp
    val d = if (compact) Dims4x1Compact.copy(padH = 10.dp, teamsSp = 12f, dateSp = 10f, timeSp = 11f, pillHeight = 18.dp, pillPadH = 6.dp, teamsDateGap = 2.dp)
            else Dims4x1Compact.copy(padV = 8.dp)
    val scale = fontScale(context)
    Box(
        modifier = GlanceModifier.fillMaxSize().background(widgetBg(context)).cornerRadius(16.dp)
            .padding(horizontal = d.padH, vertical = d.padV),
        contentAlignment = Alignment.CenterStart
    ) {
        val match = matchOf(result)
        if (match == null) {
            V2Message(context, result, d)
        } else {
            val info = getMatchTeamInfo(context, match.homeTeam, match.awayTeam, match.competition)
            val contentWidth = size.width - d.padH * 2
            val mySp = d.teamsSp + 1
            val rivalSp = d.teamsSp - 1
            Column(modifier = GlanceModifier.fillMaxWidth()) {
                Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    V2Icon(R.drawable.ic_favorite_border, d.icon, V2Gold)
                    Spacer(modifier = GlanceModifier.width(4.dp))
                    Text(ellipsize(info.myName, fitChars(contentWidth - d.icon - 4.dp - d.refreshTouch, mySp, scale, bold = true)),
                        maxLines = 1, modifier = GlanceModifier.defaultWeight(),
                        style = TextStyle(color = V2Text, fontSize = mySp.sp, fontWeight = FontWeight.Bold))
                    V2Refresh(d.refreshIcon - 2.dp, d.refreshTouch, touchHeight = d.refreshIcon + 6.dp)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("vs  ", maxLines = 1, style = TextStyle(color = V2TextSecondary, fontSize = d.dateSp.sp))
                    Text(ellipsize(info.rivalName, fitChars(contentWidth - 34.dp, rivalSp, scale)), maxLines = 1,
                        style = TextStyle(color = V2Text, fontSize = rivalSp.sp))
                    if (!info.isHome && !info.isTournament) {
                        Spacer(modifier = GlanceModifier.width(4.dp))
                        V2Icon(getAwayIconRes(context), d.icon - 1.dp, V2TextSecondary)
                    }
                }
                Spacer(modifier = GlanceModifier.height(d.teamsDateGap))
                if ((match.status == MatchStatus.SCHEDULED && !isLiveNow(match)) || match.status == MatchStatus.UNKNOWN) {
                    val (_, timeText, isToday) = formatSmartDate(match.utcDate, context)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(shortDate(context, match.utcDate), maxLines = 1,
                            style = TextStyle(color = if (isToday) V2Gold else V2TextSecondary, fontSize = d.dateSp.sp))
                        Spacer(modifier = GlanceModifier.width(6.dp))
                        V2TimePill(context, timeText, d)
                    }
                } else {
                    V2When(context, match, d, contentWidth)
                }
            }
        }
    }
}
