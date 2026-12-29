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
    val borderSubtle: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val emeraldPrimary: Color,
    val emeraldGlow: Color,
    val emeraldContainer: Color,
    val skyAccent: Color,
    val amberWarning: Color,
    val roseError: Color,
    val logBackground: Color
)

val DarkPalette = OpenDpiPalette(
    background = Color(0xFF0B1220),
    surfaceCard = Color(0xFF131D31),
    surfaceCardVariant = Color(0xFF1B2842),
    borderSubtle = Color(0xFF23324D),
    textPrimary = Color(0xFFF1F5F9),
    textSecondary = Color(0xFF94A3B8),
    emeraldPrimary = Color(0xFF10B981),
    emeraldGlow = Color(0xFF34D399),
    emeraldContainer = Color(0xFF064E3B),
    skyAccent = Color(0xFF38BDF8),
    amberWarning = Color(0xFFF59E0B),
    roseError = Color(0xFFEF4444),
    logBackground = Color(0xFF070C16)
)

val LightPalette = OpenDpiPalette(
    background = Color(0xFFF4F7FB),
    surfaceCard = Color(0xFFFFFFFF),
    surfaceCardVariant = Color(0xFFEAF0F8),
    borderSubtle = Color(0xFFD5DFEC),
    textPrimary = Color(0xFF0F172A),
    textSecondary = Color(0xFF475569),
    emeraldPrimary = Color(0xFF059669),
    emeraldGlow = Color(0xFF047857),
    emeraldContainer = Color(0xFFD1FAE5),
    skyAccent = Color(0xFF0284C7),
    amberWarning = Color(0xFFD97706),
    roseError = Color(0xFFDC2626),
    logBackground = Color(0xFF0F172A)
)

val LocalOpenDpiPalette = staticCompositionLocalOf { DarkPalette }

private val OpenDpiDarkScheme = darkColorScheme(
    primary = DarkPalette.emeraldPrimary,
    onPrimary = Color(0xFF042F2E),
    primaryContainer = DarkPalette.emeraldContainer,
    onPrimaryContainer = Color(0xFFA7F3D0),
    secondary = DarkPalette.skyAccent,
    onSecondary = Color(0xFF082F49),
    background = DarkPalette.background,
    onBackground = DarkPalette.textPrimary,
    surface = DarkPalette.surfaceCard,
    onSurface = DarkPalette.textPrimary,
    surfaceVariant = DarkPalette.surfaceCardVariant,
    onSurfaceVariant = DarkPalette.textSecondary,
    outline = DarkPalette.borderSubtle,
    error = DarkPalette.roseError,
    onError = Color.White
)

private val OpenDpiLightScheme = lightColorScheme(
    primary = LightPalette.emeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = LightPalette.emeraldContainer,
    onPrimaryContainer = Color(0xFF064E3B),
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

private val OpenDpiTypography = Typography(
    headlineLarge = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        letterSpacing = (-0.5).sp
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 19.sp
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontSize = 12.sp,
        lineHeight = 16.sp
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
    val palette = if (useDark) DarkPalette else LightPalette
    val scheme = if (useDark) OpenDpiDarkScheme else OpenDpiLightScheme

    CompositionLocalProvider(LocalOpenDpiPalette provides palette) {
        MaterialTheme(
            colorScheme = scheme,
            typography = OpenDpiTypography,
            content = content
        )
    }
}
