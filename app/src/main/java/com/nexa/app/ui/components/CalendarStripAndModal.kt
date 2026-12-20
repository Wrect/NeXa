package com.nexa.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexa.app.data.db.PersonalNoteEntity
import com.nexa.app.data.repository.NexaRepository
import com.nexa.app.domain.GoalUrgencyStage
import com.nexa.app.domain.LogicalDayEngine
import com.nexa.app.domain.TaskType
import com.nexa.app.ui.theme.LocalNexaColors
import com.nexa.app.ui.theme.NexaColorUtils
import com.nexa.app.ui.viewmodel.NexaUiState
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

data class CalendarDayVisuals(
    val hasFrequent: Boolean,
    val hasDelayed: Boolean,
    val hasLeverage: Boolean,
    val worstGoalStage: GoalUrgencyStage?,
    val pinnedNotes: List<PersonalNoteEntity>
)

fun computeDayVisuals(
    date: LocalDate,
    uiState: NexaUiState,
    repository: NexaRepository
): CalendarDayVisuals {
    val dateStr = LogicalDayEngine.formatDate(date)
    val dayTasks = uiState.tasks.filter {
        it.taskType != TaskType.UNSCHEDULED.name && repository.isTaskActiveOnDate(it, date)
    }
    val hasFrequent = dayTasks.any { it.taskType == TaskType.FREQUENT.name }
    val hasDelayed = dayTasks.any { it.delayCount > 0 || it.isRolledOver }
    val hasLeverage = uiState.detoxHabits.any { com.nexa.app.domain.DetoxCalculator.isLeverageDay(it, date) }

    val stageRank = mapOf(
        GoalUrgencyStage.RED to 4,
        GoalUrgencyStage.ORANGE to 3,
        GoalUrgencyStage.YELLOW to 2,
        GoalUrgencyStage.GREEN to 1
    )
    var worstStage: GoalUrgencyStage? = null
    uiState.goals.filter { it.targetDate == dateStr && !it.isCompleted }.forEach { g ->
        val st = computeGoalUrgencyStage(g.targetDate, false)
        if ((stageRank[st] ?: 0) > (stageRank[worstStage] ?: 0)) worstStage = st
    }
    val pinnedNotes = uiState.personalNotes.filter { it.pinnedCalendarDate == dateStr }
    return CalendarDayVisuals(hasFrequent, hasDelayed, hasLeverage, worstStage, pinnedNotes)
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ScrollableDateStripCard(
    selectedDate: LocalDate,
    uiState: NexaUiState,
    repository: NexaRepository,
    onSelectDate: (LocalDate) -> Unit,
    onOpenFullCalendar: () -> Unit,
    onOpenPersonalNotesForDate: (String) -> Unit
) {
    val nexa = LocalNexaColors.current
    val dates = remember(selectedDate) {
        (-15L..15L).map { selectedDate.plusDays(it) }
    }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = 12)
    val isPast = LogicalDayEngine.isPastLogicalDay(selectedDate)
    var previewPinnedDateNotes by remember { mutableStateOf<Pair<String, List<PersonalNoteEntity>>?>(null) }

    LaunchedEffect(selectedDate) {
        listState.animateScrollToItem(12)
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = nexa.cardBg,
        border = androidx.compose.foundation.BorderStroke(1.dp, nexa.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = selectedDate.format(DateTimeFormatter.ofPattern("MMMM yyyy")),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isPast) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(Icons.Default.Lock, contentDescription = "Locked", tint = nexa.sage, modifier = Modifier.size(12.dp))
                            Text("Read-Only (08:00 Lock)", fontSize = 10.sp, color = nexa.sage, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(7.dp),
                        color = nexa.elevatedBg,
                        modifier = Modifier.clickable { onOpenFullCalendar() }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(13.dp), tint = MaterialTheme.colorScheme.primary)
                            Text("Calendar", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            LazyRow(
                state = listState,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(dates, key = { it.toString() }) { d ->
                    val visuals = computeDayVisuals(d, uiState, repository)
                    val isSelected = d == selectedDate
                    val firstPinColor = visuals.pinnedNotes.firstOrNull()?.pinColorHex
                        ?.let { NexaColorUtils.parseHexColor(it) }

                    val bgColor = when {
                        firstPinColor != null -> firstPinColor
                        visuals.hasDelayed -> nexa.delayedBg
                        visuals.hasFrequent -> nexa.freqBg
                        else -> nexa.elevatedBg
                    }
                    val fgColor = when {
                        firstPinColor != null -> NexaColorUtils.readableForeground(firstPinColor)
                        visuals.hasDelayed -> nexa.delayedText
                        visuals.hasFrequent -> nexa.freqText
                        else -> MaterialTheme.colorScheme.onSurface
                    }

                    val borderCol = when {
                        isSelected -> MaterialTheme.colorScheme.primary
                        visuals.hasLeverage -> nexa.levBorder
                        visuals.hasFrequent -> nexa.freqBorder
                        else -> nexa.border
                    }

                    Column(
                        modifier = Modifier
                            .width(50.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(bgColor)
                            .border(if (isSelected) 2.dp else 1.dp, borderCol, RoundedCornerShape(9.dp))
                            .clickable {
                                onSelectDate(d)
                                if (visuals.pinnedNotes.isNotEmpty()) {
                                    previewPinnedDateNotes = LogicalDayEngine.formatDate(d) to visuals.pinnedNotes
                                }
                            }
                            .padding(vertical = 6.dp, horizontal = 3.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = d.dayOfWeek.name.take(3),
                            fontSize = 9.5.sp,
                            color = fgColor.copy(alpha = 0.78f),
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = d.dayOfMonth.toString(),
                            fontSize = 14.sp,
                            color = fgColor,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.height(8.dp)
                        ) {
                            if (visuals.pinnedNotes.size > 1) {
                                Text(
                                    text = "+${visuals.pinnedNotes.size}",
                                    fontSize = 8.5.sp,
                                    color = fgColor,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            } else if (visuals.pinnedNotes.size == 1) {
                                Box(Modifier.size(5.dp).clip(CircleShape).background(fgColor))
                            }
                            if (visuals.worstGoalStage != null) {
                                val dotCol = when (visuals.worstGoalStage) {
                                    GoalUrgencyStage.RED -> nexa.urgRedText
                                    GoalUrgencyStage.ORANGE -> nexa.urgOrangeText
                                    GoalUrgencyStage.YELLOW -> nexa.urgYellowText
                                    else -> nexa.urgGreenText
                                }
                                Box(Modifier.size(5.dp).clip(CircleShape).background(dotCol))
                            }
                            if (visuals.hasLeverage) {
                                Box(Modifier.size(5.dp).clip(CircleShape).background(nexa.levText))
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(7.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                LegendChip("Frequent", nexa.freqBg, nexa.freqBorder)
                LegendChip("Goal Urgency", nexa.urgOrangeText, nexa.urgOrangeText)
                LegendChip("Leverage", nexa.levText, nexa.levBorder)
                LegendChip("Delayed", nexa.delayedBg, nexa.delayedBorder)
                LegendChip("Pinned Note", MaterialTheme.colorScheme.secondary, MaterialTheme.colorScheme.secondary)
            }
        }
    }

    // Quick preview bottom sheet when tapping a date with pinned Personal Notes
    previewPinnedDateNotes?.let { (dateStr, notes) ->
        ModalBottomSheet(onDismissRequest = { previewPinnedDateNotes = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Pinned Notes · ${formatPrettyDate(dateStr)} (${notes.size})",
                        style = MaterialTheme.typography.titleMedium
                    )
                    TextButton(onClick = {
                        previewPinnedDateNotes = null
                        onOpenPersonalNotesForDate(dateStr)
                    }) {
                        Text("Open All")
                    }
                }
                notes.forEach { n ->
                    val fill = NexaColorUtils.parseHexColor(n.pinColorHex, nexa.elevatedBg)
                    val fg = NexaColorUtils.readableForeground(fill)
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = fill,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            if (n.title.isNotBlank()) {
                                Text(n.title, color = fg, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            }
                            if (n.body.isNotBlank()) {
                                Text(
                                    n.body,
                                    color = fg.copy(alpha = 0.88f),
                                    fontSize = 12.5.sp,
                                    maxLines = 4,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun LegendChip(label: String, fill: Color, border: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(fill)
                .border(1.dp, border, RoundedCornerShape(2.dp))
        )
        Text(text = label, fontSize = 10.sp, color = LocalNexaColors.current.textMuted)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FullCalendarBottomSheet(
    selectedDate: LocalDate,
    uiState: NexaUiState,
    repository: NexaRepository,
    onDismiss: () -> Unit,
    onSelectDate: (LocalDate) -> Unit
) {
    var baseMonth by remember { mutableStateOf(YearMonth.from(selectedDate)) }
    val months = remember(baseMonth) { (-1L..2L).map { baseMonth.plusMonths(it) } }
    val nexa = LocalNexaColors.current

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = { baseMonth = baseMonth.minusMonths(2) }) { Text("Earlier") }
                TextButton(onClick = {
                    val today = LogicalDayEngine.currentLogicalDate()
                    baseMonth = YearMonth.from(today)
                    onSelectDate(today)
                    onDismiss()
                }) { Text("Jump to Today", fontWeight = FontWeight.Bold) }
                TextButton(onClick = { baseMonth = baseMonth.plusMonths(2) }) { Text("Later") }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(440.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                months.forEach { ym ->
                    Text(
                        text = ym.format(DateTimeFormatter.ofPattern("MMMM yyyy")),
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                    Row(modifier = Modifier.fillMaxWidth()) {
                        listOf("M", "T", "W", "T", "F", "S", "S").forEach { dow ->
                            Text(
                                text = dow,
                                modifier = Modifier.weight(1f),
                                textAlign = TextAlign.Center,
                                fontSize = 10.5.sp,
                                color = nexa.textDim,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    val firstDayOffset = ym.atDay(1).dayOfWeek.value - 1
                    val totalDays = ym.lengthOfMonth()
                    val cells = (0 until firstDayOffset).map { null } + (1..totalDays).map { ym.atDay(it) }
                    cells.chunked(7).forEach { week ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            for (i in 0 until 7) {
                                val d = week.getOrNull(i)
                                if (d == null) {
                                    Spacer(Modifier.weight(1f).height(42.dp))
                                } else {
                                    val visuals = computeDayVisuals(d, uiState, repository)
                                    val isSel = d == selectedDate
                                    val pinCol = visuals.pinnedNotes.firstOrNull()?.pinColorHex
                                        ?.let { NexaColorUtils.parseHexColor(it) }
                                    val bg = when {
                                        pinCol != null -> pinCol
                                        visuals.hasDelayed -> nexa.delayedBg
                                        visuals.hasFrequent -> nexa.freqBg
                                        else -> nexa.elevatedBg
                                    }
                                    val fg = when {
                                        pinCol != null -> NexaColorUtils.readableForeground(pinCol)
                                        visuals.hasDelayed -> nexa.delayedText
                                        visuals.hasFrequent -> nexa.freqText
                                        else -> MaterialTheme.colorScheme.onSurface
                                    }
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(42.dp)
                                            .clip(RoundedCornerShape(7.dp))
                                            .background(bg)
                                            .border(
                                                if (isSel) 2.dp else 1.dp,
                                                if (isSel) MaterialTheme.colorScheme.primary else nexa.border,
                                                RoundedCornerShape(7.dp)
                                            )
                                            .clickable {
                                                onSelectDate(d)
                                                onDismiss()
                                            },
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text(d.dayOfMonth.toString(), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = fg)
                                        if (visuals.pinnedNotes.size > 1) {
                                            Text("+${visuals.pinnedNotes.size}", fontSize = 8.sp, color = fg, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
