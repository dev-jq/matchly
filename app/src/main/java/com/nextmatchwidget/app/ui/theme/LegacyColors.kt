package com.nextmatchwidget.app.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Obecna paleta aplikacji (przed redesignem). Nie dotyczy widgetów — widgety mają własne kolory w widget/MatchWidget.kt.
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
