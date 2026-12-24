package com.nexa.app.ui.theme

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

@Immutable
data class NexaGlassTokens(
    val isDark: Boolean,
    val baseBackground: Color,
    val ambientTopLeft: Color,
    val ambientMidRight: Color,
    val ambientBottomLeft: Color,
    val glassSurface: Color,
    val glassSurfaceStrong: Color,
    val glassHighlightTop: Color,
    val glassHighlightBottom: Color,
    val glassBorderTop: Color,
    val glassBorderBottom: Color,
    val dockSurface: Color,
    val neonCyan: Color,
    val neonIndigo: Color,
    val neonMint: Color,
    val neonAmber: Color,
    val neonCoral: Color,
    val subtleText: Color
)

val LocalNexaGlass = staticCompositionLocalOf {
    DarkGlassTokens
}

private val DarkGlassTokens = NexaGlassTokens(
    isDark = true,
    baseBackground = Color(0xFF05070D),
    ambientTopLeft = Color(0xFF0B2F4D),
    ambientMidRight = Color(0xFF19123B),
    ambientBottomLeft = Color(0xFF07282E),
    glassSurface = Color(0xCC0D1422),
    glassSurfaceStrong = Color(0xE60F172A),
    glassHighlightTop = Color(0x0EFFFFFF),
    glassHighlightBottom = Color(0x02FFFFFF),
    glassBorderTop = Color(0x3838BDF8),
    glassBorderBottom = Color(0x16FFFFFF),
    dockSurface = Color(0xEB0A101D),
    neonCyan = Color(0xFF38BDF8),
    neonIndigo = Color(0xFF818CF8),
    neonMint = Color(0xFF34D399),
    neonAmber = Color(0xFFFBBF24),
    neonCoral = Color(0xFFFB7185),
    subtleText = Color(0xFF94A3B8)
)

private val LightGlassTokens = NexaGlassTokens(
    isDark = false,
    baseBackground = Color(0xFFEAF0F9),
    ambientTopLeft = Color(0xFFBFDBFE),
    ambientMidRight = Color(0xFFD9D6FE),
    ambientBottomLeft = Color(0xFFCCFBF1),
    glassSurface = Color(0xC2FFFFFF),
    glassSurfaceStrong = Color(0xE3FFFFFF),
    glassHighlightTop = Color(0xE6FFFFFF),
    glassHighlightBottom = Color(0x66FFFFFF),
    glassBorderTop = Color(0xFFFFFFFF),
    glassBorderBottom = Color(0x4764748B),
    dockSurface = Color(0xDCF8FAFC),
    neonCyan = Color(0xFF0284C7),
    neonIndigo = Color(0xFF4F46E5),
    neonMint = Color(0xFF059669),
    neonAmber = Color(0xFFD97706),
    neonCoral = Color(0xFFE11D48),
    subtleText = Color(0xFF475569)
)

private val NexaDarkColorScheme = darkColorScheme(
    primary = Color(0xFF38BDF8),
    onPrimary = Color(0xFF03111E),
    primaryContainer = Color(0xFF102A43),
    onPrimaryContainer = Color(0xFFD8F3FF),
    secondary = Color(0xFF818CF8),
    onSecondary = Color(0xFF0A0D2B),
    secondaryContainer = Color(0xFF1C2047),
    onSecondaryContainer = Color(0xFFE0E7FF),
    tertiary = Color(0xFF34D399),
    background = Color(0xFF05070D),
    onBackground = Color(0xFFF1F5F9),
    surface = Color(0xFF0D1422),
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = Color(0xFF162033),
    onSurfaceVariant = Color(0xFF94A3B8),
    surfaceContainerLowest = Color(0xFF05070D),
    surfaceContainerLow = Color(0xFF0A101C),
    surfaceContainer = Color(0xFF0E1626),
    surfaceContainerHigh = Color(0xFF131D30),
    surfaceContainerHighest = Color(0xFF1A263D),
    outline = Color(0xFF283752),
    outlineVariant = Color(0xFF1E2A40),
    error = Color(0xFFFB7185)
)

private val NexaLightColorScheme = lightColorScheme(
    primary = Color(0xFF0284C7),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD9F0FF),
    onPrimaryContainer = Color(0xFF0C4A6E),
    secondary = Color(0xFF4F46E5),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE0E7FF),
    onSecondaryContainer = Color(0xFF312E81),
    tertiary = Color(0xFF059669),
    background = Color(0xFFEAF0F9),
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFDDE6F4),
    onSurfaceVariant = Color(0xFF475569),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF4F7FC),
    surfaceContainer = Color(0xFFEDF2FA),
    surfaceContainerHigh = Color(0xFFE5ECF7),
    surfaceContainerHighest = Color(0xFFDCE5F3),
    outline = Color(0xFF94A3B8),
    outlineVariant = Color(0xFFCBD5E1),
    error = Color(0xFFE11D48)
)

private val NexaTypography = Typography(
    titleLarge = TextStyle(
        fontSize = 19.sp,
        lineHeight = 24.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.5.sp
    ),
    titleMedium = TextStyle(
        fontSize = 15.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.2.sp
    ),
    titleSmall = TextStyle(
        fontSize = 13.sp,
        lineHeight = 17.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.1.sp
    ),
    bodyMedium = TextStyle(
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    bodySmall = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelLarge = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.15.sp
    ),
    labelSmall = TextStyle(
        fontSize = 10.sp,
        lineHeight = 13.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.2.sp
    )
)

@Composable
fun NexaTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit
) {
    val tokens = if (darkTheme) DarkGlassTokens else LightGlassTokens
    CompositionLocalProvider(LocalNexaGlass provides tokens) {
        MaterialTheme(
            colorScheme = if (darkTheme) NexaDarkColorScheme else NexaLightColorScheme,
            typography = NexaTypography,
            content = content
        )
    }
}
