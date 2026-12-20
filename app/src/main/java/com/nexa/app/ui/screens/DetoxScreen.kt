package com.nexa.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexa.app.data.db.DetoxHabitEntity
import com.nexa.app.domain.DetoxCalculator
import com.nexa.app.domain.DetoxEventType
import com.nexa.app.domain.LogicalDayEngine
import com.nexa.app.ui.components.CompactBadge
import com.nexa.app.ui.components.formatPrettyDate
import com.nexa.app.ui.theme.LocalNexaColors
import com.nexa.app.ui.viewmodel.NexaUiState
import com.nexa.app.ui.viewmodel.NexaViewModel
import java.util.UUID

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DetoxScreen(
    uiState: NexaUiState,
    viewModel: NexaViewModel
) {
    val nexa = LocalNexaColors.current
    val logsByHabit = remember(uiState.detoxLogs) { uiState.detoxLogs.groupBy { it.habitId } }
    val today = LogicalDayEngine.currentLogicalDate()

    var showHabitEditor by remember { mutableStateOf(false) }
    var editingHabit by remember { mutableStateOf<DetoxHabitEntity?>(null) }
    var confirmBreachHabit by remember { mutableStateOf<DetoxHabitEntity?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "detox_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Detox & Leverage Limits", style = MaterialTheme.typography.titleMedium)
                    Text("Aligned to 08:00 AM cutoff · 13 positive & 3 negative badges", fontSize = 11.5.sp, color = nexa.textMuted)
                }
                Button(onClick = { editingHabit = null; showHabitEditor = true }) {
                    Text("+ Habit", fontSize = 12.sp)
                }
            }
        }

        if (uiState.detoxHabits.isEmpty()) {
            item(key = "empty_detox") {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = nexa.cardBg,
                    border = BorderStroke(1.dp, nexa.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("No detox habits tracked yet", fontWeight = FontWeight.SemiBold, color = nexa.textMuted)
                        Text(
                            "Add habits with custom free-text leverage limits (e.g. \"Eat 1 burger\" with optional timer).",
                            fontSize = 12.sp,
                            color = nexa.textDim
                        )
                    }
                }
            }
        } else {
            items(uiState.detoxHabits, key = { it.id }) { habit ->
                val logs = logsByHabit[habit.id].orEmpty()
                val stats = remember(habit, logs) { DetoxCalculator.calculateStats(habit, logs) }
                val isTodayLeverage = DetoxCalculator.isLeverageDay(habit, today)

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = nexa.cardBg,
                    border = BorderStroke(1.dp, if (isTodayLeverage) nexa.levBorder else nexa.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(habit.name, style = MaterialTheme.typography.titleSmall)
                                Text(habit.regularRule, fontSize = 12.sp, color = nexa.textMuted)
                            }
                            CompactBadge(
                                text = "${stats.streakDays}d ${stats.streakExtraHours}h clean",
                                containerColor = nexa.urgGreenBg,
                                contentColor = nexa.urgGreenText
                            )
                        }

                        // Transparent Math & Totals
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CompactBadge("Total Clean: ${stats.totalCleanDays}d", nexa.elevatedBg, nexa.textMuted)
                            CompactBadge("Skips: ${stats.skipCount}", nexa.elevatedBg, nexa.textMuted)
                            CompactBadge("Slips: ${stats.slipCount}", nexa.elevatedBg, nexa.textMuted)
                            CompactBadge("Breaches: ${stats.breachCount}", nexa.elevatedBg, nexa.coral)
                        }

                        // Custom Leverage Rule Box
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isTodayLeverage) nexa.levBg else nexa.elevatedBg,
                            border = BorderStroke(1.dp, if (isTodayLeverage) nexa.levBorder else nexa.border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(9.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = if (isTodayLeverage) "LEVERAGE DAY ACTIVE TODAY" else "Custom Leverage Rule",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isTodayLeverage) nexa.levText else nexa.textMuted
                                )
                                Text(
                                    text = habit.leverageRuleText.ifBlank { "No custom leverage rule set" } +
                                        (habit.leverageTimeLimitMinutes?.let { " · Time Cap: ${it}m" } ?: " · No timer limit"),
                                    fontSize = 12.5.sp,
                                    color = if (isTodayLeverage) nexa.levText else MaterialTheme.colorScheme.onSurface
                                )
                                if (habit.replacementAction.isNotBlank()) {
                                    Text("Instead: ${habit.replacementAction}", fontSize = 11.5.sp, color = nexa.textMuted)
                                }
                            }
                        }

                        // 13 Positive Milestone Badges (Day 1 through Day 90)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Positive Milestone Badges (${stats.unlockedPositiveBadges.size}/13 unlocked" +
                                    (stats.nextMilestoneDays?.let { " · Next: Day $it" } ?: " · Max Reached") + ")",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = nexa.textMuted
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                DetoxCalculator.POSITIVE_MILESTONES.forEach { badge ->
                                    val unlocked = stats.unlockedPositiveBadges.any { it.key == badge.key }
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(nexa.elevatedBg)
                                            .border(
                                                1.dp,
                                                if (unlocked) nexa.sage else nexa.border,
                                                RoundedCornerShape(8.dp)
                                            )
                                            .padding(horizontal = 6.dp, vertical = 5.dp)
                                            .alpha(if (unlocked) 1f else 0.30f)
                                    ) {
                                        Image(
                                            painter = painterResource(id = badge.drawableRes),
                                            contentDescription = badge.label,
                                            modifier = Modifier.size(34.dp)
                                        )
                                        Text(badge.label, fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }

                        // Negative Badges Timeline (Skip / Slip / Leverage Breach)
                        if (stats.negativeBadgeEvents.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Negative Badge Log (${stats.negativeBadgeEvents.size})", fontSize = 11.sp, color = nexa.coral, fontWeight = FontWeight.SemiBold)
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    stats.negativeBadgeEvents.take(10).forEach { (log, spec) ->
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(7.dp))
                                                .background(nexa.urgRedBg)
                                                .padding(horizontal = 7.dp, vertical = 4.dp)
                                        ) {
                                            Image(
                                                painter = painterResource(id = spec.drawableRes),
                                                contentDescription = spec.label,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Column {
                                                Text(spec.label, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = nexa.urgRedText)
                                                Text(formatPrettyDate(log.logicalDate), fontSize = 9.sp, color = nexa.urgRedText.copy(alpha = 0.8f))
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Actions Row
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedButton(onClick = { viewModel.logDetoxEvent(habit, DetoxEventType.CLEAN) }) {
                                Text("Clean Day", fontSize = 11.sp)
                            }
                            if (isTodayLeverage) {
                                OutlinedButton(onClick = { viewModel.logDetoxEvent(habit, DetoxEventType.LEVERAGE_OK) }) {
                                    Text("Leverage OK", fontSize = 11.sp)
                                }
                            }
                            OutlinedButton(onClick = { viewModel.logDetoxEvent(habit, DetoxEventType.SKIP) }) {
                                Text("Skip Day", fontSize = 11.sp)
                            }
                            OutlinedButton(onClick = { viewModel.logDetoxEvent(habit, DetoxEventType.SLIP) }) {
                                Text("Slip", fontSize = 11.sp, color = nexa.coral)
                            }
                            Button(
                                onClick = { confirmBreachHabit = habit },
                                colors = ButtonDefaults.buttonColors(containerColor = nexa.coral)
                            ) {
                                Text("Leverage Breach", fontSize = 11.sp)
                            }
                            TextButton(onClick = { editingHabit = habit; showHabitEditor = true }) {
                                Text("Edit", fontSize = 11.sp)
                            }
                            TextButton(onClick = { viewModel.deleteDetoxHabit(habit.id) }) {
                                Text("Delete", fontSize = 11.sp, color = nexa.coral)
                            }
                        }
                    }
                }
            }
        }

        item(key = "detox_bottom_pad") { Spacer(Modifier.height(78.dp)) }
    }

    if (showHabitEditor) {
        DetoxHabitEditorDialog(
            existing = editingHabit,
            onDismiss = { showHabitEditor = false; editingHabit = null },
            onSave = { updated ->
                viewModel.saveDetoxHabit(updated)
                showHabitEditor = false
                editingHabit = null
            }
        )
    }

    confirmBreachHabit?.let { habit ->
        var breachNote by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { confirmBreachHabit = null },
            title = { Text("Confirm Leverage Limit Breach") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Exceeding the custom leverage limit for '${habit.name}' will immediately reset BOTH its streak AND all active positive badges, and award a negative Leverage Breach badge. Other habits remain untouched.",
                        fontSize = 12.5.sp
                    )
                    OutlinedTextField(
                        value = breachNote,
                        onValueChange = { breachNote = it },
                        label = { Text("Optional Note / Trigger") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.logDetoxEvent(habit, DetoxEventType.LEVERAGE_BREACH, breachNote)
                        confirmBreachHabit = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = nexa.coral)
                ) { Text("Reset Streak & Badges") }
            },
            dismissButton = {
                TextButton(onClick = { confirmBreachHabit = null }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DetoxHabitEditorDialog(
    existing: DetoxHabitEntity?,
    onDismiss: () -> Unit,
    onSave: (DetoxHabitEntity) -> Unit
) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var regularRule by remember { mutableStateOf(existing?.regularRule ?: "No indulgence on regular days") }
    var leverageRuleText by remember { mutableStateOf(existing?.leverageRuleText ?: "") }
    var timeLimitStr by remember { mutableStateOf(existing?.leverageTimeLimitMinutes?.toString() ?: "") }
    var replacement by remember { mutableStateOf(existing?.replacementAction ?: "") }
    var leverageDatesCsv by remember { mutableStateOf(existing?.leverageDatesCsv ?: "") }
    val selectedWeekdays = remember {
        mutableStateOf(
            existing?.leverageWeekdaysCsv?.split(",")?.mapNotNull { it.trim().toIntOrNull() }?.toSet() ?: emptySet()
        )
    }
    val dayNames = listOf(1 to "Mon", 2 to "Tue", 3 to "Wed", 4 to "Thu", 5 to "Fri", 6 to "Sat", 7 to "Sun")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Add Detox Habit" else "Edit Detox Habit") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Habit to Break / Control") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = regularRule, onValueChange = { regularRule = it }, label = { Text("Regular Day Rule") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = leverageRuleText,
                    onValueChange = { leverageRuleText = it },
                    label = { Text("Custom Leverage Limit (Free text, e.g. Eat 1 burger)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = timeLimitStr,
                    onValueChange = { timeLimitStr = it.filter { ch -> ch.isDigit() }.take(3) },
                    label = { Text("Optional Time Limit in Minutes (Leave blank to remove)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Weekly Leverage Days", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    dayNames.forEach { (isoDay, lbl) ->
                        val active = isoDay in selectedWeekdays.value
                        FilterChip(
                            selected = active,
                            onClick = {
                                selectedWeekdays.value = if (active) selectedWeekdays.value - isoDay else selectedWeekdays.value + isoDay
                            },
                            label = { Text(lbl, fontSize = 11.sp) }
                        )
                    }
                }
                OutlinedTextField(
                    value = leverageDatesCsv,
                    onValueChange = { leverageDatesCsv = it },
                    label = { Text("Specific Leverage Dates (YYYY-MM-DD, comma-separated)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(value = replacement, onValueChange = { replacement = it }, label = { Text("Healthy Replacement Action") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val nowMs = System.currentTimeMillis()
                    onSave(
                        DetoxHabitEntity(
                            id = existing?.id ?: "detox_${UUID.randomUUID()}",
                            name = name.trim(),
                            regularRule = regularRule.trim(),
                            leverageRuleText = leverageRuleText.trim(),
                            leverageTimeLimitMinutes = timeLimitStr.toIntOrNull(),
                            leverageWeekdaysCsv = selectedWeekdays.value.sorted().joinToString(","),
                            leverageDatesCsv = leverageDatesCsv.trim(),
                            replacementAction = replacement.trim(),
                            streakAnchorEpochMs = existing?.streakAnchorEpochMs ?: nowMs,
                            createdAtEpochMs = existing?.createdAtEpochMs ?: nowMs
                        )
                    )
                },
                enabled = name.isNotBlank()
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
