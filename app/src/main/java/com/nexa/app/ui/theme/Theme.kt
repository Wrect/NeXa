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
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

enum class NexaThemePreset(
    val label: String,
    val primaryHex: String,
    val secondaryHex: String
) {
    OBSIDIAN_EMERALD("Obsidian Emerald", "#34D399", "#2DD4BF"),
    GLACIER_SLATE("Glacier Slate", "#38BDF8", "#60A5FA"),
    MIDNIGHT_AMBER("Midnight Amber", "#F5B841", "#FB923C"),
    CRIMSON_VELVET("Crimson Velvet", "#FB7185", "#F43F5E"),
    ARCTIC_TEAL("Arctic Teal", "#2DD4BF", "#22D3EE"),
    ROYAL_INDIGO("Royal Indigo", "#818CF8", "#A78BFA"),
    SOLARIS_ROSE("Solaris Rose", "#F472B6", "#FB7185"),
    CUSTOM("Custom", "#34D399", "#2DD4BF");

    companion object {
        fun fromKey(key: String?): NexaThemePreset =
            entries.firstOrNull { it.name == key } ?: OBSIDIAN_EMERALD
    }
}

@Immutable
data class NexaVisualEffects(
    val glassOpacity: Float = 0.56f,       // 0.30f..0.85f
    val auroraIntensity: Float = 1.0f,     // 0.0f..1.5f
    val specularRimEnabled: Boolean = true
)

@Immutable
data class NexaGlassTokens(
    val isDark: Boolean,
    val baseBackground: Color,
    val ambientTopLeft: Color,
    val ambientMidRight: Color,
    val ambientBottomLeft: Color,
    val glassSurface: Color,
    val glassSurfaceStrong: Color,
    val glassSurfaceElevated: Color,
    val glassHighlightTop: Color,
    val glassHighlightBottom: Color,
    val glassBorderTop: Color,
    val glassBorderBottom: Color,
    val dockSurface: Color,
    val delayedSurface: Color,
    val delayedBorder: Color,
    val rolledSurface: Color,
    val rolledBorder: Color,
    val auroraIntensity: Float,
    val specularRimEnabled: Boolean,
    // Primary & semantic accents (mapped from active preset or custom hex)
    val neonCyan: Color,    // Primary Hero Accent
    val neonIndigo: Color,  // Secondary Accent
    val neonMint: Color,    // Success
    val neonAmber: Color,   // Warning / Leverage / Rollover
    val neonCoral: Color,   // Alert / Breach / Urgent
    val subtleText: Color
)

val LocalNexaGlass = staticCompositionLocalOf {
    buildGlassTokens(
        darkTheme = true,
        preset = NexaThemePreset.OBSIDIAN_EMERALD,
        customAccentHex = "#34D399",
        effects = NexaVisualEffects()
    )
}

fun buildGlassTokens(
    darkTheme: Boolean,
    preset: NexaThemePreset,
    customAccentHex: String,
    effects: NexaVisualEffects
): NexaGlassTokens {
    val rawPrimary = if (preset == NexaThemePreset.CUSTOM) {
        ColorUtils.parseHex(customAccentHex, Color(0xFF34D399))
    } else {
        ColorUtils.parseHex(preset.primaryHex, Color(0xFF34D399))
    }
    val rawSecondary = if (preset == NexaThemePreset.CUSTOM) {
        lerp(rawPrimary, if (darkTheme) Color(0xFF2DD4BF) else Color(0xFF0F766E), 0.35f)
    } else {
        ColorUtils.parseHex(preset.secondaryHex, Color(0xFF2DD4BF))
    }

    val frost = effects.glassOpacity.coerceIn(0.30f, 0.85f)
    val rimAlphaTop = if (effects.specularRimEnabled) (if (darkTheme) 0.30f else 0.95f) else 0.14f
    val rimAlphaBot = if (darkTheme) 0.08f else 0.14f

    return if (darkTheme) {
        val baseBg = lerp(Color(0xFF050809), rawPrimary, 0.055f)
        val glassTint = lerp(Color(0xFF0B1316), rawPrimary, 0.09f)
        val elevatedTint = lerp(Color(0xFF121E22), rawPrimary, 0.11f)
        val accent = if (rawPrimary.luminance() < 0.25f) lerp(rawPrimary, Color.White, 0.35f) else rawPrimary
        val secondary = if (rawSecondary.luminance() < 0.25f) lerp(rawSecondary, Color.White, 0.30f) else rawSecondary

        NexaGlassTokens(
            isDark = true,
            baseBackground = baseBg,
            ambientTopLeft = accent,
            ambientMidRight = secondary,
            ambientBottomLeft = lerp(Color(0xFF1E3A48), accent, 0.25f),
            glassSurface = glassTint.copy(alpha = frost),
            glassSurfaceStrong = glassTint.copy(alpha = (frost + 0.22f).coerceAtMost(0.92f)),
            glassSurfaceElevated = elevatedTint.copy(alpha = (frost + 0.12f).coerceAtMost(0.88f)),
            glassHighlightTop = Color.White.copy(alpha = if (effects.specularRimEnabled) 0.12f else 0.04f),
            glassHighlightBottom = Color.White.copy(alpha = 0.01f),
            glassBorderTop = lerp(Color.White, accent, 0.45f).copy(alpha = rimAlphaTop),
            glassBorderBottom = Color.White.copy(alpha = rimAlphaBot),
            dockSurface = baseBg.copy(alpha = (frost + 0.28f).coerceAtMost(0.92f)),
            delayedSurface = Color(0x75441920),
            delayedBorder = Color(0x5CF26B7A),
            rolledSurface = Color(0x66523610),
            rolledBorder = Color(0x61F5B841),
            auroraIntensity = effects.auroraIntensity.coerceIn(0f, 1.5f),
            specularRimEnabled = effects.specularRimEnabled,
            neonCyan = accent,
            neonIndigo = secondary,
            neonMint = Color(0xFF34D399),
            neonAmber = Color(0xFFF5B841),
            neonCoral = Color(0xFFF26B7A),
            subtleText = lerp(Color(0xFF9EB0AC), accent, 0.12f)
        )
    } else {
        val baseBg = lerp(Color(0xFFEEF4F2), rawPrimary, 0.06f)
        val accent = if (rawPrimary.luminance() > 0.55f) lerp(rawPrimary, Color(0xFF0A241C), 0.42f) else rawPrimary
        val secondary = if (rawSecondary.luminance() > 0.55f) lerp(rawSecondary, Color(0xFF0F2F2B), 0.38f) else rawSecondary

        NexaGlassTokens(
            isDark = false,
            baseBackground = baseBg,
            ambientTopLeft = accent,
            ambientMidRight = secondary,
            ambientBottomLeft = Color(0xFF94A3B8),
            glassSurface = Color.White.copy(alpha = (frost + 0.12f).coerceIn(0.45f, 0.90f)),
            glassSurfaceStrong = Color.White.copy(alpha = (frost + 0.28f).coerceIn(0.68f, 0.96f)),
            glassSurfaceElevated = lerp(Color.White, accent, 0.04f).copy(alpha = 0.88f),
            glassHighlightTop = Color.White.copy(alpha = if (effects.specularRimEnabled) 0.92f else 0.65f),
            glassHighlightBottom = Color.White.copy(alpha = 0.42f),
            glassBorderTop = Color.White.copy(alpha = rimAlphaTop),
            glassBorderBottom = Color(0xFF0F2D24).copy(alpha = rimAlphaBot),
            dockSurface = Color(0xFFFAFCFB).copy(alpha = 0.88f),
            delayedSurface = Color(0xD1FFECF0),
            delayedBorder = Color(0x47BE123C),
            rolledSurface = Color(0xD1FEF3D9),
            rolledBorder = Color(0x47B45309),
            auroraIntensity = effects.auroraIntensity.coerceIn(0f, 1.5f),
            specularRimEnabled = effects.specularRimEnabled,
            neonCyan = accent,
            neonIndigo = secondary,
            neonMint = Color(0xFF047857),
            neonAmber = Color(0xFFB45309),
            neonCoral = Color(0xFFBE123C),
            subtleText = lerp(Color(0xFF3E554F), accent, 0.10f)
        )
    }
}

