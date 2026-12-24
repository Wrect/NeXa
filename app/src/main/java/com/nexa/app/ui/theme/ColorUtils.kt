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
        if (background.luminance() > 0.42f) Color(0xFF0F172A) else Color(0xFFF1F5F9)

    fun goalUrgencyColor(stage: GoalUrgencyStage): Color = when (stage) {
        GoalUrgencyStage.COMPLETED -> Color(0xFF34D399)
        GoalUrgencyStage.GREEN -> Color(0xFF10B981)
        GoalUrgencyStage.YELLOW -> Color(0xFFFACC15)
        GoalUrgencyStage.ORANGE -> Color(0xFFFB923C)
        GoalUrgencyStage.RED -> Color(0xFFFB7185)
    }

    fun urgencyColor(urgency: String): Color = when (urgency.uppercase()) {
        "CRITICAL" -> Color(0xFFFB7185)
        "HIGH" -> Color(0xFFFB923C)
        "MEDIUM" -> Color(0xFF60A5FA)
        else -> Color(0xFF94A3B8)
    }
}
