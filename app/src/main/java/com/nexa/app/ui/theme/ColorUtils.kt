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
        if (background.luminance() > 0.42f) Color(0xFF10141C) else Color(0xFFF4F6FA)

    fun goalUrgencyColor(stage: GoalUrgencyStage): Color = when (stage) {
        GoalUrgencyStage.COMPLETED -> Color(0xFF22C55E)
        GoalUrgencyStage.GREEN -> Color(0xFF10B981)
        GoalUrgencyStage.YELLOW -> Color(0xFFEAB308)
        GoalUrgencyStage.ORANGE -> Color(0xFFF97316)
        GoalUrgencyStage.RED -> Color(0xFFEF4444)
    }

    fun urgencyColor(urgency: String): Color = when (urgency.uppercase()) {
        "CRITICAL" -> Color(0xFFEF4444)
        "HIGH" -> Color(0xFFF97316)
        "MEDIUM" -> Color(0xFF3B82F6)
        else -> Color(0xFF64748B)
    }
}
