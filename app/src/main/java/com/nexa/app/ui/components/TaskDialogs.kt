package com.nexa.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.unit.dp
import com.nexa.app.data.db.CategoryEntity
import com.nexa.app.data.db.SubtaskEntity
import com.nexa.app.data.db.TaskEntity
import com.nexa.app.domain.Urgency
import com.nexa.app.domain.Workspace
import java.time.LocalDate
import java.util.UUID

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddEditTaskDialog(
    workspace: Workspace,
    selectedDate: LocalDate,
    categories: List<CategoryEntity>,
    existingTask: TaskEntity? = null,
    existingSubtasks: List<SubtaskEntity> = emptyList(),
    onDismiss: () -> Unit,
    onSave: (TaskEntity, List<SubtaskEntity>, Boolean) -> Unit
) {
    val isNew = existingTask == null
    var title by remember { mutableStateOf(existingTask?.title ?: "") }
    var taskType by remember {
        mutableStateOf(
            existingTask?.taskType ?: if (workspace == Workspace.OFFICIAL) "OFFICIAL" else "NORMAL"
        )
    }
    var categoryId by remember { mutableStateOf(existingTask?.categoryId ?: "cat_general") }
    var urgency by remember { mutableStateOf(existingTask?.urgency ?: Urgency.MEDIUM.name) }
    var customFillHex by remember { mutableStateOf(existingTask?.customFillHex) }
    var scheduledDate by remember {
        mutableStateOf(existingTask?.scheduledDate ?: selectedDate.toString())
    }
    var startDate by remember {
        mutableStateOf(existingTask?.startDate ?: selectedDate.toString())
    }
    var endDate by remember {
        mutableStateOf(existingTask?.endDate ?: selectedDate.plusDays(2).toString())
    }
    var timeWindow by remember { mutableStateOf(existingTask?.timeWindow ?: "Anytime") }
    var startTime by remember { mutableStateOf(existingTask?.startTime) }
    var endTime by remember { mutableStateOf(existingTask?.endTime) }
    var deadlineTime by remember { mutableStateOf(existingTask?.deadlineTime) }
    var cycleDaysText by remember {
        mutableStateOf((existingTask?.recurrenceCycleDays ?: 3).toString())
    }
    var showColorPicker by remember { mutableStateOf(false) }

    val taskId = remember { existingTask?.id ?: "task_${UUID.randomUUID()}" }
    val subtaskDrafts = remember {
        mutableStateListOf<SubtaskEntity>().apply {
            addAll(existingSubtasks.sortedBy { it.sortOrder })
        }
    }
    var newSubtaskTitle by remember { mutableStateOf("") }

    val availableTypes = if (workspace == Workspace.OFFICIAL) {
        listOf("OFFICIAL", "MULTI_DAY", "MILESTONE", "UNSCHEDULED")
    } else {
        listOf("NORMAL", "DAILY", "FREQUENT", "MULTI_DAY", "MILESTONE", "UNSCHEDULED")
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isNew) "New Task" else "Edit Task") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 480.dp)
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
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    availableTypes.forEach { t ->
                        FilterChip(
                            selected = taskType == t,
                            onClick = {
                                taskType = t
                                if (t == "UNSCHEDULED") categoryId = "cat_unscheduled"
                            },
                            label = { Text(t.replace("_", " ")) }
                        )
                    }
                }

                when (taskType) {
                    "MULTI_DAY" -> {
                        NexaDatePickerField(
                            label = "Start Date",
                            selectedDate = startDate,
                            onDateSelected = { startDate = it }
                        )
                        NexaDatePickerField(
                            label = "End Date",
                            selectedDate = endDate,
                            onDateSelected = { endDate = it }
                        )
                    }
                    "DAILY" -> {
                        NexaDatePickerField(
                            label = "Effective From",
                            selectedDate = scheduledDate,
                            onDateSelected = { scheduledDate = it }
                        )
                    }
                    "FREQUENT" -> {
                        NexaDatePickerField(
                            label = "Start Date",
                            selectedDate = scheduledDate,
                            onDateSelected = { scheduledDate = it }
                        )
                        OutlinedTextField(
                            value = cycleDaysText,
                            onValueChange = { cycleDaysText = it.filter { ch -> ch.isDigit() }.take(3) },
                            label = { Text("Repeat Every N Days") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    "UNSCHEDULED" -> {
                        Text(
                            "Saved to the pinned Unscheduled section until you assign a date.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    else -> {
                        NexaDatePickerField(
                            label = "Scheduled Date",
                            selectedDate = scheduledDate,
                            onDateSelected = { scheduledDate = it }
                        )
                    }
                }

                if (taskType != "UNSCHEDULED") {
                    Text("Time Window", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Anytime", "Morning", "Afternoon", "Evening").forEach { w ->
                            FilterChip(
                                selected = timeWindow == w,
                                onClick = { timeWindow = w },
                                label = { Text(w) }
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NexaTimePickerField(
                            label = "Start Time",
                            selectedTime = startTime,
                            onTimeSelected = { startTime = it },
                            allowClear = true,
                            onClear = { startTime = null },
                            modifier = Modifier.weight(1f)
                        )
                        NexaTimePickerField(
                            label = "End Time",
                            selectedTime = endTime,
                            onTimeSelected = { endTime = it },
                            allowClear = true,
                            onClear = { endTime = null },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    NexaTimePickerField(
                        label = "Deadline / Due Time",
                        selectedTime = deadlineTime,
                        onTimeSelected = { deadlineTime = it },
                        allowClear = true,
                        onClear = { deadlineTime = null }
                    )
                }

                Text("Urgency", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Urgency.entries.forEach { u ->
                        FilterChip(
                            selected = urgency == u.name,
                            onClick = { urgency = u.name },
                            label = { Text(u.label) }
                        )
                    }
                }

                Text("Category", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    categories.forEach { cat ->
                        FilterChip(
                            selected = categoryId == cat.id,
                            onClick = { categoryId = cat.id },
                            label = { Text(cat.name) }
                        )
                    }
                }

                OutlinedButton(
                    onClick = { showColorPicker = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (customFillHex == null) "Pick Custom Card Color" else "Custom Color: $customFillHex")
                }

                Text("Subtasks (${subtaskDrafts.size})", style = MaterialTheme.typography.labelMedium)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = newSubtaskTitle,
                        onValueChange = { newSubtaskTitle = it },
                        label = { Text("Add subtask") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(6.dp))
                    IconButton(
                        enabled = newSubtaskTitle.isNotBlank(),
                        onClick = {
                            subtaskDrafts += SubtaskEntity(
                                id = "sub_${UUID.randomUUID()}",
                                taskId = taskId,
                                title = newSubtaskTitle.trim(),
                                sortOrder = subtaskDrafts.size,
                                isCompleted = false
                            )
                            newSubtaskTitle = ""
                        }
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Add subtask")
                    }
                }
                subtaskDrafts.forEachIndexed { idx, sub ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("• ${sub.title}", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                        IconButton(onClick = { subtaskDrafts.removeAt(idx) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Remove subtask")
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = title.isNotBlank(),
                onClick = {
                    val now = System.currentTimeMillis()
                    val cycle = if (taskType == "FREQUENT") (cycleDaysText.toIntOrNull() ?: 3).coerceAtLeast(1) else null
                    val entity = TaskEntity(
                        id = taskId,
                        workspace = workspace.name,
                        title = title.trim(),
                        taskType = taskType,
                        categoryId = if (taskType == "UNSCHEDULED") "cat_unscheduled" else categoryId,
                        urgency = urgency,
                        customFillHex = customFillHex,
                        isPinned = existingTask?.isPinned ?: false,
                        scheduledDate = if (taskType == "UNSCHEDULED") null else scheduledDate,
                        startDate = if (taskType == "MULTI_DAY") startDate else null,
                        endDate = if (taskType == "MULTI_DAY") endDate else null,
                        timeWindow = timeWindow,
                        startTime = startTime,
                        endTime = endTime,
                        deadlineTime = deadlineTime,
                        recurrenceCycleDays = cycle,
                        isCompleted = existingTask?.isCompleted ?: false,
                        isRolledOver = existingTask?.isRolledOver ?: false,
                        originalDate = existingTask?.originalDate ?: scheduledDate,
                        delayReason = existingTask?.delayReason,
                        delayCount = existingTask?.delayCount ?: 0,
                        sortOrder = existingTask?.sortOrder ?: 0,
                        createdAtEpochMs = existingTask?.createdAtEpochMs ?: now,
                        updatedAtEpochMs = now,
                        deletedFromDate = existingTask?.deletedFromDate
                    )
                    val orderedSubs = subtaskDrafts.mapIndexed { idx, s -> s.copy(sortOrder = idx) }
                    onSave(entity, orderedSubs, isNew)
                }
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
            title = "Task Card Color",
            initialHex = customFillHex,
            allowClear = true,
            onDismiss = { showColorPicker = false },
            onSelect = { hex ->
                customFillHex = hex
                showColorPicker = false
            }
        )
    }
}
