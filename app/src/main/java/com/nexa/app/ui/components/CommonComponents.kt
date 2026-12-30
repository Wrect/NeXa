package com.nexa.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.nexa.app.data.db.CategoryEntity
import com.nexa.app.data.db.TaskHistoryEntity
import com.nexa.app.domain.LogicalDayEngine
import com.nexa.app.ui.theme.ColorUtils
import com.nexa.app.ui.theme.LocalNexaGlass
import androidx.compose.foundation.shape.RoundedCornerShape
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.UUID

@Composable
fun AppLockScreen(
    onUnlockClick: () -> Unit
) {
    val g = LocalNexaGlass.current
    NexaAuroraBackdrop(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(24.dp)
                .fillMaxWidth()
                .nexaGlassPanel(shape = RoundedCornerShape(26.dp), strong = true, accentBorder = g.neonCyan)
                .padding(28.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Default.Lock,
                contentDescription = "Nexa Locked",
                tint = g.neonCyan,
                modifier = Modifier.size(56.dp)
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = "Nexa is Locked",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Offline notes, tasks, and detox records are protected.",
                style = MaterialTheme.typography.bodyMedium,
                color = g.subtleText
            )
            Spacer(Modifier.height(24.dp))
            Button(onClick = onUnlockClick) {
                Text("Unlock with Biometric / PIN")
            }
        }
    }
}

