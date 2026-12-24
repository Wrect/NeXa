package com.nexa.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.material.icons.filled.KeyboardArrowUp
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
                    colors = listOf(g.ambientTopLeft.copy(alpha = if (g.isDark) 0.42f else 0.62f), Color.Transparent),
                    center = Offset(w * 0.12f, h * 0.06f),
                    radius = w * 0.90f
                ),
                center = Offset(w * 0.12f, h * 0.06f),
                radius = w * 0.90f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(g.ambientMidRight.copy(alpha = if (g.isDark) 0.36f else 0.52f), Color.Transparent),
                    center = Offset(w * 0.94f, h * 0.44f),
                    radius = w * 0.80f
                ),
                center = Offset(w * 0.94f, h * 0.44f),
                radius = w * 0.80f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(g.ambientBottomLeft.copy(alpha = if (g.isDark) 0.32f else 0.48f), Color.Transparent),
                    center = Offset(w * 0.18f, h * 0.94f),
                    radius = w * 0.80f
                ),
                center = Offset(w * 0.18f, h * 0.94f),
                radius = w * 0.80f
            )
        },
        content = content
    )
}

fun Modifier.nexaGlassPanel(
    shape: Shape = RoundedCornerShape(14.dp),
    strong: Boolean = false,
    accentBorder: Color? = null
): Modifier = composed {
    val g = LocalNexaGlass.current
    val baseFill = if (strong) g.glassSurfaceStrong else g.glassSurface
    val borderTop = accentBorder?.copy(alpha = if (g.isDark) 0.50f else 0.55f) ?: g.glassBorderTop
    val borderBottom = accentBorder?.copy(alpha = if (g.isDark) 0.14f else 0.22f) ?: g.glassBorderBottom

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
    minimized: Boolean = false,
    onExpandClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val g = LocalNexaGlass.current
    val ratio = if (totalTasks > 0) (completedTasks.toFloat() / totalTasks.toFloat()).coerceIn(0f, 1f) else 0f
    val pct = (ratio * 100f).roundToInt()
    val animatedRatio by animateFloatAsState(
        targetValue = ratio,
        animationSpec = tween(durationMillis = 500, easing = FastOutSlowInEasing),
        label = "daily_completion_arc"
    )
    val goalPct = if (goalsTotal > 0) ((goalsDone.toFloat() / goalsTotal.toFloat()) * 100f).roundToInt() else 0

    val statusText = when {
        totalTasks == 0 -> "OPEN"
        pct == 100 -> "CLEAR"
        pct >= 70 -> "LOCKED IN"
        pct >= 35 -> "IN FLOW"
        else -> "START"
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
            .animateContentSize(animationSpec = tween(220, easing = FastOutSlowInEasing))
            .nexaGlassPanel(
                shape = RoundedCornerShape(if (minimized) 12.dp else 16.dp),
                strong = true,
                accentBorder = statusColor
            )
            .then(
                if (minimized && onExpandClick != null) {
                    Modifier.clickable { onExpandClick() }
                } else {
                    Modifier
                }
            )
            .padding(
                horizontal = if (minimized) 10.dp else 11.dp,
                vertical = if (minimized) 6.dp else 8.dp
            )
    ) {
        AnimatedContent(
            targetState = minimized,
            transitionSpec = {
                fadeIn(tween(180)) togetherWith fadeOut(tween(140))
            },
            label = "tracker_collapse"
        ) { isMin ->
            if (isMin) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Mini 22dp glowing arc
                    Box(modifier = Modifier.size(22.dp), contentAlignment = Alignment.Center) {
                        Canvas(modifier = Modifier.size(22.dp)) {
                            val sw = 3.dp.toPx()
                            val inset = sw / 2f
                            val sz = Size(size.width - sw, size.height - sw)
                            drawArc(
                                color = if (g.isDark) Color(0x2EFFFFFF) else Color(0x220F172A),
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = sz,
                                style = Stroke(width = sw, cap = StrokeCap.Round)
                            )
                            if (animatedRatio > 0.005f) {
                                drawArc(
                                    color = statusColor,
                                    startAngle = -90f,
                                    sweepAngle = 360f * animatedRatio,
                                    useCenter = false,
                                    topLeft = Offset(inset, inset),
                                    size = sz,
                                    style = Stroke(width = sw, cap = StrokeCap.Round)
                                )
                            }
                        }
                    }
                    Text(
                        text = "$pct%",
                        style = TextStyle(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum",
                            color = statusColor
                        )
                    )
                    Text(
                        text = "$completedTasks/$totalTasks done" + if (goalsTotal > 0) " · Goals $goalsDone/$goalsTotal" else "",
                        style = TextStyle(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            fontFeatureSettings = "tnum",
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowUp,
                        contentDescription = "Back to top",
                        tint = g.subtleText,
                        modifier = Modifier.size(16.dp)
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier.size(50.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.size(50.dp)) {
                            val strokeW = 5.dp.toPx()
                            val glowW = 9.dp.toPx()
                            val inset = glowW / 2f
                            val arcSize = Size(size.width - glowW, size.height - glowW)
                            val topLeft = Offset(inset, inset)

                            drawArc(
                                color = if (g.isDark) Color(0x28FFFFFF) else Color(0x220F172A),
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
                                    color = statusColor.copy(alpha = 0.22f),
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
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum",
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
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
                                modifier = Modifier.border(0.75.dp, statusColor.copy(alpha = 0.4f), RoundedCornerShape(999.dp))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        tint = statusColor,
                                        modifier = Modifier.size(10.dp)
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

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            MiniMetricPill("Done $completedTasks/$totalTasks", g.neonCyan)
                            MiniMetricPill(
                                "Left ${(totalTasks - completedTasks).coerceAtLeast(0)}",
                                if (totalTasks > 0 && completedTasks == totalTasks) g.neonMint else g.neonAmber
                            )
                            if (goalsTotal > 0) {
                                MiniMetricPill("Goals $goalsDone/$goalsTotal ($goalPct%)", g.neonIndigo)
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (g.isDark) Color(0x22FFFFFF) else Color(0x1F0F172A))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(fraction = animatedRatio)
                                    .height(4.dp)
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
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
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
            animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing)
        ) + fadeIn(animationSpec = tween(220)),
        exit = slideOutVertically(
            targetOffsetY = { -it },
            animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
        ) + fadeOut(animationSpec = tween(180)),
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
                    .padding(horizontal = 10.dp, vertical = 2.dp)
                    .nexaGlassPanel(
                        shape = RoundedCornerShape(12.dp),
                        strong = true,
                        accentBorder = accent
                    )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 0.dp, end = 4.dp, top = 5.dp, bottom = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .height(24.dp)
                            .clip(RoundedCornerShape(topEnd = 3.dp, bottomEnd = 3.dp))
                            .background(accent)
                    )
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "${alert.title} · ${alert.message}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        modifier = Modifier.weight(1f)
                    )
                    if (!alert.actionLabel.isNullOrBlank() && alert.onAction != null) {
                        Spacer(Modifier.width(4.dp))
                        Surface(
                            color = accent.copy(alpha = 0.18f),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .border(0.75.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(999.dp))
                                .clickable { alert.onAction?.invoke() }
                        ) {
                            Text(
                                text = alert.actionLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = accent,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(24.dp)) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Dismiss alert",
                            tint = g.subtleText,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }
        }
    }
}
