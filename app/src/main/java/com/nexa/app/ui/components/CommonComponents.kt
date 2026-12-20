package com.nexa.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexa.app.domain.GoalUrgencyStage
import com.nexa.app.domain.LogicalDayEngine
import com.nexa.app.domain.UrgencyLevel
import com.nexa.app.ui.theme.LocalNexaColors
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val TS_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM d, HH:mm")
private val DATE_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM d, yyyy")

fun formatEpochTimestamp(epochMs: Long): String = try {
    Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault()).format(TS_FMT)
} catch (_: Exception) {
    ""
}

fun formatPrettyDate(isoDate: String?): String {
    val parsed = LogicalDayEngine.parseDate(isoDate) ?: return isoDate.orEmpty()
    return parsed.format(DATE_FMT)
}

fun computeGoalUrgencyStage(targetDateStr: String, isCompleted: Boolean): GoalUrgencyStage {
    if (isCompleted) return GoalUrgencyStage.COMPLETED
    val target = LogicalDayEngine.parseDate(targetDateStr) ?: return GoalUrgencyStage.GREEN
    val diff = LogicalDayEngine.daysBetween(LogicalDayEngine.currentLogicalDate(), target)
    return when {
        diff <= 0L -> GoalUrgencyStage.RED
        diff <= 3L -> GoalUrgencyStage.ORANGE
        diff <= 7L -> GoalUrgencyStage.YELLOW
        else -> GoalUrgencyStage.GREEN
    }
}

@Composable
fun CompactBadge(
    text: String,
    containerColor: Color,
    contentColor: Color,
    borderColor: Color = Color.Transparent,
    dotColor: Color? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = containerColor,
        border = if (borderColor != Color.Transparent) BorderStroke(1.dp, borderColor) else null
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (dotColor != null) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
            }
            Text(
                text = text,
                color = contentColor,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun UrgencyChip(urgency: UrgencyLevel, modifier: Modifier = Modifier) {
    val nexa = LocalNexaColors.current
    val (bg, fg) = when (urgency) {
        UrgencyLevel.LOW -> nexa.elevatedBg to nexa.textMuted
        UrgencyLevel.MEDIUM -> nexa.urgYellowBg to nexa.urgYellowText
        UrgencyLevel.HIGH -> nexa.urgOrangeBg to nexa.urgOrangeText
        UrgencyLevel.CRITICAL -> nexa.urgRedBg to nexa.urgRedText
    }
    CompactBadge(text = urgency.label, containerColor = bg, contentColor = fg, modifier = modifier)
}

@Composable
fun GoalUrgencyBadge(stage: GoalUrgencyStage, customLabel: String? = null, modifier: Modifier = Modifier) {
    val nexa = LocalNexaColors.current
    val (bg, fg) = when (stage) {
        GoalUrgencyStage.COMPLETED -> nexa.elevatedBg to nexa.sage
        GoalUrgencyStage.GREEN -> nexa.urgGreenBg to nexa.urgGreenText
        GoalUrgencyStage.YELLOW -> nexa.urgYellowBg to nexa.urgYellowText
        GoalUrgencyStage.ORANGE -> nexa.urgOrangeBg to nexa.urgOrangeText
        GoalUrgencyStage.RED -> nexa.urgRedBg to nexa.urgRedText
    }
    CompactBadge(
        text = customLabel ?: stage.label,
        containerColor = bg,
        contentColor = fg,
        modifier = modifier
    )
}

@Composable
fun SectionHeaderRow(
    title: String,
    countText: String? = null,
    accentColor: Color = MaterialTheme.colorScheme.primary
) {
    val nexa = LocalNexaColors.current
    Row(
        modifier = Modifier.padding(top = 10.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(width = 3.dp, height = 14.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(accentColor)
        )
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = nexa.textMuted,
            modifier = Modifier.weight(1f)
        )
        if (!countText.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(5.dp))
                    .background(nexa.elevatedBg)
                    .border(1.dp, nexa.border, RoundedCornerShape(5.dp))
                    .padding(horizontal = 7.dp, vertical = 1.dp)
            ) {
                Text(text = countText, fontSize = 10.5.sp, color = nexa.textMuted, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
