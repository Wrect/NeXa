package com.nexa.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

data class NexaSemanticColors(
    val pageBg: Color,
    val cardBg: Color,
    val elevatedBg: Color,
    val border: Color,
    val borderStrong: Color,
    val textMuted: Color,
    val textDim: Color,
    val freqBg: Color,
    val freqBorder: Color,
    val freqText: Color,
    val urgGreenBg: Color,
    val urgGreenText: Color,
    val urgYellowBg: Color,
    val urgYellowText: Color,
    val urgOrangeBg: Color,
    val urgOrangeText: Color,
    val urgRedBg: Color,
    val urgRedText: Color,
    val levBg: Color,
    val levBorder: Color,
    val levText: Color,
    val delayedBg: Color,
    val delayedBorder: Color,
    val delayedText: Color,
    val sage: Color,
    val coral: Color
)

private val DarkSemantic = NexaSemanticColors(
    pageBg = Color(0xFF0D1017),
    cardBg = Color(0xFF141822),
    elevatedBg = Color(0xFF1A202E),
    border = Color(0xFF232B3D),
    borderStrong = Color(0xFF323D54),
    textMuted = Color(0xFF939EB3),
    textDim = Color(0xFF66738A),
    freqBg = Color(0xFF152842),
    freqBorder = Color(0xFF3B6EA8),
    freqText = Color(0xFF93C5FD),
    urgGreenBg = Color(0xFF142E24),
    urgGreenText = Color(0xFF6EE7B7),
    urgYellowBg = Color(0xFF312A13),
    urgYellowText = Color(0xFFFDE047),
    urgOrangeBg = Color(0xFF362113),
    urgOrangeText = Color(0xFFFDBA74),
    urgRedBg = Color(0xFF38191D),
    urgRedText = Color(0xFFFCA5A5),
    levBg = Color(0xFF2B2212),
    levBorder = Color(0xFF9A7022),
    levText = Color(0xFFFCD34D),
    delayedBg = Color(0xFF080A0F),
    delayedBorder = Color(0xFF475569),
    delayedText = Color(0xFFF1F5F9),
    sage = Color(0xFF4EA885),
    coral = Color(0xFFD46A74)
)

private val LightSemantic = NexaSemanticColors(
    pageBg = Color(0xFFEEF1F6),
    cardBg = Color(0xFFF8F9FC),
    elevatedBg = Color(0xFFE7ECF4),
    border = Color(0xFFD3DBE8),
    borderStrong = Color(0xFFB7C2D4),
    textMuted = Color(0xFF4B566B),
    textDim = Color(0xFF707D94),
    freqBg = Color(0xFFDBEAFE),
    freqBorder = Color(0xFF60A5FA),
    freqText = Color(0xFF1E40AF),
    urgGreenBg = Color(0xFFDCFCE7),
    urgGreenText = Color(0xFF166534),
    urgYellowBg = Color(0xFFFEF9C3),
    urgYellowText = Color(0xFF854D0E),
    urgOrangeBg = Color(0xFFFFEDD5),
    urgOrangeText = Color(0xFF9A3412),
    urgRedBg = Color(0xFFFEE2E2),
    urgRedText = Color(0xFF991B1B),
    levBg = Color(0xFFFEF3C7),
    levBorder = Color(0xFFD97706),
    levText = Color(0xFF92400E),
    delayedBg = Color(0xFF1C2230),
    delayedBorder = Color(0xFF0F131C),
    delayedText = Color(0xFFF8FAFC),
    sage = Color(0xFF1F7A56),
    coral = Color(0xFFB83240)
)

val LocalNexaColors = staticCompositionLocalOf { DarkSemantic }

private val DarkM3 = darkColorScheme(
    primary = Color(0xFF7A92EB),
    onPrimary = Color(0xFFFFFFFF),
    secondary = Color(0xFF988CD4),
    background = Color(0xFF0D1017),
    onBackground = Color(0xFFE2E8F2),
    surface = Color(0xFF141822),
    onSurface = Color(0xFFE2E8F2),
    surfaceVariant = Color(0xFF1A202E),
    onSurfaceVariant = Color(0xFF939EB3),
    outline = Color(0xFF323D54),
    error = Color(0xFFD46A74)
)

private val LightM3 = lightColorScheme(
    primary = Color(0xFF3B5BDB),
    onPrimary = Color(0xFFFFFFFF),
    secondary = Color(0xFF6750A4),
    background = Color(0xFFEEF1F6),
    onBackground = Color(0xFF182030),
    surface = Color(0xFFF8F9FC),
    onSurface = Color(0xFF182030),
    surfaceVariant = Color(0xFFE7ECF4),
    onSurfaceVariant = Color(0xFF4B566B),
    outline = Color(0xFFB7C2D4),
    error = Color(0xFFB83240)
)

private val NexaTypography = Typography(
    titleLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 26.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp),
    titleSmall = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp),
    bodyMedium = TextStyle(fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp),
    labelMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 11.5.sp, lineHeight = 15.sp),
    labelSmall = TextStyle(fontWeight = FontWeight.Medium, fontSize = 10.5.sp, lineHeight = 14.sp)
)

@Composable
fun NexaTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val semantic = if (darkTheme) DarkSemantic else LightSemantic
    val scheme = if (darkTheme) DarkM3 else LightM3

    CompositionLocalProvider(LocalNexaColors provides semantic) {
        MaterialTheme(
            colorScheme = scheme,
            typography = NexaTypography,
            content = content
        )
    }
}
