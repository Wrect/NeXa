package com.nexa.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexa.app.data.db.CategoryEntity
import com.nexa.app.data.db.DailyAnchorEntity
import com.nexa.app.data.db.SubtaskEntity
import com.nexa.app.data.db.TaskCompletionEntity
import com.nexa.app.data.db.TaskEntity
import com.nexa.app.data.repository.NexaRepository
import com.nexa.app.domain.LogicalDayEngine
import com.nexa.app.domain.TaskType
import com.nexa.app.domain.UrgencyLevel
import com.nexa.app.domain.WorkspaceType
import com.nexa.app.ui.components.CategoryManagerDialog
import com.nexa.app.ui.components.ColorPickerDialog
import com.nexa.app.ui.components.CompactBadge
import com.nexa.app.ui.components.DelayItemDialog
import com.nexa.app.ui.components.SectionHeaderRow
import com.nexa.app.ui.components.TaskHistoryBottomSheet
import com.nexa.app.ui.components.UrgencyChip
import com.nexa.app.ui.components.formatPrettyDate
import com.nexa.app.ui.theme.LocalNexaColors
import com.nexa.app.ui.theme.NexaColorUtils
import com.nexa.app.ui.viewmodel.NexaUiState
import com.nexa.app.ui.viewmodel.NexaViewModel
import com.nexa.app.ui.viewmodel.TaskFilterState
import java.time.LocalDate

