package com.nexa.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nexa.app.data.db.DetoxHabitEntity
import com.nexa.app.domain.DetoxBadgeInfo
import com.nexa.app.domain.DetoxHabitUiModel
import com.nexa.app.ui.components.NexaDatePickerField
import com.nexa.app.ui.components.nexaGlassPanel
import com.nexa.app.ui.theme.LocalNexaGlass
import java.util.UUID

@Composable
fun DetoxScreen(
    habits: List<DetoxHabitUiModel>,
    onSaveHabit: (DetoxHabitEntity) -> Unit,
    onDeleteHabit: (String) -> Unit,
    onLogEvent: (habit: DetoxHabitEntity, eventType: String, note: String, minutesUsed: Int?) -> Unit
) {
    var showAddEdit by remember { mutableStateOf(false) }
    var editingHabit by remember { mutableStateOf<DetoxHabitEntity?>(null) }
    var breachConfirmHabit by remember { mutableStateOf<DetoxHabitEntity?>(null) }
    val expandedHabits = remember { mutableStateMapOf<String, Boolean>() }

    val g = LocalNexaGlass.current
    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingHabit = null
                    showAddEdit = true
                },
                containerColor = g.neonCyan,
                contentColor = if (g.isDark) Color(0xFF041320) else Color.White
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Detox Habit")
            }
        }
    ) { innerPadding ->
        if (habits.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "No detox habits tracked yet. Tap + to set a rule & leverage limit.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(10.dp, 6.dp, 10.dp, 80.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(habits, key = { it.entity.id }) { ui ->
                    DetoxHabitCard(
                        ui = ui,
                        isExpanded = expandedHabits[ui.entity.id] == true,
                        onToggleExpand = {
                            expandedHabits[ui.entity.id] = !(expandedHabits[ui.entity.id] ?: false)
                        },
                        onEdit = {
                            editingHabit = ui.entity
                            showAddEdit = true
                        },
                        onDelete = { onDeleteHabit(ui.entity.id) },
                        onLogClean = { onLogEvent(ui.entity, "CLEAN", "", null) },
                        onLogLeverageOk = { onLogEvent(ui.entity, "LEVERAGE_OK", "", ui.entity.leverageTimeLimitMinutes) },
                        onLogSkip = { onLogEvent(ui.entity, "SKIP", "Skipped a day", null) },
                        onLogSlip = { onLogEvent(ui.entity, "SLIP", "Slipped", null) },
                        onRequestBreach = { breachConfirmHabit = ui.entity }
                    )
                }
            }
        }
    }

    if (showAddEdit) {
        AddEditDetoxHabitDialog(
            existing = editingHabit,
            onDismiss = { showAddEdit = false },
            onSave = { h ->
                onSaveHabit(h)
                showAddEdit = false
            }
        )
    }

    val bHabit = breachConfirmHabit
    if (bHabit != null) {
        AlertDialog(
            onDismissRequest = { breachConfirmHabit = null },
            title = { Text("Confirm Leverage Limit Breach?") },
            text = {
                Text(
                    "Breaching the leverage limit for \"${bHabit.name}\" will reset BOTH its clean streak AND its active positive badges, and award a Leverage Breach badge. Other habits remain untouched."
                )
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        onLogEvent(bHabit, "LEVERAGE_BREACH", "Breached leverage limit", null)
                        breachConfirmHabit = null
                    }
                ) {
                    Text("Confirm Breach")
                }
            },
            dismissButton = {
                TextButton(onClick = { breachConfirmHabit = null }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DetoxHabitCard(
    ui: DetoxHabitUiModel,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onLogClean: () -> Unit,
    onLogLeverageOk: () -> Unit,
    onLogSkip: () -> Unit,
    onLogSlip: () -> Unit,
    onRequestBreach: () -> Unit
) {
    val g = LocalNexaGlass.current
    var showLogs by remember(ui.entity.id) { mutableStateOf(false) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(tween(180))
            .nexaGlassPanel(
                shape = RoundedCornerShape(14.dp),
                accentBorder = if (ui.isLeverageDayToday) g.neonAmber else g.neonCyan.copy(alpha = 0.45f)
            )
            .clickable(onClick = onToggleExpand),
        color = Color.Transparent
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            ui.entity.name,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (ui.isLeverageDayToday) {
                            Surface(
                                color = g.neonAmber.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(5.dp),
                                modifier = Modifier.border(0.5.dp, g.neonAmber.copy(alpha = 0.40f), RoundedCornerShape(5.dp))
                            ) {
                                Text(
                                    "Leverage Day",
                                    color = g.neonAmber,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "${ui.cleanDays}d ${ui.cleanHoursRemainder}h clean",
                            style = MaterialTheme.typography.labelLarge,
                            color = g.neonCyan,
                            fontWeight = FontWeight.Bold
                        )
                        val totalBadges = ui.earnedPositiveBadges.size + ui.negativeBadges.size
                        if (!isExpanded && totalBadges > 0) {
                            Text(
                                text = "· $totalBadges badge(s)",
                                style = MaterialTheme.typography.labelSmall,
                                color = g.subtleText
                            )
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Button(
                        onClick = onLogClean,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        modifier = Modifier.height(28.dp)
                    ) {
                        Text("Clean", style = MaterialTheme.typography.labelSmall)
                    }
                    Icon(
                        imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = if (isExpanded) "Collapse habit" else "Expand habit",
                        tint = g.subtleText,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            AnimatedVisibility(visible = isExpanded) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (ui.entity.regularRule.isNotBlank()) {
                        Text("Rule: ${ui.entity.regularRule}", style = MaterialTheme.typography.bodySmall)
                    }
                    if (ui.entity.leverageRuleText.isNotBlank() || ui.entity.leverageTimeLimitMinutes != null) {
                        val cap = ui.entity.leverageTimeLimitMinutes?.let { " · Cap: ${it}m" }.orEmpty()
                        Text(
                            "Leverage: ${ui.entity.leverageRuleText.ifBlank { "Allowed within cap" }}$cap",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    if (ui.entity.replacementAction.isNotBlank()) {
                        Text("Replacement: ${ui.entity.replacementAction}", style = MaterialTheme.typography.bodySmall)
                    }

                    Text(
                        text = "Clean: ${ui.totalClean} · Skips: ${ui.totalSkips} · Slips: ${ui.totalSlips} · Breaches: ${ui.totalBreaches}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (ui.earnedPositiveBadges.isNotEmpty() || ui.negativeBadges.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ui.earnedPositiveBadges.forEach { badge ->
                                BadgeChip(badge)
                            }
                            ui.negativeBadges.forEach { badge ->
                                BadgeChip(badge)
                            }
                        }
                    }

                    if (ui.logs.isNotEmpty()) {
                        TextButton(
                            onClick = { showLogs = !showLogs },
                            contentPadding = PaddingValues(horizontal = 0.dp, vertical = 0.dp),
                            modifier = Modifier.height(26.dp)
                        ) {
                            Text(
                                if (showLogs) "Hide Log History (${ui.logs.size})" else "Show Log History (${ui.logs.size})",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                        AnimatedVisibility(visible = showLogs) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                ui.logs.take(30).forEach { entry ->
                                    val tint = when (entry.eventType) {
                                        "SLIP", "LEVERAGE_BREACH" -> g.neonCoral
                                        "SKIP" -> g.neonAmber
                                        else -> g.neonMint
                                    }
                                    Text(
                                        text = "${entry.logicalDate} · ${entry.eventType}${if (entry.note.isNotBlank()) " — ${entry.note}" else ""}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = tint
                                    )
                                }
                            }
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (ui.isLeverageDayToday) {
                            OutlinedButton(
                                onClick = onLogLeverageOk,
                                contentPadding = PaddingValues(horizontal = 9.dp, vertical = 0.dp),
                                modifier = Modifier.height(28.dp)
                            ) {
                                Text("Leverage OK", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        OutlinedButton(
                            onClick = onLogSkip,
                            contentPadding = PaddingValues(horizontal = 9.dp, vertical = 0.dp),
                            modifier = Modifier.height(28.dp)
                        ) {
                            Text("Skip", style = MaterialTheme.typography.labelSmall)
                        }
                        OutlinedButton(
                            onClick = onLogSlip,
                            contentPadding = PaddingValues(horizontal = 9.dp, vertical = 0.dp),
                            modifier = Modifier.height(28.dp)
                        ) {
                            Text("Slip", style = MaterialTheme.typography.labelSmall)
                        }
                        OutlinedButton(
                            onClick = onRequestBreach,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = g.neonCoral),
                            contentPadding = PaddingValues(horizontal = 9.dp, vertical = 0.dp),
                            modifier = Modifier.height(28.dp)
                        ) {
                            Text("Breach", style = MaterialTheme.typography.labelSmall)
                        }
                        IconButton(onClick = onEdit, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit", modifier = Modifier.size(16.dp))
                        }
                        IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete", modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BadgeChip(badge: DetoxBadgeInfo) {
    val context = LocalContext.current
    val resId = remember(badge.drawableName) {
        context.resources.getIdentifier(badge.drawableName, "drawable", context.packageName)
    }
    Surface(
        tonalElevation = 2.dp,
        shape = RoundedCornerShape(10.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (resId != 0) {
                Image(
                    painter = painterResource(id = resId),
                    contentDescription = badge.title,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(badge.title, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddEditDetoxHabitDialog(
    existing: DetoxHabitEntity?,
    onDismiss: () -> Unit,
    onSave: (DetoxHabitEntity) -> Unit
) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var regularRule by remember { mutableStateOf(existing?.regularRule ?: "") }
    var leverageRuleText by remember { mutableStateOf(existing?.leverageRuleText ?: "") }
    var timeCapText by remember { mutableStateOf(existing?.leverageTimeLimitMinutes?.toString() ?: "") }
    var replacementAction by remember { mutableStateOf(existing?.replacementAction ?: "") }

    val selectedWeekdays = remember {
        mutableStateListOf<String>().apply {
            existing?.leverageWeekdaysCsv?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() }?.let { addAll(it) }
        }
    }
    val leverageDates = remember {
        mutableStateListOf<String>().apply {
            existing?.leverageDatesCsv?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() }?.let { addAll(it) }
        }
    }

    val weekdayLabels = listOf("1" to "Mon", "2" to "Tue", "3" to "Wed", "4" to "Thu", "5" to "Fri", "6" to "Sat", "7" to "Sun")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "New Detox Habit" else "Edit Detox Habit") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Habit Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = regularRule,
                    onValueChange = { regularRule = it },
                    label = { Text("Regular Rule") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = leverageRuleText,
                    onValueChange = { leverageRuleText = it },
                    label = { Text("Leverage Rule (e.g. Eat 1 burger)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = timeCapText,
                    onValueChange = { timeCapText = it.filter { ch -> ch.isDigit() }.take(4) },
                    label = { Text("Optional Time Cap (minutes)") },
                    trailingIcon = {
                        if (timeCapText.isNotEmpty()) {
                            IconButton(onClick = { timeCapText = "" }) {
                                Icon(Icons.Default.Clear, contentDescription = "Clear cap")
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = replacementAction,
                    onValueChange = { replacementAction = it },
                    label = { Text("Replacement Action") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Weekly Leverage Days", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    weekdayLabels.forEach { (num, lbl) ->
                        val active = num in selectedWeekdays
                        FilterChip(
                            selected = active,
                            onClick = {
                                if (active) selectedWeekdays.remove(num) else selectedWeekdays.add(num)
                            },
                            label = { Text(lbl) }
                        )
                    }
                }

                Text("Specific Leverage Dates", style = MaterialTheme.typography.labelMedium)
                NexaDatePickerField(
                    label = "Add Leverage Date",
                    selectedDate = null,
                    onDateSelected = { d ->
                        if (d !in leverageDates) leverageDates.add(d)
                    }
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    leverageDates.forEach { d ->
                        InputChip(
                            selected = true,
                            onClick = { leverageDates.remove(d) },
                            label = { Text(d) },
                            trailingIcon = { Icon(Icons.Default.Clear, contentDescription = "Remove", modifier = Modifier.size(14.dp)) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = name.isNotBlank(),
                onClick = {
                    val now = System.currentTimeMillis()
                    onSave(
                        DetoxHabitEntity(
                            id = existing?.id ?: "detox_${UUID.randomUUID()}",
                            name = name.trim(),
                            regularRule = regularRule.trim(),
                            leverageRuleText = leverageRuleText.trim(),
                            leverageTimeLimitMinutes = timeCapText.toIntOrNull(),
                            leverageWeekdaysCsv = selectedWeekdays.joinToString(","),
                            leverageDatesCsv = leverageDates.joinToString(","),
                            replacementAction = replacementAction.trim(),
                            streakAnchorEpochMs = existing?.streakAnchorEpochMs ?: now,
                            createdAtEpochMs = existing?.createdAtEpochMs ?: now
                        )
                    )
                }
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
