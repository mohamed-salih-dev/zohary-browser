package com.mohamed.salih.zoharybrowser.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mohamed.salih.zoharybrowser.R

/** One palette per theme. Every screen reads colours from here, never from a literal. */
data class Palette(
    val light: Boolean,
    val bg: Color,
    val bgDeep: Color,
    val panel: Color,
    val panelSoft: Color,
    val card: Color,
    val cardTop: Color,
    val cardBorder: Color,
    val purple: Color,
    val purpleLight: Color,
    val purpleDeep: Color,
    val cyan: Color,
    val mint: Color,
    val gold: Color,
    val green: Color,
    val red: Color,
    val text: Color,
    val textDim: Color,
    val textMuted: Color,
    val overlay: Color,
    val primaryGradient: Brush,
    val brandGradient: Brush,
    val progressGradient: Brush
)

val DarkPalette = Palette(
    light = false,
    bg = Color(0xFF05061A),
    bgDeep = Color(0xFF02041A),
    panel = Color(0xFF0B0D1C),
    panelSoft = Color(0xFF12142A),
    card = Color(0xFF141529),
    cardTop = Color(0xFF171A35),
    cardBorder = Color(0xFF252A4D),
    purple = Color(0xFF8B3DFF),
    purpleLight = Color(0xFFB06BFF),
    purpleDeep = Color(0xFF6A1FE0),
    cyan = Color(0xFF35D6F5),
    mint = Color(0xFF10E0B0),
    gold = Color(0xFFFFD43B),
    green = Color(0xFF22C55E),
    red = Color(0xFFF04438),
    text = Color(0xFFF5F6FF),
    textDim = Color(0xFFA7ADC9),
    textMuted = Color(0xFF767C9C),
    overlay = Color(0xCC0B0D1C),
    primaryGradient = Brush.horizontalGradient(listOf(Color(0xFF7A2BF5), Color(0xFFA855F7), Color(0xFFB06BFF))),
    brandGradient = Brush.linearGradient(listOf(Color(0xFFB14BFF), Color(0xFF8B3DFF), Color(0xFF4FD8FF))),
    progressGradient = Brush.horizontalGradient(listOf(Color(0xFFB06BFF), Color(0xFF8B3DFF)))
)

val LightPalette = Palette(
    light = true,
    bg = Color(0xFFF6F5FB),
    bgDeep = Color(0xFFFFFFFF),
    panel = Color(0xFFFFFFFF),
    panelSoft = Color(0xFFF1F0F8),
    card = Color(0xFFFFFFFF),
    cardTop = Color(0xFFF7F6FE),
    cardBorder = Color(0xFFE2DFF1),
    purple = Color(0xFF7A2BF5),
    purpleLight = Color(0xFF8B3DFF),
    purpleDeep = Color(0xFF5B14C9),
    cyan = Color(0xFF0E9CC0),
    mint = Color(0xFF0E9E77),
    gold = Color(0xFFB8860B),
    green = Color(0xFF12A150),
    red = Color(0xFFD92D20),
    text = Color(0xFF16162E),
    textDim = Color(0xFF585E7B),
    textMuted = Color(0xFF8A8FA8),
    overlay = Color(0xE6FFFFFF),
    primaryGradient = Brush.horizontalGradient(listOf(Color(0xFF6D28D9), Color(0xFF8B3DFF), Color(0xFF9F5BFF))),
    brandGradient = Brush.linearGradient(listOf(Color(0xFF9B3BFF), Color(0xFF7A2BF5), Color(0xFF2CB5D6))),
    progressGradient = Brush.horizontalGradient(listOf(Color(0xFF9F5BFF), Color(0xFF7A2BF5)))
)

val LocalPalette = staticCompositionLocalOf { DarkPalette }

/**
 * Same names as before, so every screen keeps using Zc.bg / Zc.card / Zc.text -
 * they now resolve to whichever palette is active instead of one fixed dark set.
 */
