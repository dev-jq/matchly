package com.nextmatchwidget.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nextmatchwidget.app.R

// ═══════════════════════════════════════════════════════════════
// Matchly Design System — tokeny aplikacji.
// DOTYCZY WYŁĄCZNIE APLIKACJI. Widgety mają własne, zamrożone style
// w widget/MatchWidget.kt i nie mogą korzystać z tych tokenów.
// ═══════════════════════════════════════════════════════════════

object MatchlyColors {
    val Background = Color(0xFF0B1020)
    val BackgroundRaised = Color(0xFF10172A)   // pasek nawigacji, nagłówki
    val Surface = Color(0xFF151E32)            // karty
    val SurfaceHigh = Color(0xFF1C2740)        // elementy na kartach, pola formularzy
    val Border = Color(0xFF28334A)
    val BorderStrong = Color(0xFF3A4660)

    val Gold = Color(0xFFD9B65D)               // akcent — używać oszczędnie
    val GoldPressed = Color(0xFFC4A04A)
    val GoldSoft = Color(0x1FD9B65D)           // 12% — tło zaznaczeń, odznak
    val OnGold = Color(0xFF0B1020)

    val TextPrimary = Color(0xFFF4F5F8)
    val TextSecondary = Color(0xFF929CB0)
    val TextTertiary = Color(0xFF6B7488)

    val Success = Color(0xFF4CC38A)
    val Live = Color(0xFF4CC38A)
    val Error = Color(0xFFE5675E)
    val Scrim = Color(0xCC060914)
}

object MatchlySpacing {
    val xxs = 4.dp
    val xs = 8.dp
    val s = 12.dp
    val m = 16.dp
    val l = 20.dp
    val xl = 24.dp
    val xxl = 32.dp
    val screenHorizontal = 20.dp
}

object MatchlyRadius {
    val s = 8.dp
    val m = 12.dp
    val l = 16.dp
    val xl = 20.dp
}

object MatchlySize {
    val buttonHeight = 52.dp
    val touchTarget = 48.dp
    val iconSmall = 18.dp
    val icon = 22.dp
    val iconContainer = 40.dp
    val borderWidth = 1.dp
}

val Manrope = FontFamily(
    Font(R.font.manrope_regular, FontWeight.Normal),
    Font(R.font.manrope_medium, FontWeight.Medium),
    Font(R.font.manrope_semibold, FontWeight.SemiBold),
    Font(R.font.manrope_bold, FontWeight.Bold),
    Font(R.font.manrope_extrabold, FontWeight.ExtraBold),
)

private fun style(size: Int, weight: FontWeight, line: Int, spacing: Double = 0.0) = TextStyle(
    fontFamily = Manrope,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = line.sp,
    letterSpacing = spacing.sp,
)

/** Skala typografii. Nazwy jak w Material 3, żeby komponenty M3 dziedziczyły font. */
val MatchlyTypography = Typography(
    displaySmall = style(32, FontWeight.ExtraBold, 40, -0.5),
    headlineMedium = style(26, FontWeight.Bold, 32, -0.3),
    headlineSmall = style(22, FontWeight.Bold, 28, -0.2),
    titleLarge = style(20, FontWeight.Bold, 26),
    titleMedium = style(16, FontWeight.SemiBold, 22),
    titleSmall = style(14, FontWeight.SemiBold, 20),
    bodyLarge = style(16, FontWeight.Normal, 24),
    bodyMedium = style(14, FontWeight.Normal, 20),
    bodySmall = style(12, FontWeight.Normal, 16),
    labelLarge = style(15, FontWeight.Bold, 20, 0.1),
    labelMedium = style(12, FontWeight.SemiBold, 16, 0.2),
    labelSmall = style(11, FontWeight.SemiBold, 14, 0.4),
)

private val MatchlyColorScheme = darkColorScheme(
    primary = MatchlyColors.Gold,
    onPrimary = MatchlyColors.OnGold,
    primaryContainer = MatchlyColors.GoldSoft,
    onPrimaryContainer = MatchlyColors.Gold,
    secondary = MatchlyColors.TextSecondary,
    onSecondary = MatchlyColors.Background,
    background = MatchlyColors.Background,
    onBackground = MatchlyColors.TextPrimary,
    surface = MatchlyColors.Surface,
    onSurface = MatchlyColors.TextPrimary,
    surfaceVariant = MatchlyColors.SurfaceHigh,
    onSurfaceVariant = MatchlyColors.TextSecondary,
    surfaceContainer = MatchlyColors.Surface,
    surfaceContainerHigh = MatchlyColors.SurfaceHigh,
    surfaceContainerHighest = MatchlyColors.SurfaceHigh,
    outline = MatchlyColors.Border,
    outlineVariant = MatchlyColors.Border,
    error = MatchlyColors.Error,
    onError = MatchlyColors.TextPrimary,
    scrim = MatchlyColors.Scrim,
)

private val MatchlyShapes = Shapes(
    extraSmall = RoundedCornerShape(MatchlyRadius.s),
    small = RoundedCornerShape(MatchlyRadius.m),
    medium = RoundedCornerShape(MatchlyRadius.l),
    large = RoundedCornerShape(MatchlyRadius.xl),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun MatchlyTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MatchlyColorScheme,
        typography = MatchlyTypography,
        shapes = MatchlyShapes,
        content = content
    )
}
