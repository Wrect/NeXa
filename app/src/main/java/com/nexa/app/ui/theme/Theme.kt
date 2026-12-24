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
    baseBackground = Color(0xFF060A13),
    ambientTopLeft = Color(0xFF0E3A5C),
    ambientMidRight = Color(0xFF21184A),
    ambientBottomLeft = Color(0xFF0A3238),
    glassSurface = Color(0x9E0F172A),
    glassSurfaceStrong = Color(0xC9111B30),
    glassHighlightTop = Color(0x1FFFFFFF),
    glassHighlightBottom = Color(0x05FFFFFF),
    glassBorderTop = Color(0x3D7DD3FC),
    glassBorderBottom = Color(0x1AFFFFFF),
    dockSurface = Color(0xBF0B1222),
    neonCyan = Color(0xFF38BDF8),
    neonIndigo = Color(0xFF818CF8),
    neonMint = Color(0xFF34D399),
    neonAmber = Color(0xFFFBBF24),
    neonCoral = Color(0xFFFB7185),
    subtleText = Color(0xFF9FB0CA)
)

private val LightGlassTokens = NexaGlassTokens(
    isDark = false,
    baseBackground = Color(0xFFEAF0F9),
    ambientTopLeft = Color(0xFFBFDBFE),
    ambientMidRight = Color(0xFFD9D6FE),
    ambientBottomLeft = Color(0xFFCCFBF1),
    glassSurface = Color(0xB8FFFFFF),
    glassSurfaceStrong = Color(0xDBFFFFFF),
    glassHighlightTop = Color(0xE6FFFFFF),
    glassHighlightBottom = Color(0x66FFFFFF),
    glassBorderTop = Color(0xFFFFFFFF),
    glassBorderBottom = Color(0x4764748B),
    dockSurface = Color(0xCCF8FAFC),
    neonCyan = Color(0xFF0284C7),
    neonIndigo = Color(0xFF4F46E5),
    neonMint = Color(0xFF059669),
    neonAmber = Color(0xFFD97706),
    neonCoral = Color(0xFFE11D48),
    subtleText = Color(0xFF475569)
)

private val NexaDarkColorScheme = darkColorScheme(
    primary = Color(0xFF38BDF8),
    onPrimary = Color(0xFF041320),
    primaryContainer = Color(0xFF132C4A),
    onPrimaryContainer = Color(0xFFD6F1FF),
    secondary = Color(0xFF818CF8),
    onSecondary = Color(0xFF0B0E2E),
    secondaryContainer = Color(0xFF1F244D),
    onSecondaryContainer = Color(0xFFE0E7FF),
    tertiary = Color(0xFF34D399),
    background = Color(0xFF060A13),
    onBackground = Color(0xFFEAF0FA),
    surface = Color(0xFF0F172A),
    onSurface = Color(0xFFEAF0FA),
    surfaceVariant = Color(0xFF19243C),
    onSurfaceVariant = Color(0xFF9FB0CA),
    outline = Color(0xFF2B3B5C),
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
    outline = Color(0xFF94A3B8),
    error = Color(0xFFE11D48)
)

private val NexaTypography = Typography(
    titleLarge = TextStyle(
        fontSize = 21.sp,
        lineHeight = 26.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.6.sp
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.25.sp
    ),
    titleSmall = TextStyle(
        fontSize = 14.sp,
        lineHeight = 19.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.15.sp
    ),
    labelLarge = TextStyle(
        fontSize = 13.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.2.sp
    ),
    labelSmall = TextStyle(
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.25.sp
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