@Composable
fun TasksScreen(
    uiState: NexaUiState,
    workspace: WorkspaceType,
    selectedDate: LocalDate,
    filter: TaskFilterState,
    viewModel: NexaViewModel,
    onRequestEditTask: (TaskEntity) -> Unit
) {
    val nexa = LocalNexaColors.current
    val dateStr = LogicalDayEngine.formatDate(selectedDate)
    val isPastLocked = LogicalDayEngine.isPastLogicalDay(selectedDate)
    val settings = uiState.settings
    val cardPad = if (settings.isCompactDensity) 8.dp else 12.dp

    val categoriesMap = remember(uiState.categories) { uiState.categories.associateBy { it.id } }
    val subtasksByTask = remember(uiState.subtasks) { uiState.subtasks.groupBy { it.taskId } }
    val completionsForDate = remember(uiState.completions, dateStr) {
        uiState.completions.filter { it.date == dateStr }.associateBy { it.taskId }
    }
    val dayNotesForDate = remember(uiState.taskDayNotes, dateStr) {
        uiState.taskDayNotes.filter { it.date == dateStr }.associateBy { it.taskId }
    }

    // Track per-task expanded subtasks (hidden/minimized by default until user expands; minus button minimizes)
    val expandedSubtasks = remember { mutableStateMapOf<String, Boolean>() }
    val expandedNotes = remember { mutableStateMapOf<String, Boolean>() }

    var colorPickerTask by remember { mutableStateOf<TaskEntity?>(null) }
    var delayDialogTask by remember { mutableStateOf<TaskEntity?>(null) }
    var historyDialogTask by remember { mutableStateOf<TaskEntity?>(null) }
    var scheduleUnscheduledTask by remember { mutableStateOf<TaskEntity?>(null) }
    var showCategoryManager by remember { mutableStateOf(false) }
    var editingAnchor by remember { mutableStateOf<DailyAnchorEntity?>(null) }
    var showAddAnchor by remember { mutableStateOf(false) }
    var inlineSubtaskEdit by remember { mutableStateOf<Pair<TaskEntity, SubtaskEntity>?>(null) }

    // Filter tasks according to Unified Top Filter Tabs
    val filteredAllTasks = remember(uiState.tasks, workspace, selectedDate, filter, completionsForDate) {
        uiState.tasks.filter { task ->
            val wsOk = when (filter.workspaceScope) {
                "ALL" -> true
                "PERSONAL" -> task.workspace == WorkspaceType.PERSONAL.name
                "OFFICIAL" -> task.workspace == WorkspaceType.OFFICIAL.name
                else -> task.workspace == workspace.name
            }
            if (!wsOk) return@filter false

            val type = TaskType.fromString(task.taskType)
            if (filter.taskType != null && type != filter.taskType) return@filter false
            if (filter.categoryId != null && task.categoryId != filter.categoryId) return@filter false
            if (filter.urgency != null && UrgencyLevel.fromString(task.urgency) != filter.urgency) return@filter false
            if (filter.customColorHex != null && !task.customFillHex.equals(filter.customColorHex, ignoreCase = true)) return@filter false

            if (type != TaskType.UNSCHEDULED && filter.dateScope == "SELECTED_DAY") {
                if (!viewModel.repository.isTaskActiveOnDate(task, selectedDate)) return@filter false
            }

            val isDone = viewModel.repository.isTaskCompletedOnDate(task, completionsForDate[task.id])
            val statusOk = when (filter.status) {
                "PENDING" -> !isDone
                "DONE" -> isDone
                "ROLLED_OVER" -> task.isRolledOver
                "PINNED" -> task.isPinned
                else -> true
            }
            statusOk
        }.sortedWith(
            compareByDescending<TaskEntity> { it.isPinned }
                .thenByDescending { UrgencyLevel.fromString(it.urgency).sortWeight }
                .thenBy { it.sortOrder }
        )
    }

    val unscheduledTasks = remember(filteredAllTasks) {
        filteredAllTasks.filter { it.taskType == TaskType.UNSCHEDULED.name }
    }
    val datedTasks = remember(filteredAllTasks) {
        filteredAllTasks.filter { it.taskType != TaskType.UNSCHEDULED.name }
    }

    val dailyNoteKey = uiState.dailyNotes.firstOrNull {
        it.date == dateStr && it.workspace == workspace.name
    }?.content ?: ""
    var dailyNoteDraft by remember(dateStr, workspace, dailyNoteKey) { mutableStateOf(dailyNoteKey) }

    val anchorsForDate = remember(uiState.dailyAnchors, dateStr) {
        uiState.dailyAnchors.filter { it.logicalDate == dateStr }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // 1. Unified Top Filter Bar + Categories button
        item(key = "filter_bar") {
            TaskUnifiedFilterRow(
                filter = filter,
                categories = uiState.categories,
                onUpdate = { viewModel.updateTaskFilter(it) },
                onClear = { viewModel.clearTaskFilter() },
                onManageCategories = { showCategoryManager = true }
            )
        }

        // 2. Pinned Semi-Transparent Empty / Unscheduled Tasks Panel
        if (unscheduledTasks.isNotEmpty() || filter.taskType == TaskType.UNSCHEDULED) {
            item(key = "unscheduled_panel") {
                val accent = NexaColorUtils.parseHexColor(settings.unscheduledAccentHex)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = nexa.cardBg.copy(alpha = settings.unscheduledOpacity),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Default.PushPin, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
                                Text(
                                    text = "UNSCHEDULED / EMPTY TASKS (${unscheduledTasks.size})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text(
                                text = "Excluded from 12 AM alert",
                                fontSize = 10.sp,
                                color = nexa.textMuted
                            )
                        }

                        unscheduledTasks.forEach { task ->
                            TaskItemCard(
                                task = task,
                                category = categoriesMap[task.categoryId],
                                subtasks = subtasksByTask[task.id].orEmpty().sortedBy { it.sortOrder },
                                dayCompletion = completionsForDate[task.id],
                                dayNote = dayNotesForDate[task.id]?.content.orEmpty(),
                                selectedDate = selectedDate,
                                isPastLocked = isPastLocked,
                                rolloverColorHex = settings.rolloverColorHex,
                                rolloverIntensity = settings.rolloverTintIntensity,
                                cardPadding = cardPad,
                                repository = viewModel.repository,
                                isSubtasksExpanded = expandedSubtasks[task.id] == true,
                                isNoteExpanded = expandedNotes[task.id] == true,
                                onToggleSubtasksExpand = { expandedSubtasks[task.id] = !(expandedSubtasks[task.id] == true) },
                                onToggleNoteExpand = { expandedNotes[task.id] = !(expandedNotes[task.id] == true) },
                                onToggleComplete = { viewModel.toggleTaskCompletion(task) },
                                onToggleSubtask = { st -> viewModel.toggleSubtask(task, st) },
                                onEditSubtask = { st -> inlineSubtaskEdit = task to st },
                                onReorderSubtask = { stId, dir -> viewModel.reorderSubtask(task, stId, dir) },
                                onLongPressColor = { if (!isPastLocked) colorPickerTask = task },
                                onTogglePin = { viewModel.toggleTaskPin(task) },
                                onDelay = { delayDialogTask = task },
                                onScheduleUnscheduled = { scheduleUnscheduledTask = task },
                                onEdit = { onRequestEditTask(task) },
                                onDelete = { viewModel.deleteTask(task) },
                                onShowHistory = { historyDialogTask = task },
                                onSaveDayNote = { txt -> viewModel.saveTaskDayNote(task.id, txt) }
                            )
                        }
                    }
                }
            }
        }

        // 3. Flexible Daily Anchors (Personal Workspace)
        if (workspace == WorkspaceType.PERSONAL) {
            item(key = "anchors_card") {
                Surface(
                    shape = RoundedCornerShape(11.dp),
                    color = nexa.cardBg,
                    border = BorderStroke(1.dp, nexa.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("FLEXIBLE DAILY ANCHORS", style = MaterialTheme.typography.labelMedium, color = nexa.textMuted)
                            if (!isPastLocked) {
                                TextButton(onClick = { showAddAnchor = true }) {
                                    Text("+ Anchor", fontSize = 11.5.sp)
                                }
                            }
                        }
                        if (anchorsForDate.isEmpty()) {
                            Text(
                                "Log dynamic times like \"Coming Home\" without rigid deadlines.",
                                fontSize = 11.5.sp,
                                color = nexa.textDim
                            )
                        } else {
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                anchorsForDate.forEach { anchor ->
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = nexa.elevatedBg,
                                        border = BorderStroke(1.dp, nexa.borderStrong),
                                        modifier = Modifier.clickable(enabled = !isPastLocked) { editingAnchor = anchor }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Text("${anchor.label}:", fontSize = 12.sp, color = nexa.textMuted)
                                            Text(anchor.timeText, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Dated Tasks Section
        item(key = "dated_header") {
            SectionHeaderRow(
                title = if (workspace == WorkspaceType.OFFICIAL) "Official Schedule" else "Scheduled Tasks",
                countText = "${datedTasks.size}"
            )
        }

        if (datedTasks.isEmpty()) {
            item(key = "empty_tasks") {
                Surface(
                    shape = RoundedCornerShape(11.dp),
                    color = nexa.cardBg,
                    border = BorderStroke(1.dp, nexa.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "No tasks scheduled for ${formatPrettyDate(dateStr)}",
                            color = nexa.textMuted,
                            fontSize = 13.sp
                        )
                        Text(
                            text = "Tap + to create a task, or press & hold any card to apply custom colors.",
                            color = nexa.textDim,
                            fontSize = 11.5.sp
                        )
                    }
                }
            }
        } else {
            items(datedTasks, key = { it.id }) { task ->
                TaskItemCard(
                    task = task,
                    category = categoriesMap[task.categoryId],
                    subtasks = subtasksByTask[task.id].orEmpty().sortedBy { it.sortOrder },
                    dayCompletion = completionsForDate[task.id],
                    dayNote = dayNotesForDate[task.id]?.content.orEmpty(),
                    selectedDate = selectedDate,
                    isPastLocked = isPastLocked,
                    rolloverColorHex = settings.rolloverColorHex,
                    rolloverIntensity = settings.rolloverTintIntensity,
                    cardPadding = cardPad,
                    repository = viewModel.repository,
                    isSubtasksExpanded = expandedSubtasks[task.id] == true,
                    isNoteExpanded = expandedNotes[task.id] == true,
                    onToggleSubtasksExpand = { expandedSubtasks[task.id] = !(expandedSubtasks[task.id] == true) },
                    onToggleNoteExpand = { expandedNotes[task.id] = !(expandedNotes[task.id] == true) },
                    onToggleComplete = { viewModel.toggleTaskCompletion(task) },
                    onToggleSubtask = { st -> viewModel.toggleSubtask(task, st) },
                    onEditSubtask = { st -> inlineSubtaskEdit = task to st },
                    onReorderSubtask = { stId, dir -> viewModel.reorderSubtask(task, stId, dir) },
                    onLongPressColor = { if (!isPastLocked) colorPickerTask = task },
                    onTogglePin = { viewModel.toggleTaskPin(task) },
                    onDelay = { delayDialogTask = task },
                    onScheduleUnscheduled = null,
                    onEdit = { onRequestEditTask(task) },
                    onDelete = { viewModel.deleteTask(task) },
                    onShowHistory = { historyDialogTask = task },
                    onSaveDayNote = { txt -> viewModel.saveTaskDayNote(task.id, txt) }
                )
            }
        }

        // 5. Daily Notes Box (100% separate from Personal Notes; ALWAYS EDITABLE even on past logical days!)
        item(key = "daily_notes_box") {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = nexa.cardBg,
                border = BorderStroke(1.dp, nexa.border),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 78.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Daily Notes · ${workspace.label} (${formatPrettyDate(dateStr)})",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = if (isPastLocked) "Editable on Past Days" else "Day-only log",
                            fontSize = 10.5.sp,
                            color = nexa.sage,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    OutlinedTextField(
                        value = dailyNoteDraft,
                        onValueChange = {
                            dailyNoteDraft = it
                            viewModel.saveDailyNote(it)
                        },
                        placeholder = { Text("Reflections & wrap-up for $dateStr (isolated from Personal Notes)...", fontSize = 12.5.sp) },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }

    // Dialogs
    colorPickerTask?.let { task ->
        ColorPickerDialog(
            title = "Custom Fill · ${task.title}",
            initialHex = task.customFillHex,
            onDismiss = { colorPickerTask = null },
            onSelect = { hex ->
                viewModel.setTaskFillColor(task, hex)
                colorPickerTask = null
            }
        )
    }

    delayDialogTask?.let { task ->
        DelayItemDialog(
            itemTitle = task.title,
            defaultNextDate = LogicalDayEngine.formatDate(selectedDate.plusDays(1)),
            onDismiss = { delayDialogTask = null },
            onConfirm = { reason, newDate ->
                viewModel.delayTask(task, reason, newDate)
                delayDialogTask = null
            }
        )
    }

    historyDialogTask?.let { task ->
        val entries = remember(uiState.taskHistory, task.id) {
            uiState.taskHistory.filter { it.taskId == task.id }.sortedByDescending { it.timestampEpochMs }
        }
        TaskHistoryBottomSheet(
            taskTitle = task.title,
            historyEntries = entries,
            onDismiss = { historyDialogTask = null }
        )
    }

    scheduleUnscheduledTask?.let { task ->
        var dateInput by remember { mutableStateOf(dateStr) }
        AlertDialog(
            onDismissRequest = { scheduleUnscheduledTask = null },
            title = { Text("Schedule Task") },
            text = {
                OutlinedTextField(
                    value = dateInput,
                    onValueChange = { dateInput = it },
                    label = { Text("Target Date (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.scheduleUnscheduledTask(task, dateInput.trim())
                        scheduleUnscheduledTask = null
                    },
                    enabled = LogicalDayEngine.parseDate(dateInput) != null
                ) { Text("Assign Date") }
            },
            dismissButton = {
                TextButton(onClick = { scheduleUnscheduledTask = null }) { Text("Cancel") }
            }
        )
    }

    if (showCategoryManager) {
        CategoryManagerDialog(
            categories = uiState.categories,
            onDismiss = { showCategoryManager = false },
            onSave = { id, name, hex -> viewModel.saveCategory(id, name, hex) },
            onDelete = { id -> viewModel.deleteCategory(id) }
        )
    }

    if (showAddAnchor || editingAnchor != null) {
        val current = editingAnchor
        var label by remember(current) { mutableStateOf(current?.label ?: "") }
        var timeText by remember(current) { mutableStateOf(current?.timeText ?: "") }
        AlertDialog(
            onDismissRequest = { showAddAnchor = false; editingAnchor = null },
            title = { Text(if (current == null) "Add Daily Anchor" else "Edit Anchor") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text("Label (e.g. Coming Home)") }, singleLine = true)
                    OutlinedTextField(value = timeText, onValueChange = { timeText = it }, label = { Text("Flexible Time (e.g. 6:45 PM)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.saveDailyAnchor(current?.id, label, timeText)
                        showAddAnchor = false
                        editingAnchor = null
                    },
                    enabled = label.isNotBlank()
                ) { Text("Save") }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (current != null) {
                        TextButton(onClick = {
                            viewModel.deleteDailyAnchor(current.id)
                            editingAnchor = null
                        }) { Text("Delete", color = nexa.coral) }
                    }
                    TextButton(onClick = { showAddAnchor = false; editingAnchor = null }) { Text("Cancel") }
                }
            }
        )
    }

    inlineSubtaskEdit?.let { (task, sub) ->
        var text by remember(sub.id) { mutableStateOf(sub.title) }
        AlertDialog(
            onDismissRequest = { inlineSubtaskEdit = null },
            title = { Text("Edit Subtask") },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("Subtask Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.editSubtaskTitle(task, sub, text)
                        inlineSubtaskEdit = null
                    },
                    enabled = text.isNotBlank()
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { inlineSubtaskEdit = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun TaskUnifiedFilterRow(
    filter: TaskFilterState,
    categories: List<CategoryEntity>,
    onUpdate: ((TaskFilterState) -> TaskFilterState) -> Unit,
    onClear: () -> Unit,
    onManageCategories: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (filter.hasActiveFilter) {
            FilterChip(
                selected = true,
                onClick = onClear,
                label = { Text("Clear", fontSize = 11.sp) },
                leadingIcon = { Icon(Icons.Default.Clear, contentDescription = null, modifier = Modifier.size(14.dp)) }
            )
        }
        FilterChip(
            selected = filter.status == "PENDING",
            onClick = { onUpdate { it.copy(status = if (it.status == "PENDING") "ALL" else "PENDING") } },
            label = { Text("Pending", fontSize = 11.sp) }
        )
        FilterChip(
            selected = filter.status == "DONE",
            onClick = { onUpdate { it.copy(status = if (it.status == "DONE") "ALL" else "DONE") } },
            label = { Text("Done", fontSize = 11.sp) }
        )
        FilterChip(
            selected = filter.status == "ROLLED_OVER",
            onClick = { onUpdate { it.copy(status = if (it.status == "ROLLED_OVER") "ALL" else "ROLLED_OVER") } },
            label = { Text("Rolled Over", fontSize = 11.sp) }
        )
        FilterChip(
            selected = filter.status == "PINNED",
            onClick = { onUpdate { it.copy(status = if (it.status == "PINNED") "ALL" else "PINNED") } },
            label = { Text("Pinned", fontSize = 11.sp) }
        )
        FilterChip(
            selected = filter.workspaceScope == "ALL",
            onClick = { onUpdate { it.copy(workspaceScope = if (it.workspaceScope == "ALL") "CURRENT" else "ALL") } },
            label = { Text("Both Workspaces", fontSize = 11.sp) }
        )
        FilterChip(
            selected = filter.dateScope == "ALL_DATES",
            onClick = { onUpdate { it.copy(dateScope = if (it.dateScope == "ALL_DATES") "SELECTED_DAY" else "ALL_DATES") } },
            label = { Text("All Dates", fontSize = 11.sp) }
        )
        listOf(TaskType.DAILY, TaskType.FREQUENT, TaskType.MULTI_DAY, TaskType.UNSCHEDULED).forEach { t ->
            FilterChip(
                selected = filter.taskType == t,
                onClick = { onUpdate { it.copy(taskType = if (it.taskType == t) null else t) } },
                label = { Text(t.label, fontSize = 11.sp) }
            )
        }
        UrgencyLevel.entries.forEach { u ->
            FilterChip(
                selected = filter.urgency == u,
                onClick = { onUpdate { it.copy(urgency = if (it.urgency == u) null else u) } },
                label = { Text(u.label, fontSize = 11.sp) }
            )
        }
        categories.forEach { cat ->
            FilterChip(
                selected = filter.categoryId == cat.id,
                onClick = { onUpdate { it.copy(categoryId = if (it.categoryId == cat.id) null else cat.id) } },
                label = { Text(cat.name, fontSize = 11.sp) }
            )
        }
        OutlinedButton(onClick = onManageCategories) {
            Text("Categories", fontSize = 11.sp)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
private fun TaskItemCard(
    task: TaskEntity,
    category: CategoryEntity?,
    subtasks: List<SubtaskEntity>,
    dayCompletion: TaskCompletionEntity?,
    dayNote: String,
    selectedDate: LocalDate,
    isPastLocked: Boolean,
    rolloverColorHex: String,
    rolloverIntensity: Float,
    cardPadding: androidx.compose.ui.unit.Dp,
    repository: NexaRepository,
    isSubtasksExpanded: Boolean,
    isNoteExpanded: Boolean,
    onToggleSubtasksExpand: () -> Unit,
    onToggleNoteExpand: () -> Unit,
    onToggleComplete: () -> Unit,
    onToggleSubtask: (SubtaskEntity) -> Unit,
    onEditSubtask: (SubtaskEntity) -> Unit,
    onReorderSubtask: (String, Int) -> Unit,
    onLongPressColor: () -> Unit,
    onTogglePin: () -> Unit,
    onDelay: () -> Unit,
    onScheduleUnscheduled: (() -> Unit)?,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onShowHistory: () -> Unit,
    onSaveDayNote: (String) -> Unit
) {
    val nexa = LocalNexaColors.current
    val taskType = TaskType.fromString(task.taskType)
    val urgency = UrgencyLevel.fromString(task.urgency)
    val isRecurring = taskType == TaskType.DAILY || taskType == TaskType.FREQUENT

    val subStateMap = remember(dayCompletion, subtasks, isRecurring) {
        if (isRecurring) {
            repository.decodeSubtaskMap(dayCompletion?.subtaskStatesJson)
        } else {
            subtasks.associate { it.id to it.isCompleted }
        }
    }
    val subDoneCount = subtasks.count { subStateMap[it.id] == true }
    val isPartial = subtasks.isNotEmpty() && subDoneCount in 1 until subtasks.size
    val isCompleted = if (subtasks.isNotEmpty()) subDoneCount == subtasks.size else repository.isTaskCompletedOnDate(task, dayCompletion)

    val rolloverAccent = NexaColorUtils.parseHexColor(rolloverColorHex, Color(0xFFFF6B00))
    val customFill = task.customFillHex?.let { NexaColorUtils.parseHexColor(it) }

    val cardBg = when {
        customFill != null -> customFill
        task.isRolledOver -> rolloverAccent.copy(alpha = rolloverIntensity)
        task.delayCount > 0 -> nexa.delayedBg
        else -> nexa.cardBg
    }
    val borderColor = when {
        task.isRolledOver -> rolloverAccent
        task.delayCount > 0 -> nexa.delayedBorder
        taskType == TaskType.FREQUENT -> nexa.freqBorder
        else -> nexa.border
    }
    val primaryText = when {
        customFill != null -> NexaColorUtils.readableForeground(customFill)
        task.delayCount > 0 && !task.isRolledOver -> nexa.delayedText
        else -> MaterialTheme.colorScheme.onSurface
    }
    val mutedText = when {
        customFill != null -> NexaColorUtils.readableMutedForeground(customFill)
        task.delayCount > 0 && !task.isRolledOver -> Color(0xFFC5CEE0)
        else -> nexa.textMuted
    }

    // Multi-Day Progress Tag ("Day 2/5")
    val multiDayTag = remember(task, selectedDate) {
        if (taskType == TaskType.MULTI_DAY) {
            val s = LogicalDayEngine.parseDate(task.startDate)
            val e = LogicalDayEngine.parseDate(task.endDate)
            if (s != null && e != null && !e.isBefore(s)) {
                val total = (LogicalDayEngine.daysBetween(s, e) + 1L).coerceAtLeast(1L)
                val current = (LogicalDayEngine.daysBetween(s, selectedDate) + 1L).coerceIn(1L, total)
                "Day $current/$total"
            } else "Multi-Day"
        } else null
    }

    var noteDraft by remember(task.id, dayNote) { mutableStateOf(dayNote) }

    Surface(
        shape = RoundedCornerShape(11.dp),
        color = cardBg,
        border = BorderStroke(if (task.isRolledOver) 1.5.dp else 1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = {},
                onLongClick = onLongPressColor
            )
    ) {
        Column(modifier = Modifier.padding(cardPadding), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Parent Checkbox (Supports Checked, Unchecked, and Partial Indeterminate '−')
                Box(
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .size(22.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            when {
                                isCompleted -> MaterialTheme.colorScheme.primary
                                isPartial -> MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                                else -> Color.Transparent
                            }
                        )
                        .border(
                            1.5.dp,
                            if (isCompleted || isPartial) MaterialTheme.colorScheme.primary else mutedText,
                            RoundedCornerShape(6.dp)
                        )
                        .clickable(enabled = !isPastLocked) { onToggleComplete() },
                    contentAlignment = Alignment.Center
                ) {
                    if (isCompleted) {
                        Icon(Icons.Default.Check, contentDescription = "Done", tint = Color.White, modifier = Modifier.size(14.dp))
                    } else if (isPartial) {
                        Icon(Icons.Default.Remove, contentDescription = "Partial", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                    }
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (task.isPinned) {
                            Icon(Icons.Default.PushPin, contentDescription = "Pinned", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(13.dp))
                        }
                        Text(
                            text = task.title,
                            color = if (isCompleted) mutedText else primaryText,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            textDecoration = if (isCompleted) TextDecoration.LineThrough else TextDecoration.None
                        )
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        CompactBadge(
                            text = if (taskType == TaskType.FREQUENT) "Every ${task.recurrenceCycleDays}d" else taskType.label,
                            containerColor = if (taskType == TaskType.FREQUENT) nexa.freqBg else nexa.elevatedBg,
                            contentColor = if (taskType == TaskType.FREQUENT) nexa.freqText else nexa.textMuted
                        )
                        if (multiDayTag != null) {
                            CompactBadge(
                                text = multiDayTag,
                                containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                contentColor = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (category != null) {
                            CompactBadge(
                                text = category.name,
                                containerColor = nexa.elevatedBg,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                                dotColor = NexaColorUtils.parseHexColor(category.colorHex)
                            )
                        }
                        UrgencyChip(urgency = urgency)

                        if (!task.startTime.isNullOrBlank()) {
                            val timeLbl = if (!task.endTime.isNullOrBlank()) "${task.startTime}-${task.endTime}" else task.startTime
                            CompactBadge(text = timeLbl, containerColor = nexa.elevatedBg, contentColor = nexa.textMuted)
                        } else if (task.timeWindow != "Anytime" && taskType != TaskType.UNSCHEDULED) {
                            CompactBadge(text = task.timeWindow, containerColor = nexa.elevatedBg, contentColor = nexa.textMuted)
                        }

                        if (task.isRolledOver) {
                            CompactBadge(
                                text = "Rolled Over${task.originalDate?.let { " from $it" } ?: ""}",
                                containerColor = rolloverAccent,
                                contentColor = NexaColorUtils.readableForeground(rolloverAccent)
                            )
                        }

                        if (task.delayCount > 0 && !task.delayReason.isNullOrBlank()) {
                            CompactBadge(
                                text = "Delayed ×${task.delayCount}: ${task.delayReason}",
                                containerColor = Color(0xFF273043),
                                contentColor = Color(0xFFF1F5F9)
                            )
                        }

                        if (isPartial) {
                            CompactBadge(
                                text = "$subDoneCount/${subtasks.size} completed",
                                containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                                contentColor = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    // Collapsible Subtasks with Minus-Sign ('−') Minimize Button + Inline Edit + Reorder
                    if (subtasks.isNotEmpty()) {
                        if (!isSubtasksExpanded) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = nexa.elevatedBg.copy(alpha = 0.85f),
                                border = BorderStroke(1.dp, nexa.borderStrong),
                                modifier = Modifier
                                    .padding(top = 3.dp)
                                    .clickable { onToggleSubtasksExpand() }
                            ) {
                                Text(
                                    text = "+ Subtasks ($subDoneCount/${subtasks.size})",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        } else {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp)
                                    .border(1.dp, nexa.borderStrong, RoundedCornerShape(8.dp))
                                    .padding(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Subtasks ($subDoneCount/${subtasks.size})",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = mutedText
                                    )
                                    // Dedicated Small Minus-Sign Minimize Toggle Button
                                    Surface(
                                        shape = RoundedCornerShape(5.dp),
                                        color = nexa.elevatedBg,
                                        border = BorderStroke(1.dp, nexa.borderStrong),
                                        modifier = Modifier
                                            .size(width = 24.dp, height = 22.dp)
                                            .clickable { onToggleSubtasksExpand() }
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                Icons.Default.Remove,
                                                contentDescription = "Minimize subtasks",
                                                modifier = Modifier.size(14.dp),
                                                tint = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }

                                subtasks.forEachIndexed { sIdx, st ->
                                    val stDone = subStateMap[st.id] == true
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(if (stDone) MaterialTheme.colorScheme.primary else Color.Transparent)
                                                .border(1.5.dp, if (stDone) MaterialTheme.colorScheme.primary else mutedText, RoundedCornerShape(4.dp))
                                                .clickable(enabled = !isPastLocked) { onToggleSubtask(st) },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (stDone) {
                                                Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(11.dp))
                                            }
                                        }
                                        Text(
                                            text = st.title,
                                            fontSize = 12.5.sp,
                                            color = if (stDone) mutedText else primaryText,
                                            textDecoration = if (stDone) TextDecoration.LineThrough else TextDecoration.None,
                                            modifier = Modifier
                                                .weight(1f)
                                                .clickable(enabled = !isPastLocked) { onEditSubtask(st) }
                                        )
                                        if (!isPastLocked) {
                                            if (sIdx > 0) {
                                                IconButton(onClick = { onReorderSubtask(st.id, -1) }, modifier = Modifier.size(22.dp)) {
                                                    Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Move up", modifier = Modifier.size(15.dp), tint = mutedText)
                                                }
                                            }
                                            if (sIdx < subtasks.lastIndex) {
                                                IconButton(onClick = { onReorderSubtask(st.id, 1) }, modifier = Modifier.size(22.dp)) {
                                                    Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Move down", modifier = Modifier.size(15.dp), tint = mutedText)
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

            // Action Controls Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SmallActionPill(
                    text = if (dayNote.isNotBlank()) "Day Note •" else "Day Note",
                    textColor = mutedText,
                    onClick = onToggleNoteExpand
                )
                SmallActionPill(text = "Show History", textColor = mutedText, onClick = onShowHistory)

                if (!isPastLocked) {
                    if (onScheduleUnscheduled != null) {
                        SmallActionPill(text = "Schedule", textColor = MaterialTheme.colorScheme.primary, onClick = onScheduleUnscheduled)
                    }
                    SmallActionPill(text = "Delay", textColor = mutedText, onClick = onDelay)
                    SmallActionPill(text = if (task.isPinned) "Unpin" else "Pin", textColor = mutedText, onClick = onTogglePin)
                    SmallActionPill(text = "Color", textColor = mutedText, onClick = onLongPressColor)
                    SmallActionPill(text = "Edit", textColor = mutedText, onClick = onEdit)
                    SmallActionPill(text = "Delete", textColor = nexa.coral, onClick = onDelete)
                }
            }

            // Day-Specific Task Note Drawer (Strictly scoped to selectedDate)
            if (isNoteExpanded) {
                OutlinedTextField(
                    value = noteDraft,
                    onValueChange = {
                        if (!isPastLocked) {
                            noteDraft = it
                            onSaveDayNote(it)
                        }
                    },
                    readOnly = isPastLocked,
                    label = { Text("Task Note for ${LogicalDayEngine.formatDate(selectedDate)} only") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun SmallActionPill(
    text: String,
    textColor: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, textColor.copy(alpha = 0.35f)),
        modifier = Modifier.clickable { onClick() }
    ) {
        Text(
            text = text,
            color = textColor,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        )
    }
}
