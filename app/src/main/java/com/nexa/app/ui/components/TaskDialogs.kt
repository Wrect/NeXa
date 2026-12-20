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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexa.app.data.db.CategoryEntity
import com.nexa.app.data.db.SubtaskEntity
import com.nexa.app.data.db.TaskEntity
import com.nexa.app.data.db.TaskHistoryEntity
import com.nexa.app.domain.LogicalDayEngine
import com.nexa.app.domain.TaskType
import com.nexa.app.domain.UrgencyLevel
import com.nexa.app.domain.WorkspaceType
import com.nexa.app.ui.theme.LocalNexaColors
import com.nexa.app.ui.theme.NexaColorUtils
import java.time.LocalDate

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun AddEditTaskDialog(
    workspace: WorkspaceType,
    selectedDate: LocalDate,
    existingTask: TaskEntity?,
    existingSubtasks: List<SubtaskEntity>,
    existingDayNote: String,
    categories: List<CategoryEntity>,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        taskType: TaskType,
        categoryId: String,
        urgency: UrgencyLevel,
        customFillHex: String?,
        isPinned: Boolean,
        scheduledDate: String?,
        startDate: String?,
        endDate: String?,
        timeWindow: String,
        startTime: String?,
        endTime: String?,
        deadlineTime: String?,
        recurrenceCycleDays: Int,
        subtasks: List<Pair<String?, String>>,
        dayNoteText: String
    ) -> Unit
) {
    val defaultDateStr = LogicalDayEngine.formatDate(selectedDate)
    var title by remember { mutableStateOf(existingTask?.title ?: "") }
    val allowedTypes = if (workspace == WorkspaceType.OFFICIAL) {
        listOf(TaskType.OFFICIAL, TaskType.MULTI_DAY, TaskType.UNSCHEDULED)
    } else {
        listOf(TaskType.NORMAL, TaskType.DAILY, TaskType.FREQUENT, TaskType.MULTI_DAY, TaskType.MILESTONE, TaskType.UNSCHEDULED)
    }
    var taskType by remember {
        mutableStateOf(
            existingTask?.let { TaskType.fromString(it.taskType) }
                ?: if (workspace == WorkspaceType.OFFICIAL) TaskType.OFFICIAL else TaskType.NORMAL
        )
    }
    var categoryId by remember { mutableStateOf(existingTask?.categoryId ?: "cat_general") }
    var urgency by remember { mutableStateOf(UrgencyLevel.fromString(existingTask?.urgency)) }
    var customFillHex by remember { mutableStateOf(existingTask?.customFillHex) }
    var isPinned by remember { mutableStateOf(existingTask?.isPinned ?: false) }
    var scheduledDate by remember { mutableStateOf(existingTask?.scheduledDate ?: defaultDateStr) }
    var startDate by remember { mutableStateOf(existingTask?.startDate ?: defaultDateStr) }
    var endDate by remember { mutableStateOf(existingTask?.endDate ?: LogicalDayEngine.formatDate(selectedDate.plusDays(2))) }
    var timeWindow by remember { mutableStateOf(existingTask?.timeWindow ?: "Anytime") }
    var startTime by remember { mutableStateOf(existingTask?.startTime ?: "") }
    var endTime by remember { mutableStateOf(existingTask?.endTime ?: "") }
    var deadlineTime by remember { mutableStateOf(existingTask?.deadlineTime ?: "") }
    var cycleDaysStr by remember { mutableStateOf((existingTask?.recurrenceCycleDays?.takeIf { it >= 2 } ?: 2).toString()) }
    var dayNote by remember { mutableStateOf(existingDayNote) }

    val draftSubtasks = remember {
        mutableStateListOf<Pair<String?, String>>().apply {
            existingSubtasks.sortedBy { it.sortOrder }.forEach { add(it.id to it.title) }
        }
    }
    var newSubtaskText by remember { mutableStateOf("") }
    var showColorPicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existingTask == null) "Add ${workspace.label} Task" else "Edit Task") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 490.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Task Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Task Type", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    allowedTypes.forEach { t ->
                        FilterChip(
                            selected = taskType == t,
                            onClick = { taskType = t },
                            label = { Text(t.label, fontSize = 11.5.sp) }
                        )
                    }
                }

                when (taskType) {
                    TaskType.UNSCHEDULED -> {
                        Text(
                            "Saved without date/time in the pinned Unscheduled section (excluded from 12:00 AM alert).",
                            style = MaterialTheme.typography.bodySmall,
                            color = LocalNexaColors.current.textMuted
                        )
                    }
                    TaskType.MULTI_DAY -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = startDate,
                                onValueChange = { startDate = it },
                                label = { Text("Start (YYYY-MM-DD)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = endDate,
                                onValueChange = { endDate = it },
                                label = { Text("End (YYYY-MM-DD)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Text(
                            "Single shared checkbox: checking this task off marks every day in the span complete.",
                            style = MaterialTheme.typography.bodySmall,
                            color = LocalNexaColors.current.textMuted
                        )
                    }
                    TaskType.FREQUENT -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = startDate,
                                onValueChange = { startDate = it },
                                label = { Text("Start Date") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = cycleDaysStr,
                                onValueChange = { cycleDaysStr = it.filter { ch -> ch.isDigit() }.take(2) },
                                label = { Text("Every N Days") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    TaskType.DAILY -> {
                        OutlinedTextField(
                            value = startDate,
                            onValueChange = { startDate = it },
                            label = { Text("Effective From (YYYY-MM-DD)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    else -> {
                        OutlinedTextField(
                            value = scheduledDate,
                            onValueChange = { scheduledDate = it },
                            label = { Text("Date (YYYY-MM-DD)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                if (workspace == WorkspaceType.OFFICIAL && taskType != TaskType.UNSCHEDULED) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(
                            value = startTime,
                            onValueChange = { startTime = it },
                            label = { Text("Start HH:mm") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = endTime,
                            onValueChange = { endTime = it },
                            label = { Text("End") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = deadlineTime,
                            onValueChange = { deadlineTime = it },
                            label = { Text("Due") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else if (workspace == WorkspaceType.PERSONAL && taskType != TaskType.UNSCHEDULED) {
                    Text("Optional Time Window", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Anytime", "Morning", "Afternoon", "Evening").forEach { w ->
                            FilterChip(
                                selected = timeWindow == w,
                                onClick = { timeWindow = w },
                                label = { Text(w, fontSize = 11.5.sp) }
                            )
                        }
                    }
                }

                if (taskType != TaskType.UNSCHEDULED) {
                    Text("Category", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        categories.filter { it.id != "cat_unscheduled" }.forEach { cat ->
                            FilterChip(
                                selected = categoryId == cat.id,
                                onClick = { categoryId = cat.id },
                                label = { Text(cat.name, fontSize = 11.5.sp) }
                            )
                        }
                    }
                }

                Text("Urgency", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    UrgencyLevel.entries.forEach { u ->
                        FilterChip(
                            selected = urgency == u,
                            onClick = { urgency = u },
                            label = { Text(u.label, fontSize = 11.5.sp) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Pin to top", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = isPinned, onCheckedChange = { isPinned = it })
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Custom Card Fill", style = MaterialTheme.typography.bodyMedium)
                    OutlinedButton(onClick = { showColorPicker = true }) {
                        Text(customFillHex ?: "None")
                    }
                }

                // Subtasks Builder
                Text("Subtasks", style = MaterialTheme.typography.labelMedium)
                draftSubtasks.forEachIndexed { idx, (_, stTitle) ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("• $stTitle", modifier = Modifier.weight(1f), fontSize = 13.sp)
                        IconButton(onClick = { draftSubtasks.removeAt(idx) }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Default.Delete, contentDescription = "Remove subtask", modifier = Modifier.size(16.dp))
                        }
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = newSubtaskText,
                        onValueChange = { newSubtaskText = it },
                        label = { Text("Add subtask") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = {
                        if (newSubtaskText.isNotBlank()) {
                            draftSubtasks.add(null to newSubtaskText.trim())
                            newSubtaskText = ""
                        }
                    }) {
                        Icon(Icons.Default.Add, contentDescription = "Add")
                    }
                }

                OutlinedTextField(
                    value = dayNote,
                    onValueChange = { dayNote = it },
                    label = { Text("Day-Specific Task Note ($defaultDateStr only)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cycle = when (taskType) {
                        TaskType.DAILY -> 1
                        TaskType.FREQUENT -> (cycleDaysStr.toIntOrNull() ?: 2).coerceIn(2, 6)
                        else -> 0
                    }
                    onSave(
                        title,
                        taskType,
                        if (taskType == TaskType.UNSCHEDULED) "cat_unscheduled" else categoryId,
                        urgency,
                        customFillHex,
                        isPinned,
                        if (taskType == TaskType.NORMAL || taskType == TaskType.OFFICIAL || taskType == TaskType.MILESTONE) scheduledDate else null,
                        if (taskType == TaskType.MULTI_DAY || taskType == TaskType.DAILY || taskType == TaskType.FREQUENT) startDate else null,
                        if (taskType == TaskType.MULTI_DAY) endDate else null,
                        timeWindow,
                        startTime.ifBlank { null },
                        endTime.ifBlank { null },
                        deadlineTime.ifBlank { null },
                        cycle,
                        draftSubtasks.toList(),
                        dayNote
                    )
                },
                enabled = title.isNotBlank()
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )

    if (showColorPicker) {
        ColorPickerDialog(
            initialHex = customFillHex,
            onDismiss = { showColorPicker = false },
            onSelect = {
                customFillHex = it
                showColorPicker = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DelayItemDialog(
    itemTitle: String,
    defaultNextDate: String,
    onDismiss: () -> Unit,
    onConfirm: (reason: String, newDate: String) -> Unit
) {
    var reason by remember { mutableStateOf("") }
    var newDate by remember { mutableStateOf(defaultNextDate) }
    val quickTags = listOf("Schedule overrun", "Technical blocker", "Low energy", "Priority shift")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Delay & Reschedule") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(itemTitle, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Delay Reason (Required)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    quickTags.forEach { tag ->
                        FilterChip(
                            selected = reason == tag,
                            onClick = { reason = tag },
                            label = { Text(tag, fontSize = 11.sp) }
                        )
                    }
                }
                OutlinedTextField(
                    value = newDate,
                    onValueChange = { newDate = it },
                    label = { Text("New Target Date (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(reason.trim(), newDate.trim()) },
                enabled = reason.isNotBlank() && LogicalDayEngine.parseDate(newDate) != null
            ) {
                Text("Confirm Delay")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskHistoryBottomSheet(
    taskTitle: String,
    historyEntries: List<TaskHistoryEntity>,
    onDismiss: () -> Unit
) {
    val nexa = LocalNexaColors.current
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .heightIn(max = 440.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Audit History · $taskTitle", style = MaterialTheme.typography.titleMedium)
            }
            if (historyEntries.isEmpty()) {
                Text("No modifications recorded after task creation.", color = nexa.textMuted, fontSize = 13.sp)
            } else {
                historyEntries.forEach { entry ->
                    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(entry.fieldChanged, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            Text(formatEpochTimestamp(entry.timestampEpochMs), fontSize = 11.sp, color = nexa.textDim)
                        }
                        Text(
                            text = "${entry.oldValue}  →  ${entry.newValue}",
                            fontSize = 12.sp,
                            color = nexa.textMuted
                        )
                    }
                    HorizontalDivider(color = nexa.border)
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
fun CategoryManagerDialog(
    categories: List<CategoryEntity>,
    onDismiss: () -> Unit,
    onSave: (id: String?, name: String, colorHex: String) -> Unit,
    onDelete: (id: String) -> Unit
) {
    var editingId by remember { mutableStateOf<String?>(null) }
    var name by remember { mutableStateOf("") }
    var colorHex by remember { mutableStateOf("#6B96D6") }
    var showPicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Manage Custom Categories") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(if (editingId == null) "New Category" else "Rename Category") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(NexaColorUtils.parseHexColor(colorHex))
                            .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                            .clickable { showPicker = true }
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            onSave(editingId, name, colorHex)
                            editingId = null
                            name = ""
                        },
                        enabled = name.isNotBlank()
                    ) {
                        Text(if (editingId == null) "Add Category" else "Update")
                    }
                    if (editingId != null) {
                        TextButton(onClick = { editingId = null; name = "" }) { Text("Cancel Edit") }
                    }
                }
                HorizontalDivider()
                categories.forEach { cat ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(NexaColorUtils.parseHexColor(cat.colorHex))
                        )
                        Text(
                            text = if (cat.isSystem) "${cat.name} (System)" else cat.name,
                            modifier = Modifier.weight(1f),
                            fontSize = 13.sp
                        )
                        if (!cat.isSystem) {
                            IconButton(onClick = {
                                editingId = cat.id
                                name = cat.name
                                colorHex = cat.colorHex
                            }, modifier = Modifier.size(30.dp)) {
                                Icon(Icons.Default.Edit, contentDescription = "Rename", modifier = Modifier.size(16.dp))
                            }
                            IconButton(onClick = { onDelete(cat.id) }, modifier = Modifier.size(30.dp)) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete", modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done") }
        }
    )

    if (showPicker) {
        ColorPickerDialog(
            title = "Category Color",
            initialHex = colorHex,
            allowClear = false,
            onDismiss = { showPicker = false },
            onSelect = {
                if (it != null) colorHex = it
                showPicker = false
            }
        )
    }
}
