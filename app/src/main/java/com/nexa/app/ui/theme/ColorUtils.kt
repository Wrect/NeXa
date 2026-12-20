package com.nexa.app.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

object NexaColorUtils {
    val CURATED_PALETTE = listOf(
        "#1E293B", "#1E3A5F", "#1F3B34", "#3B2F1E",
        "#3A223D", "#3F1F26", "#2B3A67", "#3D5A80",
        "#4EA885", "#C7A05A", "#D46A74", "#988CD4",
        "#FF6B00", "#3B82F6", "#10B981", "#E11D48"
    )

    val ROLLOVER_PRESETS = listOf(
        "#FF6B00", "#FF8A00", "#F97316", "#EA580C", "#EAB308", "#EF4444"
    )

    fun parseHexColor(hex: String?, fallback: Color = Color(0xFF7A92EB)): Color {
        if (hex.isNullOrBlank()) return fallback
        val clean = hex.trim().removePrefix("#")
        return try {
            when (clean.length) {
                6 -> Color(("FF$clean").toLong(16))
                8 -> Color(clean.toLong(16))
                else -> fallback
            }
        } catch (_: Exception) {
            fallback
        }
    }

    fun isValidHex(hex: String): Boolean {
        val clean = hex.trim().removePrefix("#")
        return clean.matches(Regex("^[0-9a-fA-F]{6}$"))
    }

    fun normalizeHex(hex: String): String {
        val clean = hex.trim().removePrefix("#").uppercase()
        return "#$clean"
    }

    fun readableForeground(background: Color): Color {
        return if (background.luminance() > 0.42f) {
            Color(0xFF141923)
        } else {
            Color(0xFFF3F6FB)
        }
    }

    fun readableMutedForeground(background: Color): Color {
        return if (background.luminance() > 0.42f) {
            Color(0xFF3E485B)
        } else {
            Color(0xFFC5CEE0)
        }
    }
}
