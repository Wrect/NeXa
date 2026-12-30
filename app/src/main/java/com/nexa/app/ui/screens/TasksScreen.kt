package com.nexa.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TriStateCheckbox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nexa.app.data.db.CategoryEntity
import com.nexa.app.data.db.DailyAnchorEntity
import com.nexa.app.data.db.DetoxHabitEntity
import com.nexa.app.data.db.SubtaskEntity
import com.nexa.app.data.db.TaskCompletionEntity
import com.nexa.app.data.db.TaskEntity
import com.nexa.app.data.db.TaskHistoryEntity
import com.nexa.app.data.prefs.NexaSettings
import com.nexa.app.domain.GoalUiModel
import com.nexa.app.domain.LogicalDayEngine
import com.nexa.app.domain.PersonalNoteUiModel
import com.nexa.app.domain.TaskFilterState
import com.nexa.app.domain.TaskUiModel
import com.nexa.app.domain.Urgency
import com.nexa.app.domain.Workspace
import com.nexa.app.ui.components.AddEditTaskDialog
import com.nexa.app.ui.components.CalendarStrip
import com.nexa.app.ui.components.CategoryManagerDialog
import com.nexa.app.ui.components.ColorPickerDialog
import com.nexa.app.ui.components.DailyCompletionTrackerCard
import com.nexa.app.ui.components.DelayItemDialog
import com.nexa.app.ui.components.FullCalendarBottomSheet
import com.nexa.app.ui.components.NexaDatePickerField
import com.nexa.app.ui.components.NexaTimePickerField
import com.nexa.app.ui.components.TaskHistoryBottomSheet
import com.nexa.app.ui.components.nexaGlassPanel
import com.nexa.app.ui.components.rememberCalendarVisualIndex
import com.nexa.app.ui.theme.ColorUtils
import com.nexa.app.ui.theme.LocalNexaGlass
import java.time.LocalDate
import kotlinx.coroutines.launch
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json

