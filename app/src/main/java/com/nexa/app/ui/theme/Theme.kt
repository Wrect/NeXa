package com.nexa.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val NexaDarkColorScheme = darkColorScheme(
    primary = Color(0xFF6EA8FE),
    onPrimary = Color(0xFF0A192F),
    primaryContainer = Color(0xFF1E3250),
    onPrimaryContainer = Color(0xFFDCE9FF),
    secondary = Color(0xFF7DD3FC),
    onSecondary = Color(0xFF082032),
    secondaryContainer = Color(0xFF18364A),
    onSecondaryContainer = Color(0xFFD6F1FF),
    tertiary = Color(0xFFFBBF24),
    background = Color(0xFF0D1017),
    onBackground = Color(0xFFE6EAF2),
    surface = Color(0xFF151A24),
    onSurface = Color(0xFFE6EAF2),
    surfaceVariant = Color(0xFF1F2633),
    onSurfaceVariant = Color(0xFFA7B1C2),
    outline = Color(0xFF333D4F),
    error = Color(0xFFF87171)
)

private val NexaLightColorScheme = lightColorScheme(
    primary = Color(0xFF2563EB),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDBEAFE),
    onPrimaryContainer = Color(0xFF1E3A8A),
    secondary = Color(0xFF0284C7),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE0F2FE),
    onSecondaryContainer = Color(0xFF0C4A6E),
    tertiary = Color(0xFFD97706),
    background = Color(0xFFEEF1F6),
    onBackground = Color(0xFF121826),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF121826),
    surfaceVariant = Color(0xFFE2E8F0),
    onSurfaceVariant = Color(0xFF475569),
    outline = Color(0xFFCBD5E1),
    error = Color(0xFFDC2626)
)

@Composable
fun NexaTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) NexaDarkColorScheme else NexaLightColorScheme,
        content = content
    )
}
