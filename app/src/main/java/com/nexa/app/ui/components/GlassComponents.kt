package com.nexa.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexa.app.ui.theme.LocalNexaGlass
import kotlin.math.abs
import kotlin.math.roundToInt

enum class AlertSeverity { INFO, SUCCESS, WARNING, ERROR }

data class NexaAlertBannerData(
    val id: String,
    val title: String,
    val message: String,
    val severity: AlertSeverity = AlertSeverity.INFO,
    val actionLabel: String? = null,
    val onAction: (() -> Unit)? = null
)

@Composable
fun NexaAuroraBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val g = LocalNexaGlass.current
    Box(
        modifier = modifier.drawBehind {
            drawRect(color = g.baseBackground)
            val w = size.width
            val h = size.height
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(g.ambientTopLeft.copy(alpha = if (g.isDark) 0.72f else 0.65f), Color.Transparent),
                    center = Offset(w * 0.14f, h * 0.08f),
                    radius = w * 0.95f
                ),
                center = Offset(w * 0.14f, h * 0.08f),
                radius = w * 0.95f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(g.ambientMidRight.copy(alpha = if (g.isDark) 0.65f else 0.55f), Color.Transparent),
                    center = Offset(w * 0.92f, h * 0.42f),
                    radius = w * 0.85f
                ),
                center = Offset(w * 0.92f, h * 0.42f),
                radius = w * 0.85f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(g.ambientBottomLeft.copy(alpha = if (g.isDark) 0.58f else 0.50f), Color.Transparent),
                    center = Offset(w * 0.22f, h * 0.92f),
                    radius = w * 0.85f
                ),
                center = Offset(w * 0.22f, h * 0.92f),
                radius = w * 0.85f
            )
        },
        content = content
    )
}