object Zc {
    val light: Boolean @Composable get() = LocalPalette.current.light
    val bg: Color @Composable get() = LocalPalette.current.bg
    val bgDeep: Color @Composable get() = LocalPalette.current.bgDeep
    val panel: Color @Composable get() = LocalPalette.current.panel
    val panelSoft: Color @Composable get() = LocalPalette.current.panelSoft
    val card: Color @Composable get() = LocalPalette.current.card
    val cardTop: Color @Composable get() = LocalPalette.current.cardTop
    val cardBorder: Color @Composable get() = LocalPalette.current.cardBorder
    val purple: Color @Composable get() = LocalPalette.current.purple
    val purpleLight: Color @Composable get() = LocalPalette.current.purpleLight
    val purpleDeep: Color @Composable get() = LocalPalette.current.purpleDeep
    val cyan: Color @Composable get() = LocalPalette.current.cyan
    val mint: Color @Composable get() = LocalPalette.current.mint
    val gold: Color @Composable get() = LocalPalette.current.gold
    val green: Color @Composable get() = LocalPalette.current.green
    val red: Color @Composable get() = LocalPalette.current.red
    val text: Color @Composable get() = LocalPalette.current.text
    val textDim: Color @Composable get() = LocalPalette.current.textDim
    val textMuted: Color @Composable get() = LocalPalette.current.textMuted
    val overlay: Color @Composable get() = LocalPalette.current.overlay
    val primaryGradient: Brush @Composable get() = LocalPalette.current.primaryGradient
    val brandGradient: Brush @Composable get() = LocalPalette.current.brandGradient
    val progressGradient: Brush @Composable get() = LocalPalette.current.progressGradient
}

val ZoharyFont = FontFamily(
    Font(R.font.tajawal_regular, FontWeight.Normal),
    Font(R.font.tajawal_medium, FontWeight.Medium),
    Font(R.font.tajawal_bold, FontWeight.Bold),
    Font(R.font.tajawal_extrabold, FontWeight.ExtraBold)
)

private fun style(size: Int, weight: FontWeight, lineHeight: Int = (size * 1.45f).toInt()) =
    TextStyle(
        fontFamily = ZoharyFont,
        fontSize = size.sp,
        lineHeight = lineHeight.sp,
        fontWeight = weight
    )

val ZoharyTypography = Typography(
    displayLarge = style(34, FontWeight.ExtraBold, 44),
    displayMedium = style(28, FontWeight.ExtraBold, 38),
    displaySmall = style(24, FontWeight.Bold, 34),
    headlineLarge = style(22, FontWeight.Bold, 32),
    headlineMedium = style(20, FontWeight.Bold, 28),
    headlineSmall = style(18, FontWeight.Bold, 26),
    titleLarge = style(17, FontWeight.Bold, 24),
    titleMedium = style(15, FontWeight.Bold, 22),
    titleSmall = style(14, FontWeight.Medium, 20),
    bodyLarge = style(15, FontWeight.Normal, 24),
    bodyMedium = style(14, FontWeight.Normal, 22),
    bodySmall = style(13, FontWeight.Normal, 20),
    labelLarge = style(15, FontWeight.Bold, 20),
    labelMedium = style(13, FontWeight.Medium, 18),
    labelSmall = style(11, FontWeight.Medium, 16)
)

val ZoharyShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun ZoharyTheme(dark: Boolean = true, content: @Composable () -> Unit) {
    val p = if (dark) DarkPalette else LightPalette
    val scheme = if (dark) {
        darkColorScheme(
            primary = p.purple, onPrimary = Color.White,
            secondary = p.cyan, onSecondary = Color.White,
            background = p.bg, onBackground = p.text,
            surface = p.panel, onSurface = p.text,
            surfaceVariant = p.card, onSurfaceVariant = p.textDim,
            outline = p.cardBorder
        )
    } else {
        lightColorScheme(
            primary = p.purple, onPrimary = Color.White,
            secondary = p.cyan, onSecondary = Color.White,
            background = p.bg, onBackground = p.text,
            surface = p.panel, onSurface = p.text,
            surfaceVariant = p.card, onSurfaceVariant = p.textDim,
            outline = p.cardBorder
        )
    }
    CompositionLocalProvider(LocalPalette provides p) {
        MaterialTheme(colorScheme = scheme, typography = ZoharyTypography, shapes = ZoharyShapes, content = content)
    }
}
