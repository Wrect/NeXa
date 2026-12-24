package com.nexa.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexa.app.data.db.CategoryEntity
import com.nexa.app.data.db.DetoxHabitEntity
import com.nexa.app.data.db.TaskEntity
import com.nexa.app.data.prefs.NexaSettings
import com.nexa.app.domain.CalendarDayVisuals
import com.nexa.app.domain.DetoxCalculator
import com.nexa.app.domain.GoalUiModel
import com.nexa.app.domain.GoalUrgencyStage
import com.nexa.app.domain.LogicalDayEngine
import com.nexa.app.domain.PersonalNoteUiModel
import com.nexa.app.ui.theme.ColorUtils
import com.nexa.app.ui.theme.LocalNexaGlass
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun rememberCalendarVisualIndex(
    tasks: List<TaskEntity>,
    categories: List<CategoryEntity>,
    goals: List<GoalUiModel>,
    detoxHabits: List<DetoxHabitEntity>,
    personalNotes: List<PersonalNoteUiModel>
): (LocalDate) -> CalendarDayVisuals {
    return remember(tasks, categories, goals, detoxHabits, personalNotes) {
        val cache = HashMap<LocalDate, CalendarDayVisuals>(96)
        val catMap = categories.associateBy { it.id }
        val notesByDate = personalNotes.filter { !it.entity.pinnedCalendarDate.isNullOrBlank() }
            .groupBy { runCatching { LocalDate.parse(it.entity.pinnedCalendarDate!!) }.getOrNull() }
        val goalsByDate = goals.groupBy { LogicalDayEngine.parseDateOrNull(it.entity.targetDate) }

        fun compute(date: LocalDate): CalendarDayVisuals {
            cache[date]?.let { return it }
            val pinnedNotes = notesByDate[date].orEmpty()
            val dayTasks = tasks.filter { LogicalDayEngine.shouldTaskAppearOnDate(it, date) }
            val dayGoals = goalsByDate[date].orEmpty()
            val isLev = detoxHabits.any { DetoxCalculator.isLeverageDay(it, date) }
            val hasFreqUnder7 = dayTasks.any {
                it.taskType == "FREQUENT" && (it.recurrenceCycleDays ?: 99) < 7
            }
            val highestGoal = dayGoals
                .map { it.urgencyStage }
                .maxByOrNull { stage ->
                    when (stage) {
                        GoalUrgencyStage.RED -> 4
                        GoalUrgencyStage.ORANGE -> 3
                        GoalUrgencyStage.YELLOW -> 2
                        GoalUrgencyStage.GREEN -> 1
                        GoalUrgencyStage.COMPLETED -> 0
                    }
                }
            val dots = dayTasks.mapNotNull { t ->
                t.customFillHex ?: catMap[t.categoryId]?.colorHex
            }.distinct().take(3)

            val built = CalendarDayVisuals(
                date = date,
                pinnedNotesCount = pinnedNotes.size,
                pinnedNoteColorHex = pinnedNotes.firstOrNull()?.entity?.pinColorHex,
                hasRolledOver = dayTasks.any { it.isRolledOver } || dayGoals.any { it.entity.isRolledOver },
                hasDelayed = dayTasks.any { it.delayCount > 0 },
                highestGoalUrgency = highestGoal,
                isLeverageDay = isLev,
                hasFrequentUnder7Days = hasFreqUnder7,
                taskDotColorsHex = dots,
                customTaskTintHex = dayTasks.firstOrNull { !it.customFillHex.isNullOrBlank() }?.customFillHex
            )
            cache[date] = built
            return built
        }

        ::compute
    }
}