fun Modifier.nexaGlassPanel(
    shape: Shape = RoundedCornerShape(18.dp),
    strong: Boolean = false,
    accentBorder: Color? = null
): Modifier = composed {
    val g = LocalNexaGlass.current
    val baseFill = if (strong) g.glassSurfaceStrong else g.glassSurface
    val borderTop = accentBorder?.copy(alpha = if (g.isDark) 0.62f else 0.55f) ?: g.glassBorderTop
    val borderBottom = accentBorder?.copy(alpha = if (g.isDark) 0.18f else 0.22f) ?: g.glassBorderBottom

    this
        .clip(shape)
        .background(color = baseFill, shape = shape)
        .background(
            brush = Brush.verticalGradient(
                colors = listOf(g.glassHighlightTop, g.glassHighlightBottom)
            ),
            shape = shape
        )
        .border(
            width = 1.dp,
            brush = Brush.linearGradient(
                colors = listOf(borderTop, borderBottom)
            ),
            shape = shape
        )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DailyCompletionTrackerCard(
    label: String,
    completedTasks: Int,
    totalTasks: Int,
    goalsDone: Int,
    goalsTotal: Int,
    modifier: Modifier = Modifier
) {
    val g = LocalNexaGlass.current
    val ratio = if (totalTasks > 0) (completedTasks.toFloat() / totalTasks.toFloat()).coerceIn(0f, 1f) else 0f
    val pct = (ratio * 100f).roundToInt()
    val animatedRatio by animateFloatAsState(
        targetValue = ratio,
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "daily_completion_arc"
    )
    val goalPct = if (goalsTotal > 0) ((goalsDone.toFloat() / goalsTotal.toFloat()) * 100f).roundToInt() else 0

    val statusText = when {
        totalTasks == 0 -> "OPEN DAY"
        pct == 100 -> "ALL CLEAR"
        pct >= 70 -> "LOCKED IN"
        pct >= 35 -> "IN FLOW"
        else -> "START STRONG"
    }
    val statusColor = when {
        totalTasks == 0 -> g.subtleText
        pct == 100 -> g.neonMint
        pct >= 70 -> g.neonCyan
        pct >= 35 -> g.neonIndigo
        else -> g.neonAmber
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .nexaGlassPanel(
                shape = RoundedCornerShape(20.dp),
                strong = true,
                accentBorder = statusColor
            )
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Futuristic glowing arc percentage ring
            Box(
                modifier = Modifier.size(72.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(72.dp)) {
                    val strokeW = 7.dp.toPx()
                    val glowW = 13.dp.toPx()
                    val inset = glowW / 2f
                    val arcSize = Size(size.width - glowW, size.height - glowW)
                    val topLeft = Offset(inset, inset)

                    drawArc(
                        color = if (g.isDark) Color(0x33FFFFFF) else Color(0x280F172A),
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeW, cap = StrokeCap.Round)
                    )
                    if (animatedRatio > 0.005f) {
                        val sweep = 360f * animatedRatio
                        val grad = Brush.sweepGradient(
                            colors = listOf(g.neonCyan, g.neonIndigo, g.neonMint, g.neonCyan)
                        )
                        drawArc(
                            color = statusColor.copy(alpha = 0.24f),
                            startAngle = -90f,
                            sweepAngle = sweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = glowW, cap = StrokeCap.Round)
                        )
                        drawArc(
                            brush = grad,
                            startAngle = -90f,
                            sweepAngle = sweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeW, cap = StrokeCap.Round)
                        )
                    }
                }
                Text(
                    text = "$pct%",
                    style = TextStyle(
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum",
                        color = MaterialTheme.colorScheme.onSurface
                    )
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Surface(
                        color = statusColor.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.border(0.75.dp, statusColor.copy(alpha = 0.45f), RoundedCornerShape(999.dp))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = statusColor,
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.labelSmall,
                                color = statusColor,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.sp
                            )
                        }
                    }
                }

                // Sleek segmented glass readout pills
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    MiniMetricPill(
                        text = "Tasks $completedTasks/$totalTasks",
                        accent = g.neonCyan
                    )
                    MiniMetricPill(
                        text = "Left ${(totalTasks - completedTasks).coerceAtLeast(0)}",
                        accent = if (totalTasks > 0 && completedTasks == totalTasks) g.neonMint else g.neonAmber
                    )
                    if (goalsTotal > 0) {
                        MiniMetricPill(
                            text = "Goals $goalsDone/$goalsTotal ($goalPct%)",
                            accent = g.neonIndigo
                        )
                    }
                }

                // Futuristic neon progress track for DAILY task completion (zero progress bars on goal cards)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (g.isDark) Color(0x28FFFFFF) else Color(0x1F0F172A))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraction = animatedRatio)
                            .height(6.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(g.neonCyan, g.neonIndigo, g.neonMint)
                                )
                            )
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniMetricPill(text: String, accent: Color) {
    Surface(
        color = accent.copy(alpha = 0.14f),
        shape = RoundedCornerShape(999.dp)
    ) {
        Text(
            text = text,
            style = TextStyle(
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum",
                color = accent
            ),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}

@Composable
fun SlidingAlertBanner(
    alert: NexaAlertBannerData?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val g = LocalNexaGlass.current
    var dragOffsetX by remember(alert?.id) { mutableFloatStateOf(0f) }

    AnimatedVisibility(
        visible = alert != null,
        enter = slideInVertically(
            initialOffsetY = { -it },
            animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing)
        ) + fadeIn(animationSpec = tween(260)),
        exit = slideOutVertically(
            targetOffsetY = { -it },
            animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing)
        ) + fadeOut(animationSpec = tween(200)),
        modifier = modifier
    ) {
        if (alert != null) {
            val accent = when (alert.severity) {
                AlertSeverity.SUCCESS -> g.neonMint
                AlertSeverity.WARNING -> g.neonAmber
                AlertSeverity.ERROR -> g.neonCoral
                AlertSeverity.INFO -> g.neonCyan
            }
            val icon = when (alert.severity) {
                AlertSeverity.SUCCESS -> Icons.Default.CheckCircle
                AlertSeverity.WARNING -> Icons.Default.WarningAmber
                AlertSeverity.ERROR -> Icons.Default.ErrorOutline
                AlertSeverity.INFO -> Icons.Default.Info
            }
            val alphaFactor = (1f - (abs(dragOffsetX) / 420f)).coerceIn(0.35f, 1f)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset { IntOffset(dragOffsetX.roundToInt(), 0) }
                    .alpha(alphaFactor)
                    .pointerInput(alert.id) {
                        detectHorizontalDragGestures(
                            onDragEnd = {
                                if (abs(dragOffsetX) > 160f) {
                                    onDismiss()
                                } else {
                                    dragOffsetX = 0f
                                }
                            },
                            onDragCancel = { dragOffsetX = 0f },
                            onHorizontalDrag = { _, dragAmount ->
                                dragOffsetX += dragAmount
                            }
                        )
                    }
                    .padding(horizontal = 12.dp, vertical = 4.dp)
                    .nexaGlassPanel(
                        shape = RoundedCornerShape(16.dp),
                        strong = true,
                        accentBorder = accent
                    )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 0.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Glowing left status edge
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .height(32.dp)
                            .clip(RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp))
                            .background(accent)
                    )
                    Spacer(Modifier.width(10.dp))
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = alert.title,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = alert.message,
                            style = MaterialTheme.typography.labelSmall,
                            color = g.subtleText,
                            maxLines = 2
                        )
                    }
                    if (!alert.actionLabel.isNullOrBlank() && alert.onAction != null) {
                        Spacer(Modifier.width(6.dp))
                        Surface(
                            color = accent.copy(alpha = 0.18f),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .border(0.75.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(999.dp))
                                .clickable { alert.onAction?.invoke() }
                        ) {
                            Text(
                                text = alert.actionLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = accent,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Dismiss alert",
                            tint = g.subtleText,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }
    }
}
