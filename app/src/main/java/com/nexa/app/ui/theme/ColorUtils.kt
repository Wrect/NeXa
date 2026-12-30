package com.nexa.app.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.nexa.app.domain.GoalUrgencyStage

object ColorUtils {
    fun parseHexOrNull(hex: String?): Color? {
        if (hex.isNullOrBlank()) return null
        val cleaned = hex.trim().removePrefix("#")
        return runCatching {
            when (cleaned.length) {
                6 -> Color(("FF$cleaned").toLong(16))
                8 -> Color(cleaned.toLong(16))
                else -> null
            }
        }.getOrNull()
    }

    fun parseHex(hex: String?, fallback: Color): Color = parseHexOrNull(hex) ?: fallback

    fun contrastContentColor(background: Color): Color =
        if (background.luminance() > 0.42f) Color(0xFF0D201A) else Color(0xFFECFDF5)

    fun goalUrgencyColor(stage: GoalUrgencyStage, isDark: Boolean = true): Color = when (stage) {
        GoalUrgencyStage.COMPLETED -> if (isDark) Color(0xFF34D399) else Color(0xFF059669)
        GoalUrgencyStage.GREEN -> if (isDark) Color(0xFF2DD4BF) else Color(0xFF0F766E)
        GoalUrgencyStage.YELLOW -> if (isDark) Color(0xFFF5D061) else Color(0xFFB45309)
        GoalUrgencyStage.ORANGE -> if (isDark) Color(0xFFF5B841) else Color(0xFFC2410C)
        GoalUrgencyStage.RED -> if (isDark) Color(0xFFF26B7A) else Color(0xFFBE123C)
    }

    fun urgencyColor(urgency: String, isDark: Boolean = true): Color = when (urgency.uppercase()) {
        "CRITICAL" -> if (isDark) Color(0xFFF26B7A) else Color(0xFFBE123C)
        "HIGH" -> if (isDark) Color(0xFFF5B841) else Color(0xFFB45309)
        "MEDIUM" -> if (isDark) Color(0xFF2DD4BF) else Color(0xFF0F766E)
        else -> if (isDark) Color(0xFF9BB0A8) else Color(0xFF4B635A)
    }
}