@Composable
fun TasksScreen(
    workspace: Workspace,
    selectedDate: LocalDate,
    settings: NexaSettings,
    categories: List<CategoryEntity>,
    tasks: List<TaskEntity>,
    subtasks: List<SubtaskEntity>,
    completions: List<TaskCompletionEntity>,
    taskDayNotes: Map<Pair<String, String>, String>,
    taskHistory: List<TaskHistoryEntity>,
    dailyNotes: Map<Pair<String, String>, String>,
    dailyAnchors: List<DailyAnchorEntity>,
    goals: List<GoalUiModel>,
    detoxHabits: List<DetoxHabitEntity>,
    detoxUiModels: List<com.nexa.app.domain.DetoxHabitUiModel> = emptyList(),
    personalNotes: List<PersonalNoteUiModel>,
    filter: TaskFilterState,
    onSelectDate: (LocalDate) -> Unit,
    onUpdateFilter: ((TaskFilterState) -> TaskFilterState) -> Unit,
    onSaveTask: (TaskEntity, List<SubtaskEntity>, Boolean) -> Unit,
    onToggleTaskCompletion: (TaskEntity, String, Boolean) -> Unit,
    onToggleSubtask: (TaskEntity, SubtaskEntity, String) -> Unit,
    onUpdateSubtasksList: (String, List<SubtaskEntity>, String) -> Unit,
    onTogglePin: (TaskEntity) -> Unit,
    onUpdateCustomFill: (TaskEntity, String?) -> Unit,
    onDelayTask: (TaskEntity, String, String) -> Unit,
    onScheduleUnscheduled: (TaskEntity, String) -> Unit,
    onDeleteTask: (TaskEntity, String) -> Unit,
    onUpdateTaskDayNote: (String, String, String) -> Unit,
    onUpdateDailyNote: (String, Workspace, String) -> Unit,
    onUpsertCategory: (CategoryEntity) -> Unit,
    onDeleteCategory: (String) -> Unit,
    onAddAnchor: (String, String, String) -> Unit,
    onDeleteAnchor: (String) -> Unit,
    onOpenPinnedNotes: (LocalDate) -> Unit,
    onOpenCheckIn: (() -> Unit)? = null,
    onOpenGoals: (() -> Unit)? = null,
    onOpenDetox: (() -> Unit)? = null,
    onOpenAllNotes: (() -> Unit)? = null,
    onQuickRollNextDay: ((TaskEntity) -> Unit)? = null
) {
    val activeLogicalDate = remember { LogicalDayEngine.currentLogicalDate() }
    val isReadOnly = LogicalDayEngine.isPastReadOnly(selectedDate, activeLogicalDate)
    val dateStr = selectedDate.toString()

    var showFullCalendar by remember { mutableStateOf(false) }
    var showCategoryManager by remember { mutableStateOf(false) }
    var showAddTask by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<TaskEntity?>(null) }
    var delayingTask by remember { mutableStateOf<TaskEntity?>(null) }
    var schedulingTask by remember { mutableStateOf<TaskEntity?>(null) }
    var colorPickerTask by remember { mutableStateOf<TaskEntity?>(null) }
    var historyTask by remember { mutableStateOf<TaskEntity?>(null) }
    var showAddAnchor by remember { mutableStateOf(false) }

    val expandedSubtasks = remember { mutableStateMapOf<String, Boolean>() }
    val expandedDayNotes = remember { mutableStateMapOf<String, Boolean>() }
    val expandedTasks = remember { mutableStateMapOf<String, Boolean>() }
    var isAnchorsExpanded by remember { mutableStateOf(false) }
    var isDailyNoteExpanded by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val showMiniTracker by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 0 }
    }

    val visualIndex = rememberCalendarVisualIndex(
        tasks = tasks,
        categories = categories,
        goals = goals,
        detoxHabits = detoxHabits,
        personalNotes = personalNotes
    )

    val catMap = remember(categories) { categories.associateBy { it.id } }
    val compByTask = remember(completions, dateStr) {
        completions.filter { it.date == dateStr }.associateBy { it.taskId }
    }
    val jsonParser = remember { Json { ignoreUnknownKeys = true } }

    val unscheduledTasks = remember(tasks, workspace, filter) {
        tasks.filter { t ->
            t.taskType == "UNSCHEDULED" &&
                (filter.bothWorkspaces || t.workspace == workspace.name) &&
                (filter.statusFilter != "DONE" && !t.isCompleted)
        }
    }

    val scheduledUiModels = remember(tasks, subtasks, compByTask, taskDayNotes, catMap, workspace, selectedDate, filter) {
        tasks.filter { t ->
            t.taskType != "UNSCHEDULED" &&
                (filter.bothWorkspaces || t.workspace == workspace.name) &&
                (filter.allDates || LogicalDayEngine.shouldTaskAppearOnDate(t, selectedDate))
        }.map { t ->
            val comp = compByTask[t.id]
            val rawSubs = subtasks.filter { it.taskId == t.id }.sortedBy { it.sortOrder }
            val perDaySubMap = if (t.taskType == "DAILY" || t.taskType == "FREQUENT") {
                comp?.subtaskStatesJson?.let { raw ->
                    runCatching { jsonParser.decodeFromString<Map<String, Boolean>>(raw) }.getOrNull()
                }
            } else null
            val subs = if (perDaySubMap != null) {
                rawSubs.map { s -> s.copy(isCompleted = perDaySubMap[s.id] ?: false) }
            } else {
                rawSubs
            }
            val isDone = if (t.taskType == "DAILY" || t.taskType == "FREQUENT") {
                comp?.isCompleted == true
            } else {
                t.isCompleted
            }
            val doneSubs = subs.count { it.isCompleted }
            val partial = subs.isNotEmpty() && doneSubs in 1 until subs.size
            val md = LogicalDayEngine.multiDayProgress(t, selectedDate)
            TaskUiModel(
                entity = t,
                category = catMap[t.categoryId],
                subtasks = subs,
                isCompletedOnDate = isDone,
                isPartiallyCompleted = partial,
                completedSubtasksCount = doneSubs,
                dayNote = taskDayNotes[t.id to dateStr].orEmpty(),
                multiDayIndex = md?.first,
                multiDayTotal = md?.second
            )
        }.filter { ui ->
            val statusOk = when (filter.statusFilter) {
                "PENDING" -> !ui.isCompletedOnDate
                "DONE" -> ui.isCompletedOnDate
                "ROLLED" -> ui.entity.isRolledOver
                "PINNED" -> ui.entity.isPinned
                else -> true
            }
            val typeOk = filter.typeFilter == null || ui.entity.taskType == filter.typeFilter
            val urgOk = filter.urgencyFilter == null || ui.entity.urgency == filter.urgencyFilter
            val catOk = filter.categoryIdFilter == null || ui.entity.categoryId == filter.categoryIdFilter
            statusOk && typeOk && urgOk && catOk
        }.sortedWith(
            compareByDescending<TaskUiModel> { it.entity.isPinned }
                .thenBy { it.entity.sortOrder }
                .thenBy { it.entity.createdAtEpochMs }
        )
    }

    val dayAnchors = remember(dailyAnchors, dateStr) {
        dailyAnchors.filter { it.logicalDate == dateStr }
    }

    val storedDailyNote = dailyNotes[dateStr to workspace.name].orEmpty()
    var dailyNoteDraft by remember(dateStr, workspace) { mutableStateOf(storedDailyNote) }
    var lastSyncedDailyNote by remember(dateStr, workspace) { mutableStateOf(storedDailyNote) }
    LaunchedEffect(storedDailyNote, dateStr, workspace) {
        if (storedDailyNote != lastSyncedDailyNote && dailyNoteDraft == lastSyncedDailyNote) {
            dailyNoteDraft = storedDailyNote
            lastSyncedDailyNote = storedDailyNote
        } else if (dailyNoteDraft.isEmpty() && storedDailyNote.isNotEmpty()) {
            dailyNoteDraft = storedDailyNote
            lastSyncedDailyNote = storedDailyNote
        }
    }

    // Daily completion tracker numbers for selected date (unfiltered scheduled tasks in active workspace)
    val trackerTasks = remember(tasks, compByTask, workspace, selectedDate) {
        val dayList = tasks.filter { t ->
            t.taskType != "UNSCHEDULED" &&
                t.workspace == workspace.name &&
                LogicalDayEngine.shouldTaskAppearOnDate(t, selectedDate)
        }
        val doneCount = dayList.count { t ->
            if (t.taskType == "DAILY" || t.taskType == "FREQUENT") {
                compByTask[t.id]?.isCompleted == true
            } else {
                t.isCompleted
            }
        }
        doneCount to dayList.size
    }
    val goalsDoneCount = remember(goals) { goals.count { it.entity.isCompleted || it.milestones.isNotEmpty() && it.milestones.all { m -> m.isCompleted } } }
    val g = LocalNexaGlass.current

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            if (!isReadOnly) {
                FloatingActionButton(
                    onClick = {
                        editingTask = null
                        showAddTask = true
                    },
                    containerColor = g.neonCyan,
                    contentColor = if (g.isDark) Color(0xFF041320) else Color.White
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add Task")
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            CalendarStrip(
                selectedDate = selectedDate,
                activeLogicalDate = activeLogicalDate,
                settings = settings,
                visualIndex = visualIndex,
                onSelectDate = onSelectDate,
                onOpenFullCalendar = { showFullCalendar = true }
            )

            if (isReadOnly) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 2.dp)
                        .nexaGlassPanel(shape = RoundedCornerShape(8.dp), accentBorder = g.neonAmber)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(Icons.Default.Lock, contentDescription = null, tint = g.neonAmber, modifier = Modifier.size(12.dp))
                    Text(
                        text = "Locked ($dateStr) after 08:00 AM · Daily Notes editable",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Unified Top Filter Chips (compact height)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 10.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (filter.isActive) {
                    FilterChip(
                        selected = false,
                        onClick = { onUpdateFilter { TaskFilterState() } },
                        label = { Text("Clear", style = MaterialTheme.typography.labelSmall) },
                        leadingIcon = { Icon(Icons.Default.Clear, contentDescription = null, modifier = Modifier.size(13.dp)) },
                        modifier = Modifier.height(30.dp)
                    )
                }
                listOf("PENDING" to "Pending", "DONE" to "Done", "ROLLED" to "Rolled Over", "PINNED" to "Pinned").forEach { (k, lbl) ->
                    FilterChip(
                        selected = filter.statusFilter == k,
                        onClick = {
                            onUpdateFilter { it.copy(statusFilter = if (it.statusFilter == k) "ALL" else k) }
                        },
                        label = { Text(lbl, style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.height(30.dp)
                    )
                }
                FilterChip(
                    selected = filter.bothWorkspaces,
                    onClick = { onUpdateFilter { it.copy(bothWorkspaces = !it.bothWorkspaces) } },
                    label = { Text("Both", style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier.height(30.dp)
                )
                FilterChip(
                    selected = filter.allDates,
                    onClick = { onUpdateFilter { it.copy(allDates = !it.allDates) } },
                    label = { Text("All Dates", style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier.height(30.dp)
                )
                listOf("DAILY" to "Daily", "FREQUENT" to "Frequent", "MULTI_DAY" to "Multi-Day", "UNSCHEDULED" to "Unscheduled").forEach { (k, lbl) ->
                    FilterChip(
                        selected = filter.typeFilter == k,
                        onClick = {
                            onUpdateFilter { it.copy(typeFilter = if (it.typeFilter == k) null else k) }
                        },
                        label = { Text(lbl, style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.height(30.dp)
                    )
                }
                Urgency.entries.forEach { u ->
                    FilterChip(
                        selected = filter.urgencyFilter == u.name,
                        onClick = {
                            onUpdateFilter { it.copy(urgencyFilter = if (it.urgencyFilter == u.name) null else u.name) }
                        },
                        label = { Text(u.label, style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.height(30.dp)
                    )
                }
                categories.forEach { cat ->
                    FilterChip(
                        selected = filter.categoryIdFilter == cat.id,
                        onClick = {
                            onUpdateFilter { it.copy(categoryIdFilter = if (it.categoryIdFilter == cat.id) null else cat.id) }
                        },
                        label = { Text(cat.name, style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.height(30.dp)
                    )
                }
                OutlinedButton(
                    onClick = { showCategoryManager = true },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                    modifier = Modifier.height(30.dp)
                ) {
                    Icon(Icons.Default.Category, contentDescription = null, modifier = Modifier.size(12.dp))
                    Spacer(Modifier.width(3.dp))
                    Text("Categories", style = MaterialTheme.typography.labelSmall)
                }
            }

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 4.dp, bottom = 112.dp),
                    verticalArrangement = Arrangement.spacedBy(if (settings.isCompactDensity) 5.dp else 7.dp)
                ) {
                    // Full Daily Pulse Hero Card with cross-domain Urgent Goal & Detox glance tiles
                    item(key = "daily_tracker") {
                        val urgentGoal = remember(goals) {
                            goals.filter { !it.entity.isCompleted }
                                .minByOrNull { it.daysRemaining }
                        }
                        val topDetox = remember(detoxUiModels) {
                            detoxUiModels.maxByOrNull { it.cleanDays }
                        }
                        val topDetoxBadge = topDetox?.earnedPositiveBadges?.lastOrNull()
                        DailyCompletionTrackerCard(
                            label = if (selectedDate == activeLogicalDate) "Today · ${workspace.label}" else "$dateStr · ${workspace.label}",
                            completedTasks = trackerTasks.first,
                            totalTasks = trackerTasks.second,
                            goalsDone = goalsDoneCount,
                            goalsTotal = goals.size,
                            minimized = false,
                            onCheckInClick = onOpenCheckIn,
                            urgentGoalLabel = if (workspace == Workspace.PERSONAL && urgentGoal != null) {
                                "Goal · ${if (urgentGoal.daysRemaining < 0) "Overdue" else "${urgentGoal.daysRemaining}d left"}"
                            } else null,
                            urgentGoalTitle = if (workspace == Workspace.PERSONAL) urgentGoal?.entity?.title else null,
                            onGoalGlanceClick = onOpenGoals,
                            detoxLabel = if (workspace == Workspace.PERSONAL && topDetox != null) {
                                "Detox · ${topDetoxBadge?.milestoneDays?.let { "${it}D" } ?: "Start"}"
                            } else null,
                            detoxTitle = if (workspace == Workspace.PERSONAL && topDetox != null) {
                                "${topDetox.cleanDays}d clean · ${topDetox.entity.name}"
                            } else null,
                            onDetoxGlanceClick = onOpenDetox
                        )
                    }

                    // Pinned Semi-Transparent Unscheduled Section
                    if (unscheduledTasks.isNotEmpty() && (filter.typeFilter == null || filter.typeFilter == "UNSCHEDULED")) {
                        item(key = "unscheduled_panel") {
                            val unschedAccent = ColorUtils.parseHex(settings.unscheduledColorHex, Color(0xFFF59E0B))
                            Surface(
                                color = unschedAccent.copy(alpha = settings.unscheduledOpacity),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, unschedAccent.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                            ) {
                                Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(
                                        text = "Unscheduled (${unscheduledTasks.size}) · Excluded from 12 AM alerts",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = unschedAccent
                                    )
                                    unscheduledTasks.forEach { ut ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = "• ${ut.title}",
                                                style = MaterialTheme.typography.bodySmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (!isReadOnly) {
                                                TextButton(
                                                    onClick = { schedulingTask = ut },
                                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                                    modifier = Modifier.height(26.dp)
                                                ) {
                                                    Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(12.dp))
                                                    Spacer(Modifier.width(3.dp))
                                                    Text("Schedule", style = MaterialTheme.typography.labelSmall)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Collapsible Flexible Daily Anchors (Personal)
                    if (workspace == Workspace.PERSONAL) {
                        item(key = "daily_anchors") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .animateContentSize(tween(180))
                                    .nexaGlassPanel(shape = RoundedCornerShape(12.dp))
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { isAnchorsExpanded = !isAnchorsExpanded },
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Daily Anchors (${dayAnchors.size})",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            if (!isReadOnly) {
                                                TextButton(
                                                    onClick = { showAddAnchor = true },
                                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                                    modifier = Modifier.height(26.dp)
                                                ) {
                                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(13.dp))
                                                    Spacer(Modifier.width(2.dp))
                                                    Text("Log", style = MaterialTheme.typography.labelSmall)
                                                }
                                            }
                                            Icon(
                                                imageVector = if (isAnchorsExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                                contentDescription = if (isAnchorsExpanded) "Collapse anchors" else "Expand anchors",
                                                tint = g.subtleText,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    AnimatedVisibility(visible = isAnchorsExpanded) {
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            if (dayAnchors.isEmpty()) {
                                                Text(
                                                    "No flexible timestamps logged for $dateStr.",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            } else {
                                                dayAnchors.forEach { anchor ->
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text("${anchor.label}: ${anchor.timeText}", style = MaterialTheme.typography.bodySmall)
                                                        if (!isReadOnly) {
                                                            IconButton(
                                                                onClick = { onDeleteAnchor(anchor.id) },
                                                                modifier = Modifier.size(22.dp)
                                                            ) {
                                                                Icon(Icons.Default.Delete, contentDescription = "Delete Anchor", modifier = Modifier.size(13.dp))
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

                    if (scheduledUiModels.isEmpty()) {
                        item(key = "empty_tasks") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "No tasks scheduled for $dateStr.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        items(scheduledUiModels, key = { it.entity.id }) { ui ->
                            val canSwipeRoll = !isReadOnly && onQuickRollNextDay != null && ui.entity.taskType != "UNSCHEDULED"
                            SwipeToRollNextDayBox(
                                enabled = canSwipeRoll,
                                onRollNextDay = { onQuickRollNextDay?.invoke(ui.entity) }
                            ) {
                                TaskCard(
                                    ui = ui,
                                    dateStr = dateStr,
                                    isReadOnly = isReadOnly,
                                    settings = settings,
                                    isCardExpanded = expandedTasks[ui.entity.id] == true,
                                    isSubtasksExpanded = expandedSubtasks[ui.entity.id] == true,
                                    isDayNoteExpanded = expandedDayNotes[ui.entity.id] == true,
                                    onToggleCardExpanded = {
                                        expandedTasks[ui.entity.id] = !(expandedTasks[ui.entity.id] ?: false)
                                    },
                                    onToggleSubtasksExpanded = {
                                        expandedSubtasks[ui.entity.id] = !(expandedSubtasks[ui.entity.id] ?: false)
                                    },
                                    onToggleDayNoteExpanded = {
                                        expandedDayNotes[ui.entity.id] = !(expandedDayNotes[ui.entity.id] ?: false)
                                    },
                                    onToggleComplete = { checked ->
                                        onToggleTaskCompletion(ui.entity, dateStr, checked)
                                    },
                                    onToggleSubtask = { sub ->
                                        onToggleSubtask(ui.entity, sub, dateStr)
                                    },
                                    onUpdateSubtasksList = { list, desc ->
                                        onUpdateSubtasksList(ui.entity.id, list, desc)
                                    },
                                    onTogglePin = { onTogglePin(ui.entity) },
                                    onLongClickColor = { colorPickerTask = ui.entity },
                                    onEdit = {
                                        editingTask = ui.entity
                                        showAddTask = true
                                    },
                                    onDelay = { delayingTask = ui.entity },
                                    onShowHistory = { historyTask = ui.entity },
                                    onDelete = { onDeleteTask(ui.entity, dateStr) },
                                    onUpdateDayNote = { txt -> onUpdateTaskDayNote(ui.entity.id, dateStr, txt) }
                                )
                            }
                        }
                    }

                    // Bottom Collapsible Daily Notes Card (always editable, even on past read-only days!)
                    item(key = "daily_notes_card") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateContentSize(tween(180))
                                .nexaGlassPanel(shape = RoundedCornerShape(14.dp), strong = true)
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { isDailyNoteExpanded = !isDailyNoteExpanded },
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Daily Notes · $dateStr (${workspace.label})",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        if (!isDailyNoteExpanded) {
                                            Text(
                                                text = if (dailyNoteDraft.isNotBlank()) dailyNoteDraft else "Tap to add reflections (editable anytime)",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if (dailyNoteDraft.isNotBlank()) MaterialTheme.colorScheme.onSurfaceVariant else g.subtleText,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Icon(
                                        imageVector = if (isDailyNoteExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                        contentDescription = if (isDailyNoteExpanded) "Collapse daily note" else "Expand daily note",
                                        tint = g.subtleText,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                AnimatedVisibility(visible = isDailyNoteExpanded) {
                                    OutlinedTextField(
                                        value = dailyNoteDraft,
                                        onValueChange = { txt ->
                                            dailyNoteDraft = txt
                                            onUpdateDailyNote(dateStr, workspace, txt)
                                        },
                                        label = { Text("Reflections, context & log (editable anytime)") },
                                        minLines = 3,
                                        maxLines = 8,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                }

                // Floating minimized completion pill overlaid only after scrolling past the full tracker
                androidx.compose.animation.AnimatedVisibility(
                    visible = showMiniTracker,
                    enter = slideInVertically(initialOffsetY = { -it }, animationSpec = tween(200)) + fadeIn(tween(180)),
                    exit = slideOutVertically(targetOffsetY = { -it }, animationSpec = tween(160)) + fadeOut(tween(140)),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    DailyCompletionTrackerCard(
                        label = if (selectedDate == activeLogicalDate) "Today · ${workspace.label}" else "$dateStr · ${workspace.label}",
                        completedTasks = trackerTasks.first,
                        totalTasks = trackerTasks.second,
                        goalsDone = goalsDoneCount,
                        goalsTotal = goals.size,
                        minimized = true,
                        onExpandClick = { scope.launch { listState.animateScrollToItem(0) } }
                    )
                }
            }
        }
    }

    if (showFullCalendar) {
        FullCalendarBottomSheet(
            selectedDate = selectedDate,
            activeLogicalDate = activeLogicalDate,
            settings = settings,
            personalNotes = personalNotes,
            visualIndex = visualIndex,
            onSelectDate = onSelectDate,
            onOpenPinnedNotes = onOpenPinnedNotes,
            onDismiss = { showFullCalendar = false }
        )
    }

    if (showCategoryManager) {
        CategoryManagerDialog(
            categories = categories,
            onDismiss = { showCategoryManager = false },
            onUpsert = onUpsertCategory,
            onDelete = onDeleteCategory
        )
    }

    if (showAddTask) {
        val eTask = editingTask
        val eSubs = if (eTask != null) subtasks.filter { it.taskId == eTask.id } else emptyList()
        AddEditTaskDialog(
            workspace = workspace,
            selectedDate = selectedDate,
            categories = categories,
            existingTask = eTask,
            existingSubtasks = eSubs,
            onDismiss = { showAddTask = false },
            onSave = { t, subs, isNew ->
                onSaveTask(t, subs, isNew)
                showAddTask = false
            }
        )
    }

    val dTask = delayingTask
    if (dTask != null) {
        DelayItemDialog(
            title = dTask.title,
            initialDate = dTask.scheduledDate ?: dateStr,
            onDismiss = { delayingTask = null },
            onConfirm = { reason, newDate ->
                onDelayTask(dTask, reason, newDate)
                delayingTask = null
            }
        )
    }

    val sTask = schedulingTask
    if (sTask != null) {
        var targetDate by remember { mutableStateOf(dateStr) }
        AlertDialog(
            onDismissRequest = { schedulingTask = null },
            title = { Text("Schedule Task") },
            text = {
                NexaDatePickerField(
                    label = "Target Date",
                    selectedDate = targetDate,
                    onDateSelected = { targetDate = it }
                )
            },
            confirmButton = {
                Button(onClick = {
                    onScheduleUnscheduled(sTask, targetDate)
                    schedulingTask = null
                }) { Text("Schedule") }
            },
            dismissButton = {
                TextButton(onClick = { schedulingTask = null }) { Text("Cancel") }
            }
        )
    }

    val cTask = colorPickerTask
    if (cTask != null) {
        ColorPickerDialog(
            title = "Task Card Color",
            initialHex = cTask.customFillHex,
            allowClear = true,
            onDismiss = { colorPickerTask = null },
            onSelect = { hex ->
                onUpdateCustomFill(cTask, hex)
                colorPickerTask = null
            }
        )
    }

    val hTask = historyTask
    if (hTask != null) {
        TaskHistoryBottomSheet(
            taskTitle = hTask.title,
            entries = taskHistory.filter { it.taskId == hTask.id },
            onDismiss = { historyTask = null }
        )
    }

    if (showAddAnchor) {
        var label by remember { mutableStateOf("") }
        var timeText by remember { mutableStateOf("09:00") }
        AlertDialog(
            onDismissRequest = { showAddAnchor = false },
            title = { Text("Log Daily Anchor") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = label,
                        onValueChange = { label = it },
                        label = { Text("Label (e.g. Coming Home)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    NexaTimePickerField(
                        label = "Anchor Time",
                        selectedTime = timeText,
                        onTimeSelected = { timeText = it }
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = label.isNotBlank(),
                    onClick = {
                        onAddAnchor(dateStr, label, timeText)
                        showAddAnchor = false
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showAddAnchor = false }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
private fun TaskCard(
    ui: TaskUiModel,
    dateStr: String,
    isReadOnly: Boolean,
    settings: NexaSettings,
    isCardExpanded: Boolean,
    isSubtasksExpanded: Boolean,
    isDayNoteExpanded: Boolean,
    onToggleCardExpanded: () -> Unit,
    onToggleSubtasksExpanded: () -> Unit,
    onToggleDayNoteExpanded: () -> Unit,
    onToggleComplete: (Boolean) -> Unit,
    onToggleSubtask: (SubtaskEntity) -> Unit,
    onUpdateSubtasksList: (List<SubtaskEntity>, String) -> Unit,
    onTogglePin: () -> Unit,
    onLongClickColor: () -> Unit,
    onEdit: () -> Unit,
    onDelay: () -> Unit,
    onShowHistory: () -> Unit,
    onDelete: () -> Unit,
    onUpdateDayNote: (String) -> Unit
) {
    val g = LocalNexaGlass.current
    val customBg = ColorUtils.parseHexOrNull(ui.entity.customFillHex)
    val rolloverColor = ColorUtils.parseHex(settings.rolloverColorHex, Color(0xFFFF6B00))

    val useGlassDefault = customBg == null && ui.entity.delayCount == 0 && !ui.entity.isRolledOver
    val cardBg = when {
        customBg != null -> customBg
        ui.entity.delayCount > 0 -> g.delayedSurface
        ui.entity.isRolledOver -> g.rolledSurface
        else -> Color.Transparent
    }
    val contentColor = when {
        customBg != null -> ColorUtils.contrastContentColor(customBg)
        else -> MaterialTheme.colorScheme.onSurface
    }
    val accentBorder = when {
        ui.entity.delayCount > 0 -> g.delayedBorder
        ui.entity.isRolledOver -> g.rolledBorder
        ui.isCompletedOnDate -> g.neonMint.copy(alpha = 0.55f)
        ui.entity.isPinned -> g.neonCyan
        else -> null
    }

    val triState = when {
        ui.isCompletedOnDate -> ToggleableState.On
        ui.isPartiallyCompleted -> ToggleableState.Indeterminate
        else -> ToggleableState.Off
    }

    var dayNoteDraft by remember(ui.entity.id, dateStr) { mutableStateOf(ui.dayNote) }
    var lastSyncedDayNote by remember(ui.entity.id, dateStr) { mutableStateOf(ui.dayNote) }
    LaunchedEffect(ui.dayNote, ui.entity.id, dateStr) {
        if (ui.dayNote != lastSyncedDayNote && dayNoteDraft == lastSyncedDayNote) {
            dayNoteDraft = ui.dayNote
            lastSyncedDayNote = ui.dayNote
        } else if (dayNoteDraft.isEmpty() && ui.dayNote.isNotEmpty()) {
            dayNoteDraft = ui.dayNote
            lastSyncedDayNote = ui.dayNote
        }
    }
    var editingSubtaskId by remember { mutableStateOf<String?>(null) }
    var editingSubtaskText by remember { mutableStateOf("") }

    val cardModifier = if (useGlassDefault) {
        Modifier
            .fillMaxWidth()
            .animateContentSize(tween(180))
            .nexaGlassPanel(shape = RoundedCornerShape(14.dp), accentBorder = accentBorder)
            .combinedClickable(
                onClick = onToggleCardExpanded,
                onLongClick = { if (!isReadOnly) onLongClickColor() }
            )
    } else {
        Modifier
            .fillMaxWidth()
            .animateContentSize(tween(180))
            .clip(RoundedCornerShape(14.dp))
            .background(cardBg)
            .border(1.dp, accentBorder ?: Color.White.copy(alpha = 0.16f), RoundedCornerShape(14.dp))
            .combinedClickable(
                onClick = onToggleCardExpanded,
                onLongClick = { if (!isReadOnly) onLongClickColor() }
            )
    }

    Surface(
        modifier = cardModifier,
        color = Color.Transparent,
        contentColor = contentColor
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = if (settings.isCompactDensity) 5.dp else 7.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TriStateCheckbox(
                    state = triState,
                    enabled = !isReadOnly,
                    onClick = { if (!isReadOnly) onToggleComplete(!ui.isCompletedOnDate) },
                    modifier = Modifier.size(30.dp)
                )
                Spacer(Modifier.width(4.dp))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = ui.entity.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = if (isCardExpanded) 4 else 1,
                        overflow = TextOverflow.Ellipsis,
                        textDecoration = if (ui.isCompletedOnDate) TextDecoration.LineThrough else TextDecoration.None
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        val typeLabel = when (ui.entity.taskType) {
                            "FREQUENT" -> "Every ${ui.entity.recurrenceCycleDays ?: 2}d"
                            "MULTI_DAY" -> "Day ${ui.multiDayIndex ?: 1}/${ui.multiDayTotal ?: 1}"
                            else -> ui.entity.taskType.replace("_", " ")
                        }
                        SmallTag(typeLabel, contentColor)
                        val schedDate = ui.entity.scheduledDate
                        if (schedDate != null && schedDate != dateStr) {
                            SmallTag(schedDate, contentColor)
                        }
                        SmallTag(ui.category?.name ?: "General", contentColor)
                        SmallTag(ui.entity.urgency, ColorUtils.urgencyColor(ui.entity.urgency))
                        if (ui.entity.timeWindow.isNotBlank() && ui.entity.timeWindow != "Anytime") {
                            SmallTag(ui.entity.timeWindow, contentColor)
                        }
                        val st = ui.entity.startTime
                        val et = ui.entity.endTime
                        if (!st.isNullOrBlank()) {
                            val span = if (!et.isNullOrBlank()) "$st–$et" else st
                            SmallTag(span, contentColor)
                        }
                        val due = ui.entity.deadlineTime
                        if (!due.isNullOrBlank()) {
                            SmallTag("Due $due", g.neonAmber)
                        }
                        if (ui.entity.isRolledOver) {
                            val from = ui.entity.originalDate?.let { " $it" }.orEmpty()
                            SmallTag("Rolled$from", rolloverColor)
                        }
                        if (ui.entity.delayCount > 0) {
                            val reason = ui.entity.delayReason?.takeIf { isCardExpanded && it.isNotBlank() }?.let { ": $it" }.orEmpty()
                            SmallTag("Delayed ×${ui.entity.delayCount}$reason", Color(0xFFFCA5A5))
                        }
                        if (ui.subtasks.isNotEmpty()) {
                            Surface(
                                color = g.neonCyan.copy(alpha = if (g.isDark) 0.16f else 0.12f),
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier
                                    .border(0.5.dp, g.neonCyan.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
                                    .clickable { onToggleSubtasksExpanded() }
                            ) {
                                Text(
                                    text = "${if (isSubtasksExpanded) "−" else "+"} Sub ${ui.completedSubtasksCount}/${ui.subtasks.size}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (customBg != null) contentColor else g.neonCyan,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                        if (ui.dayNote.isNotBlank()) {
                            Surface(
                                color = g.neonIndigo.copy(alpha = if (g.isDark) 0.18f else 0.12f),
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier
                                    .border(0.5.dp, g.neonIndigo.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
                                    .clickable { onToggleDayNoteExpanded() }
                            ) {
                                Text(
                                    text = "Note •",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (customBg != null) contentColor else g.neonIndigo,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                }
                if (!isReadOnly && ui.entity.isPinned) {
                    IconButton(onClick = onTogglePin, modifier = Modifier.size(26.dp)) {
                        Icon(
                            Icons.Default.PushPin,
                            contentDescription = "Unpin",
                            tint = if (customBg != null) contentColor else g.neonCyan,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
                Icon(
                    imageVector = if (isCardExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = if (isCardExpanded) "Collapse task" else "Expand task",
                    tint = contentColor.copy(alpha = 0.6f),
                    modifier = Modifier.size(18.dp)
                )
            }

            // Collapsible Subtasks (toggled via Sub X/Y chip)
            if (ui.subtasks.isNotEmpty()) {
                AnimatedVisibility(visible = isSubtasksExpanded) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(contentColor.copy(alpha = 0.06f))
                            .padding(6.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Subtasks (${ui.completedSubtasksCount}/${ui.subtasks.size})",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            IconButton(onClick = onToggleSubtasksExpanded, modifier = Modifier.size(22.dp)) {
                                Icon(Icons.Default.Remove, contentDescription = "Collapse subtasks", modifier = Modifier.size(14.dp))
                            }
                        }
                        ui.subtasks.forEachIndexed { idx, sub ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = sub.isCompleted,
                                    enabled = !isReadOnly,
                                    onCheckedChange = { if (!isReadOnly) onToggleSubtask(sub) },
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                if (editingSubtaskId == sub.id) {
                                    OutlinedTextField(
                                        value = editingSubtaskText,
                                        onValueChange = { editingSubtaskText = it },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(onClick = {
                                        if (editingSubtaskText.isNotBlank()) {
                                            val updated = ui.subtasks.map {
                                                if (it.id == sub.id) it.copy(title = editingSubtaskText.trim()) else it
                                            }
                                            onUpdateSubtasksList(updated, "Renamed subtask")
                                        }
                                        editingSubtaskId = null
                                    }) { Text("OK") }
                                } else {
                                    Text(
                                        text = sub.title,
                                        style = MaterialTheme.typography.bodySmall,
                                        textDecoration = if (sub.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable(enabled = !isReadOnly) {
                                                editingSubtaskId = sub.id
                                                editingSubtaskText = sub.title
                                            }
                                    )
                                }
                                if (!isReadOnly) {
                                    IconButton(
                                        enabled = idx > 0,
                                        onClick = {
                                            val mutable = ui.subtasks.toMutableList()
                                            val moved = mutable.removeAt(idx)
                                            mutable.add(idx - 1, moved)
                                            onUpdateSubtasksList(mutable, "Reordered subtask")
                                        },
                                        modifier = Modifier.size(22.dp)
                                    ) {
                                        Icon(Icons.Default.ArrowUpward, contentDescription = "Move Up", modifier = Modifier.size(13.dp))
                                    }
                                    IconButton(
                                        enabled = idx < ui.subtasks.lastIndex,
                                        onClick = {
                                            val mutable = ui.subtasks.toMutableList()
                                            val moved = mutable.removeAt(idx)
                                            mutable.add(idx + 1, moved)
                                            onUpdateSubtasksList(mutable, "Reordered subtask")
                                        },
                                        modifier = Modifier.size(22.dp)
                                    ) {
                                        Icon(Icons.Default.ArrowDownward, contentDescription = "Move Down", modifier = Modifier.size(13.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Day Note Editor (only visible when user taps Note • or Day Note action)
            AnimatedVisibility(visible = isDayNoteExpanded) {
                OutlinedTextField(
                    value = dayNoteDraft,
                    onValueChange = { txt ->
                        if (!isReadOnly) {
                            dayNoteDraft = txt
                            onUpdateDayNote(txt)
                        }
                    },
                    enabled = !isReadOnly,
                    label = { Text("Day Note ($dateStr)") },
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Action row hidden until user clicks the task card
            AnimatedVisibility(visible = isCardExpanded) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onToggleDayNoteExpanded,
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                        modifier = Modifier.height(30.dp)
                    ) {
                        Text(if (ui.dayNote.isNotBlank()) "Day Note •" else "Day Note", style = MaterialTheme.typography.labelSmall, color = contentColor)
                    }
                    TextButton(
                        onClick = onShowHistory,
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                        modifier = Modifier.height(30.dp)
                    ) {
                        Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(13.dp), tint = contentColor)
                        Spacer(Modifier.width(2.dp))
                        Text("History", style = MaterialTheme.typography.labelSmall, color = contentColor)
                    }
                    if (!isReadOnly) {
                        TextButton(
                            onClick = onTogglePin,
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                            modifier = Modifier.height(30.dp)
                        ) {
                            Icon(Icons.Default.PushPin, contentDescription = null, modifier = Modifier.size(13.dp), tint = contentColor)
                            Spacer(Modifier.width(2.dp))
                            Text(if (ui.entity.isPinned) "Unpin" else "Pin", style = MaterialTheme.typography.labelSmall, color = contentColor)
                        }
                        TextButton(
                            onClick = onLongClickColor,
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                            modifier = Modifier.height(30.dp)
                        ) {
                            Icon(Icons.Default.Palette, contentDescription = null, modifier = Modifier.size(13.dp), tint = contentColor)
                            Spacer(Modifier.width(2.dp))
                            Text("Color", style = MaterialTheme.typography.labelSmall, color = contentColor)
                        }
                        TextButton(
                            onClick = onDelay,
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                            modifier = Modifier.height(30.dp)
                        ) {
                            Icon(Icons.Default.Schedule, contentDescription = null, modifier = Modifier.size(13.dp), tint = contentColor)
                            Spacer(Modifier.width(2.dp))
                            Text("Delay", style = MaterialTheme.typography.labelSmall, color = contentColor)
                        }
                        IconButton(onClick = onEdit, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit", tint = contentColor, modifier = Modifier.size(16.dp))
                        }
                        IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = contentColor, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SmallTag(text: String, color: Color) {
    val g = LocalNexaGlass.current
    Surface(
        color = color.copy(alpha = if (g.isDark) 0.16f else 0.12f),
        shape = RoundedCornerShape(5.dp),
        modifier = Modifier.border(0.5.dp, color.copy(alpha = if (g.isDark) 0.34f else 0.24f), RoundedCornerShape(5.dp))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
        )
    }
}

@Composable
private fun SwipeToRollNextDayBox(
    enabled: Boolean,
    onRollNextDay: () -> Unit,
    content: @Composable () -> Unit
) {
    val g = LocalNexaGlass.current
    var dragOffsetX by remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    val animatedOffset by androidx.compose.animation.core.animateFloatAsState(
        targetValue = dragOffsetX,
        animationSpec = androidx.compose.animation.core.spring(stiffness = 480f),
        label = "swipe_roll_next_day"
    )
    val triggerThresholdPx = 170f

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
    ) {
        if (animatedOffset > 6f) {
            Row(
                modifier = Modifier
                    .matchParentSize()
                    .background(g.rolledSurface)
                    .border(1.dp, g.rolledBorder, RoundedCornerShape(14.dp))
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Start
            ) {
                Icon(
                    imageVector = Icons.Default.Schedule,
                    contentDescription = "Roll to next day",
                    tint = if (animatedOffset >= triggerThresholdPx) g.neonAmber else g.subtleText,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (animatedOffset >= triggerThresholdPx) "Release → Next Day" else "Slide → Next Day",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (animatedOffset >= triggerThresholdPx) g.neonAmber else g.subtleText
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(animatedOffset.toInt(), 0) }
                .then(
                    if (enabled) {
                        Modifier.pointerInput(Unit) {
                            detectHorizontalDragGestures(
                                onHorizontalDrag = { _, dragAmount ->
                                    val next = dragOffsetX + dragAmount
                                    // Allow left-to-right slide only (positive X)
                                    dragOffsetX = next.coerceIn(0f, 260f)
                                },
                                onDragEnd = {
                                    if (dragOffsetX >= triggerThresholdPx) {
                                        onRollNextDay()
                                    }
                                    dragOffsetX = 0f
                                },
                                onDragCancel = {
                                    dragOffsetX = 0f
                                }
                            )
                        }
                    } else Modifier
                )
        ) {
            content()
        }
    }
}