@Composable
fun ExportBackupOptionsDialog(
    onDismiss: () -> Unit,
    onConfirmExport: (encrypt: Boolean, passphrase: String?) -> Unit
) {
    var encrypt by remember { mutableStateOf(true) }
    var passphrase by remember { mutableStateOf("") }
    var confirmPassphrase by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Export Nexa Backup") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Encrypt with AES-256-GCM", fontWeight = FontWeight.Medium)
                        Text(
                            "PBKDF2-HMAC-SHA256 (120k rounds)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = encrypt, onCheckedChange = { encrypt = it; errorMsg = null })
                }

                if (encrypt) {
                    OutlinedTextField(
                        value = passphrase,
                        onValueChange = { passphrase = it; errorMsg = null },
                        label = { Text("Passphrase (min 6 chars)") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = confirmPassphrase,
                        onValueChange = { confirmPassphrase = it; errorMsg = null },
                        label = { Text("Confirm Passphrase") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    Text(
                        "Plain JSON export contains readable notes and tasks. Store it securely.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                if (errorMsg != null) {
                    Text(
                        text = errorMsg!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (encrypt) {
                    when {
                        passphrase.length < 6 -> errorMsg = "Passphrase must be at least 6 characters."
                        passphrase != confirmPassphrase -> errorMsg = "Passphrases do not match."
                        else -> onConfirmExport(true, passphrase)
                    }
                } else {
                    onConfirmExport(false, null)
                }
            }) {
                Text(if (encrypt) "Export Encrypted" else "Export Plain JSON")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun DecryptImportPassphraseDialog(
    onDismiss: () -> Unit,
    onDecrypt: (String) -> Unit
) {
    var passphrase by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Encrypted Backup Detected") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Enter the passphrase used to encrypt this Nexa backup.",
                    style = MaterialTheme.typography.bodyMedium
                )
                OutlinedTextField(
                    value = passphrase,
                    onValueChange = { passphrase = it },
                    label = { Text("Backup Passphrase") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                enabled = passphrase.isNotEmpty(),
                onClick = { onDecrypt(passphrase) }
            ) {
                Text("Decrypt & Import")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun CategoryManagerDialog(
    categories: List<CategoryEntity>,
    onDismiss: () -> Unit,
    onUpsert: (CategoryEntity) -> Unit,
    onDelete: (String) -> Unit
) {
    var editingCategory by remember { mutableStateOf<CategoryEntity?>(null) }
    var nameInput by remember { mutableStateOf("") }
    var colorInput by remember { mutableStateOf("#2563EB") }
    var showColorPicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Manage Categories") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(ColorUtils.parseHex(colorInput, Color.Blue))
                            .clickable { showColorPicker = true }
                    )
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        label = { Text(if (editingCategory == null) "New category" else "Rename category") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        enabled = nameInput.isNotBlank(),
                        onClick = {
                            val target = editingCategory
                            onUpsert(
                                CategoryEntity(
                                    id = target?.id ?: "cat_${UUID.randomUUID()}",
                                    name = nameInput.trim(),
                                    colorHex = colorInput,
                                    isSystem = target?.isSystem ?: false
                                )
                            )
                            editingCategory = null
                            nameInput = ""
                        }
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Save category")
                    }
                }

                HorizontalDivider()

                LazyColumn(modifier = Modifier.heightIn(max = 260.dp)) {
                    items(categories, key = { it.id }) { cat ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(ColorUtils.parseHex(cat.colorHex, Color.Gray))
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(cat.name, style = MaterialTheme.typography.bodyMedium)
                                if (cat.isSystem) {
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        "System",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Row {
                                if (!cat.isSystem) {
                                    IconButton(onClick = {
                                        editingCategory = cat
                                        nameInput = cat.name
                                        colorInput = cat.colorHex
                                    }) {
                                        Icon(Icons.Default.Edit, contentDescription = "Edit")
                                    }
                                    IconButton(onClick = { onDelete(cat.id) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete")
                                    }
                                }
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

    if (showColorPicker) {
        ColorPickerDialog(
            title = "Category Color",
            initialHex = colorInput,
            allowClear = false,
            onDismiss = { showColorPicker = false },
            onSelect = { hex ->
                if (hex != null) colorInput = hex
                showColorPicker = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DelayItemDialog(
    title: String,
    initialDate: String,
    onDismiss: () -> Unit,
    onConfirm: (reason: String, newDate: String) -> Unit
) {
    var reason by remember { mutableStateOf("") }
    var targetDate by remember { mutableStateOf(initialDate) }
    val quickTags = listOf("Blocked", "Low Energy", "Overbooked", "Reprioritized", "Waiting on Reply")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Delay: $title") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    quickTags.forEach { tag ->
                        FilterChip(
                            selected = reason == tag,
                            onClick = { reason = tag },
                            label = { Text(tag) }
                        )
                    }
                }
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Delay Reason (required)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                NexaDatePickerField(
                    label = "New Target Date",
                    selectedDate = targetDate,
                    onDateSelected = { targetDate = it }
                )
            }
        },
        confirmButton = {
            Button(
                enabled = reason.isNotBlank() && targetDate.isNotBlank(),
                onClick = { onConfirm(reason.trim(), targetDate) }
            ) {
                Text("Reschedule")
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
    entries: List<TaskHistoryEntity>,
    onDismiss: () -> Unit
) {
    val formatter = remember {
        DateTimeFormatter.ofPattern("MMM d, HH:mm").withZone(ZoneId.systemDefault())
    }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("History · $taskTitle", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            if (entries.isEmpty()) {
                Text(
                    "No post-creation edits recorded yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 16.dp)
                )
            } else {
                LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
                    items(entries, key = { it.id }) { entry ->
                        val ts = formatter.format(Instant.ofEpochMilli(entry.timestampEpochMs))
                        Column(modifier = Modifier.padding(vertical = 6.dp)) {
                            Text(
                                text = "$ts · ${entry.fieldChanged}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "${entry.oldValue ?: "—"} → ${entry.newValue ?: "—"}",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        HorizontalDivider()
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
fun ReviewPopupDialog(
    uncheckedTasks: List<String>,
    uncheckedGoals: List<String>,
    onDismiss: () -> Unit,
    onReviewNow: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.NotificationsActive, contentDescription = null) },
        title = { Text("Daily Review · ${LogicalDayEngine.currentLogicalDate()}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (uncheckedTasks.isEmpty() && uncheckedGoals.isEmpty()) {
                    Text("Everything scheduled for today is checked off!")
                } else {
                    if (uncheckedTasks.isNotEmpty()) {
                        Text("Open Tasks (${uncheckedTasks.size})", fontWeight = FontWeight.SemiBold)
                        uncheckedTasks.take(6).forEach { t ->
                            Text("• $t", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    if (uncheckedGoals.isNotEmpty()) {
                        Spacer(Modifier.height(4.dp))
                        Text("Active Goals (${uncheckedGoals.size})", fontWeight = FontWeight.SemiBold)
                        uncheckedGoals.take(4).forEach { g ->
                            Text("• $g", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onReviewNow) { Text("Review Now") }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Dismiss") }
        }
    )
}

@Composable
fun DailyCheckInDialog(
    logicalDate: String,
    tasks: List<com.nexa.app.data.db.TaskEntity>,
    completedTaskIds: Set<String>,
    goals: List<com.nexa.app.domain.GoalUiModel>,
    detoxHabits: List<com.nexa.app.domain.DetoxHabitUiModel>,
    onToggleTask: (com.nexa.app.data.db.TaskEntity, Boolean) -> Unit,
    onToggleGoal: (com.nexa.app.data.db.GoalEntity) -> Unit,
    onLogDetox: (com.nexa.app.data.db.DetoxHabitEntity, String) -> Unit,
    onDismiss: () -> Unit,
    onGoToToday: () -> Unit
) {
    val g = LocalNexaGlass.current
    val pendingTasks = remember(tasks, logicalDate) {
        val today = LogicalDayEngine.parseDateOrNull(logicalDate) ?: LogicalDayEngine.currentLogicalDate()
        tasks.filter { it.taskType != "UNSCHEDULED" && LogicalDayEngine.shouldTaskAppearOnDate(it, today) }
            .sortedBy { it.id in completedTaskIds || it.isCompleted }
    }
    val activeGoals = remember(goals) {
        goals.sortedBy { it.entity.isCompleted }.take(4)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = g.glassSurfaceStrong,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "DAILY CHECK-IN · 08:00 AM ENGINE",
                    style = MaterialTheme.typography.labelSmall,
                    color = g.neonCyan,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Briefing · $logicalDate",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            LazyColumn(
                modifier = Modifier.heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item(key = "ci_tasks_head") {
                    val remaining = pendingTasks.count {
                        val done = if (it.taskType == "DAILY" || it.taskType == "FREQUENT") it.id in completedTaskIds else it.isCompleted
                        !done
                    }
                    Text(
                        text = "TODAY'S TASKS ($remaining pending)",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = g.subtleText
                    )
                }
                if (pendingTasks.isEmpty()) {
                    item(key = "ci_tasks_empty") {
                        Text("No tasks scheduled for today.", style = MaterialTheme.typography.bodySmall, color = g.subtleText)
                    }
                } else {
                    items(pendingTasks, key = { "ci_t_${it.id}" }) { task ->
                        val isDone = if (task.taskType == "DAILY" || task.taskType == "FREQUENT") {
                            task.id in completedTaskIds
                        } else task.isCompleted
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .nexaGlassPanel(shape = RoundedCornerShape(12.dp))
                                .clickable { onToggleTask(task, !isDone) }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            androidx.compose.material3.Checkbox(
                                checked = isDone,
                                onCheckedChange = { onToggleTask(task, !isDone) },
                                modifier = Modifier.size(22.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = task.title,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    textDecoration = if (isDone) androidx.compose.ui.text.style.TextDecoration.LineThrough else androidx.compose.ui.text.style.TextDecoration.None,
                                    color = if (isDone) g.subtleText else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${task.taskType.replace("_", " ")} · ${task.urgency}${if (task.isRolledOver) " · Rolled Over" else ""}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (task.isRolledOver) g.neonAmber else g.subtleText
                                )
                            }
                        }
                    }
                }

                if (activeGoals.isNotEmpty()) {
                    item(key = "ci_goals_head") {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "HORIZON GOALS",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = g.subtleText
                        )
                    }
                    items(activeGoals, key = { "ci_g_${it.entity.id}" }) { goalUi ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .nexaGlassPanel(shape = RoundedCornerShape(12.dp))
                                .clickable { onToggleGoal(goalUi.entity) }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            androidx.compose.material3.Checkbox(
                                checked = goalUi.entity.isCompleted,
                                onCheckedChange = { onToggleGoal(goalUi.entity) },
                                modifier = Modifier.size(22.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = goalUi.entity.title,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    textDecoration = if (goalUi.entity.isCompleted) androidx.compose.ui.text.style.TextDecoration.LineThrough else androidx.compose.ui.text.style.TextDecoration.None
                                )
                                Text(
                                    text = if (goalUi.entity.isCompleted) "Completed" else if (goalUi.daysRemaining < 0) "Overdue ${-goalUi.daysRemaining}d" else "${goalUi.daysRemaining}d left",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ColorUtils.goalUrgencyColor(goalUi.urgencyStage, g.isDark)
                                )
                            }
                        }
                    }
                }

                if (detoxHabits.isNotEmpty()) {
                    item(key = "ci_detox_head") {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "DETOX CHECK-IN",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = g.subtleText
                        )
                    }
                    items(detoxHabits, key = { "ci_d_${it.entity.id}" }) { habitUi ->
                        val loggedToday = habitUi.logs.any { it.logicalDate == logicalDate && (it.eventType == "CLEAN" || it.eventType == "LEVERAGE_OK") }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .nexaGlassPanel(shape = RoundedCornerShape(12.dp))
                                .padding(horizontal = 9.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(habitUi.entity.name, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = "${habitUi.cleanDays}d clean" + if (loggedToday) " · Logged ✓" else "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = g.neonCyan
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Button(
                                    enabled = !loggedToday,
                                    onClick = { onLogDetox(habitUi.entity, "CLEAN") },
                                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 9.dp, vertical = 0.dp),
                                    modifier = Modifier.height(28.dp)
                                ) {
                                    Text(if (loggedToday) "Done" else "Clean", style = MaterialTheme.typography.labelSmall)
                                }
                                if (habitUi.isLeverageDayToday && !loggedToday) {
                                    OutlinedButton(
                                        onClick = { onLogDetox(habitUi.entity, "LEVERAGE_OK") },
                                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                        modifier = Modifier.height(28.dp)
                                    ) {
                                        Text("Lev OK", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                                OutlinedButton(
                                    onClick = { onLogDetox(habitUi.entity, "SKIP") },
                                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                    modifier = Modifier.height(28.dp)
                                ) {
                                    Text("Skip", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onGoToToday) { Text("Go to Today") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Later") }
        }
    )
}
