package com.opendpi.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.opendpi.app.model.ThemeMode

@Immutable
data class OpenDpiPalette(
    val background: Color,
    val surfaceCard: Color,
    val surfaceCardVariant: Color,
    val chromeGlass: Color,
    val hairline: Color,
    val borderSubtle: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val emeraldPrimary: Color,
    val emeraldGlow: Color,
    val emeraldContainer: Color,
    val skyAccent: Color,
    val amberWarning: Color,
    val roseError: Color,
    val logBackground: Color,
    val isDark: Boolean
)

/**
 * Pure AMOLED Pitch-Black (#000000) OLED palette guided by Apple HIG dark material hierarchy:
 * - Level 0 canvas: #000000 (OLED pixels off, infinite contrast)
 * - Level 1 grouped surface: #0E0E10 with subtle specular hairline
 * - Level 2 inner interactive control: #18181C
 * - Semantic Apple dark-mode accents (#30D158 green, #0A84FF blue, #FF9F0A amber, #FF453A red)
 */
val AmoledDarkPalette = OpenDpiPalette(
    background = Color(0xFF000000),
    surfaceCard = Color(0xFF0E0E10),
    surfaceCardVariant = Color(0xFF18181C),
    chromeGlass = Color(0xE0111114),
    hairline = Color(0x1AFFFFFF),
    borderSubtle = Color(0xFF222226),
    textPrimary = Color(0xFFFFFFFF),
    textSecondary = Color(0xFF8E8E93),
    textTertiary = Color(0xFF636366),
    emeraldPrimary = Color(0xFF30D158),
    emeraldGlow = Color(0xFF34E065),
    emeraldContainer = Color(0xFF072812),
    skyAccent = Color(0xFF0A84FF),
    amberWarning = Color(0xFFFF9F0A),
    roseError = Color(0xFFFF453A),
    logBackground = Color(0xFF060608),
    isDark = true
)

val LightPalette = OpenDpiPalette(
    background = Color(0xFFF2F2F7),
    surfaceCard = Color(0xFFFFFFFF),
    surfaceCardVariant = Color(0xFFE5E5EA),
    chromeGlass = Color(0xEBFFFFFF),
    hairline = Color(0x14000000),
    borderSubtle = Color(0xFFD1D1D6),
    textPrimary = Color(0xFF000000),
    textSecondary = Color(0xFF6C6C70),
    textTertiary = Color(0xFF8E8E93),
    emeraldPrimary = Color(0xFF248A3D),
    emeraldGlow = Color(0xFF1F7A35),
    emeraldContainer = Color(0xFFD8F8E1),
    skyAccent = Color(0xFF007AFF),
    amberWarning = Color(0xFFD97706),
    roseError = Color(0xFFD70015),
    logBackground = Color(0xFF0E0E10),
    isDark = false
)

val LocalOpenDpiPalette = staticCompositionLocalOf { AmoledDarkPalette }

private val OpenDpiAmoledScheme = darkColorScheme(
    primary = AmoledDarkPalette.emeraldPrimary,
    onPrimary = Color(0xFF001C08),
    primaryContainer = AmoledDarkPalette.emeraldContainer,
    onPrimaryContainer = Color(0xFFB6F7C7),
    secondary = AmoledDarkPalette.skyAccent,
    onSecondary = Color.White,
    background = AmoledDarkPalette.background,
    onBackground = AmoledDarkPalette.textPrimary,
    surface = AmoledDarkPalette.surfaceCard,
    onSurface = AmoledDarkPalette.textPrimary,
    surfaceVariant = AmoledDarkPalette.surfaceCardVariant,
    onSurfaceVariant = AmoledDarkPalette.textSecondary,
    outline = AmoledDarkPalette.borderSubtle,
    error = AmoledDarkPalette.roseError,
    onError = Color.White
)

private val OpenDpiLightScheme = lightColorScheme(
    primary = LightPalette.emeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = LightPalette.emeraldContainer,
    onPrimaryContainer = Color(0xFF063A14),
    secondary = LightPalette.skyAccent,
    onSecondary = Color.White,
    background = LightPalette.background,
    onBackground = LightPalette.textPrimary,
    surface = LightPalette.surfaceCard,
    onSurface = LightPalette.textPrimary,
    surfaceVariant = LightPalette.surfaceCardVariant,
    onSurfaceVariant = LightPalette.textSecondary,
    outline = LightPalette.borderSubtle,
    error = LightPalette.roseError,
    onError = Color.White
)

/**
 * Optical typography hierarchy following Apple UI Typography (WWDC 2020):
 * - Tight negative tracking & tight leading on large display/headlines
 * - Neutral tracking & comfortable leading on body text
 * - Subtle positive tracking on small labels/captions for crisp OLED legibility
 */
private val OpenDpiTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.8).sp
    ),
    headlineLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 33.sp,
        letterSpacing = (-0.6).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 25.sp,
        letterSpacing = (-0.35).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 21.sp,
        letterSpacing = (-0.2).sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 21.sp,
        letterSpacing = 0.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.15.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.5.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontSize = 12.sp,
        lineHeight = 17.sp,
        letterSpacing = 0.sp
    )
)

@Composable
fun OpenDpiTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val palette = if (useDark) AmoledDarkPalette else LightPalette
    val scheme = if (useDark) OpenDpiAmoledScheme else OpenDpiLightScheme

    CompositionLocalProvider(LocalOpenDpiPalette provides palette) {
        MaterialTheme(
            colorScheme = scheme,
            typography = OpenDpiTypography,
            content = content
        )
    }
}
