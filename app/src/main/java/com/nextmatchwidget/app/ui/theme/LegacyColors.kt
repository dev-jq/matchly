package com.nextmatchwidget.app.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor

// Nazwy kolorów sprzed redesignu, zmapowane na tokeny MatchlyColors.
// Dzięki temu nieprzeprojektowane jeszcze ekrany od razu dostają nową paletę.
// Ekrany przeprojektowane w kolejnych etapach używają bezpośrednio MatchlyColors —
// te aliasy znikną, gdy ostatni ekran zostanie przeniesiony.
// Nie dotyczy widgetów — widgety mają własne kolory w widget/MatchWidget.kt.
val NavyDark = MatchlyColors.Background
val NavyMid = MatchlyColors.BackgroundRaised
val NavyLight = MatchlyColors.BackgroundRaised
val NavyCard = MatchlyColors.Surface
val NavyBorder = MatchlyColors.Border
val Gold = MatchlyColors.Gold
val GoldLight = MatchlyColors.Gold
val GoldDark = MatchlyColors.GoldPressed
val GoldMuted = Color(0xFF8C7340)
val TextWhite = MatchlyColors.TextPrimary
val TextGray = MatchlyColors.TextSecondary
val TextLight = Color(0xFFC3C9D6)

// Bez ciężkich gradientów: linie dzielące jako subtelny akcent, tła jednolite.
val GoldGradient: Brush = Brush.horizontalGradient(listOf(
    Color.Transparent, MatchlyColors.Gold.copy(alpha = 0.35f), Color.Transparent
))
val GoldGradientLeft: Brush = Brush.horizontalGradient(listOf(
    MatchlyColors.Gold.copy(alpha = 0.6f), Color.Transparent
))
val CardGradient: Brush = SolidColor(MatchlyColors.Surface)
val BgGradient: Brush = SolidColor(MatchlyColors.Background)