@Composable
fun CalendarStrip(
    selectedDate: LocalDate,
    activeLogicalDate: LocalDate,
    settings: NexaSettings,
    visualIndex: (LocalDate) -> CalendarDayVisuals,
    onSelectDate: (LocalDate) -> Unit,
    onOpenFullCalendar: () -> Unit
) {
    val dates = remember(activeLogicalDate) {
        (-30..30).map { activeLogicalDate.plusDays(it.toLong()) }
    }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = 27)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        LazyRow(
            state = listState,
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            items(dates, key = { it.toString() }) { date ->
                val visuals = visualIndex(date)
                val isSelected = date == selectedDate
                val isPast = LogicalDayEngine.isPastReadOnly(date, activeLogicalDate)
                CalendarDayCell(
                    date = date,
                    visuals = visuals,
                    isSelected = isSelected,
                    isToday = date == activeLogicalDate,
                    isPastReadOnly = isPast,
                    settings = settings,
                    onClick = { onSelectDate(date) }
                )
            }
        }
        IconButton(onClick = onOpenFullCalendar, modifier = Modifier.size(36.dp)) {
            Icon(Icons.Default.CalendarMonth, contentDescription = "Full Calendar", modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun CalendarDayCell(
    date: LocalDate,
    visuals: CalendarDayVisuals,
    isSelected: Boolean,
    isToday: Boolean,
    isPastReadOnly: Boolean,
    settings: NexaSettings,
    onClick: () -> Unit
) {
    val g = LocalNexaGlass.current
    val rolloverColor = ColorUtils.parseHex(settings.rolloverColorHex, Color(0xFFFF6B00))
    val pinColor = ColorUtils.parseHexOrNull(visuals.pinnedNoteColorHex)

    val bgColor = when {
        pinColor != null -> pinColor.copy(alpha = 0.28f)
        visuals.hasDelayed -> Color(0xD91E293B)
        visuals.hasRolledOver -> rolloverColor.copy(alpha = settings.rolloverIntensity.coerceIn(0.16f, 0.38f))
        visuals.highestGoalUrgency != null && visuals.highestGoalUrgency != GoalUrgencyStage.COMPLETED ->
            ColorUtils.goalUrgencyColor(visuals.highestGoalUrgency).copy(alpha = 0.24f)
        visuals.isLeverageDay -> g.neonAmber.copy(alpha = 0.22f)
        visuals.hasFrequentUnder7Days -> g.neonCyan.copy(alpha = 0.20f)
        visuals.customTaskTintHex != null ->
            ColorUtils.parseHex(visuals.customTaskTintHex, g.neonCyan).copy(alpha = 0.20f)
        isSelected -> g.neonCyan.copy(alpha = 0.22f)
        else -> g.glassSurface
    }

    val borderColor = when {
        isSelected -> g.neonCyan
        isToday -> g.neonIndigo
        visuals.hasDelayed -> g.neonCoral.copy(alpha = 0.65f)
        pinColor != null -> pinColor
        visuals.hasRolledOver -> rolloverColor
        else -> g.glassBorderTop.copy(alpha = 0.40f)
    }

    val textColor = if (visuals.hasDelayed) Color(0xFFF8FAFC) else MaterialTheme.colorScheme.onSurface

    Column(
        modifier = Modifier
            .width(44.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(bgColor)
            .border(if (isSelected) 1.5.dp else 1.dp, borderColor, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp, horizontal = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()).take(2),
                style = MaterialTheme.typography.labelSmall,
                color = textColor.copy(alpha = 0.75f),
                fontSize = 9.sp
            )
            if (isPastReadOnly) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = "Read-only past day",
                    tint = textColor.copy(alpha = 0.6f),
                    modifier = Modifier.size(8.dp)
                )
            }
        }
        Text(
            text = date.dayOfMonth.toString(),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium,
            color = textColor
        )
        Row(
            modifier = Modifier.height(10.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (visuals.pinnedNotesCount > 0) {
                Text(
                    text = if (visuals.pinnedNotesCount > 1) "+${visuals.pinnedNotesCount}" else "★",
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = pinColor ?: MaterialTheme.colorScheme.secondary
                )
            }
            visuals.taskDotColorsHex.take(3).forEach { hex ->
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(ColorUtils.parseHex(hex, MaterialTheme.colorScheme.primary))
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FullCalendarBottomSheet(
    selectedDate: LocalDate,
    activeLogicalDate: LocalDate,
    settings: NexaSettings,
    personalNotes: List<PersonalNoteUiModel>,
    visualIndex: (LocalDate) -> CalendarDayVisuals,
    onSelectDate: (LocalDate) -> Unit,
    onOpenPinnedNotes: (LocalDate) -> Unit,
    onDismiss: () -> Unit
) {
    val months = remember(activeLogicalDate) {
        (-2..6).map { YearMonth.from(activeLogicalDate).plusMonths(it.toLong()) }
    }
    var previewDate by remember { mutableStateOf<LocalDate?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            Text(
                text = "Calendar Overview",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                LegendChip("Note Pin", MaterialTheme.colorScheme.secondary)
                LegendChip("Rolled Over", ColorUtils.parseHex(settings.rolloverColorHex, Color(0xFFFF6B00)))
                LegendChip("Delayed", Color(0xFF475569))
                LegendChip("Goal Due", Color(0xFFEF4444))
                LegendChip("Leverage Day", Color(0xFFF59E0B))
                LegendChip("Freq <7d", Color(0xFF38BDF8))
            }
            Spacer(Modifier.height(10.dp))

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(months, key = { it.toString() }) { ym ->
                    MonthGrid(
                        yearMonth = ym,
                        selectedDate = selectedDate,
                        activeLogicalDate = activeLogicalDate,
                        settings = settings,
                        visualIndex = visualIndex,
                        onDayClick = { date ->
                            val visuals = visualIndex(date)
                            if (visuals.pinnedNotesCount > 0) {
                                previewDate = date
                            } else {
                                onSelectDate(date)
                                onDismiss()
                            }
                        }
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    val pDate = previewDate
    if (pDate != null) {
        val matchingNotes = personalNotes.filter { it.entity.pinnedCalendarDate == pDate.toString() }
        ModalBottomSheet(onDismissRequest = { previewDate = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Pinned Notes · $pDate", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                matchingNotes.forEach { note ->
                    Surface(
                        tonalElevation = 2.dp,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            if (note.entity.title.isNotBlank()) {
                                Text(note.entity.title, fontWeight = FontWeight.SemiBold)
                            }
                            if (note.decryptedBody.isNotBlank()) {
                                Text(note.decryptedBody.take(160), style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TextButton(
                        onClick = {
                            onSelectDate(pDate)
                            previewDate = null
                            onDismiss()
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Open Day")
                    }
                    Button(
                        onClick = {
                            previewDate = null
                            onDismiss()
                            onOpenPinnedNotes(pDate)
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Open All")
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendChip(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
        Text(label, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun MonthGrid(
    yearMonth: YearMonth,
    selectedDate: LocalDate,
    activeLogicalDate: LocalDate,
    settings: NexaSettings,
    visualIndex: (LocalDate) -> CalendarDayVisuals,
    onDayClick: (LocalDate) -> Unit
) {
    val firstDay = yearMonth.atDay(1)
    val leadingBlanks = (firstDay.dayOfWeek.value - 1).coerceIn(0, 6)
    val daysInMonth = yearMonth.lengthOfMonth()
    val cells = buildList<LocalDate?> {
        repeat(leadingBlanks) { add(null) }
        for (d in 1..daysInMonth) add(yearMonth.atDay(d))
        while (size % 7 != 0) add(null)
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = "${yearMonth.month.getDisplayName(TextStyle.FULL, Locale.getDefault())} ${yearMonth.year}",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold
        )
        Row(modifier = Modifier.fillMaxWidth()) {
            listOf("M", "T", "W", "T", "F", "S", "S").forEach { d ->
                Text(
                    text = d,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        cells.chunked(7).forEach { week ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                week.forEach { date ->
                    if (date == null) {
                        Spacer(modifier = Modifier.weight(1f).height(42.dp))
                    } else {
                        val visuals = visualIndex(date)
                        val isSelected = date == selectedDate
                        val pinColor = ColorUtils.parseHexOrNull(visuals.pinnedNoteColorHex)
                        val bg = when {
                            pinColor != null -> pinColor.copy(alpha = 0.25f)
                            visuals.hasDelayed -> Color(0xFF1E293B).copy(alpha = 0.85f)
                            visuals.hasRolledOver -> ColorUtils.parseHex(settings.rolloverColorHex, Color(0xFFFF6B00)).copy(alpha = 0.22f)
                            visuals.highestGoalUrgency != null && visuals.highestGoalUrgency != GoalUrgencyStage.COMPLETED ->
                                ColorUtils.goalUrgencyColor(visuals.highestGoalUrgency).copy(alpha = 0.22f)
                            visuals.isLeverageDay -> Color(0xFFF59E0B).copy(alpha = 0.18f)
                            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(bg)
                                .border(
                                    width = if (isSelected) 2.dp else 0.5.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .clickable { onDayClick(date) },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = date.dayOfMonth.toString(),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (visuals.hasDelayed) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                                if (visuals.pinnedNotesCount > 0 || visuals.taskDotColorsHex.isNotEmpty()) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                        if (visuals.pinnedNotesCount > 0) {
                                            Text(
                                                text = if (visuals.pinnedNotesCount > 1) "+${visuals.pinnedNotesCount}" else "★",
                                                fontSize = 8.sp,
                                                color = pinColor ?: MaterialTheme.colorScheme.secondary
                                            )
                                        }
                                        visuals.taskDotColorsHex.take(2).forEach { hex ->
                                            Box(
                                                modifier = Modifier
                                                    .size(4.dp)
                                                    .clip(CircleShape)
                                                    .background(ColorUtils.parseHex(hex, MaterialTheme.colorScheme.primary))
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