private val NexaTypography = Typography(
    titleLarge = TextStyle(
        fontSize = 19.sp,
        lineHeight = 24.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.2).sp
    ),
    titleMedium = TextStyle(
        fontSize = 15.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.sp
    ),
    titleSmall = TextStyle(
        fontSize = 13.5.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.05.sp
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
        letterSpacing = 0.1.sp
    ),
    labelSmall = TextStyle(
        fontSize = 10.sp,
        lineHeight = 13.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.15.sp
    )
)

@Composable
fun NexaTheme(
    darkTheme: Boolean,
    preset: NexaThemePreset = NexaThemePreset.OBSIDIAN_EMERALD,
    customAccentHex: String = "#34D399",
    effects: NexaVisualEffects = NexaVisualEffects(),
    content: @Composable () -> Unit
) {
    val tokens = buildGlassTokens(darkTheme, preset, customAccentHex, effects)
    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = tokens.neonCyan,
            onPrimary = if (tokens.neonCyan.luminance() > 0.4f) Color(0xFF041A12) else Color.White,
            primaryContainer = lerp(tokens.baseBackground, tokens.neonCyan, 0.22f),
            onPrimaryContainer = Color(0xFFECFDF5),
            secondary = tokens.neonIndigo,
            onSecondary = Color(0xFF041A18),
            secondaryContainer = lerp(tokens.baseBackground, tokens.neonIndigo, 0.22f),
            onSecondaryContainer = Color(0xFFCCFBF1),
            tertiary = tokens.neonMint,
            background = tokens.baseBackground,
            onBackground = Color(0xFFECFDF5),
            surface = tokens.glassSurfaceStrong,
            onSurface = Color(0xFFECFDF5),
            surfaceVariant = tokens.glassSurfaceElevated,
            onSurfaceVariant = tokens.subtleText,
            outline = tokens.glassBorderTop,
            outlineVariant = tokens.glassBorderBottom,
            error = tokens.neonCoral
        )
    } else {
        lightColorScheme(
            primary = tokens.neonCyan,
            onPrimary = Color.White,
            primaryContainer = lerp(Color.White, tokens.neonCyan, 0.18f),
            onPrimaryContainer = lerp(Color(0xFF062018), tokens.neonCyan, 0.3f),
            secondary = tokens.neonIndigo,
            onSecondary = Color.White,
            secondaryContainer = lerp(Color.White, tokens.neonIndigo, 0.18f),
            onSecondaryContainer = Color(0xFF115E59),
            tertiary = tokens.neonMint,
            background = tokens.baseBackground,
            onBackground = Color(0xFF0D201A),
            surface = Color.White,
            onSurface = Color(0xFF0D201A),
            surfaceVariant = lerp(Color(0xFFE5EEEA), tokens.neonCyan, 0.08f),
            onSurfaceVariant = tokens.subtleText,
            outline = Color(0xFF8AA49A),
            outlineVariant = Color(0xFFC5D6CF),
            error = tokens.neonCoral
        )
    }

    CompositionLocalProvider(LocalNexaGlass provides tokens) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = NexaTypography,
            content = content
        )
    }
}
