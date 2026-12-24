package com.nexa.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import com.nexa.app.data.db.CategoryEntity
import com.nexa.app.data.db.GoalEntity
import com.nexa.app.data.db.GoalMilestoneEntity
import com.nexa.app.domain.GoalFilterState
import com.nexa.app.domain.GoalTier
import com.nexa.app.domain.GoalUiModel
import com.nexa.app.domain.GoalUrgencyStage
import com.nexa.app.domain.LogicalDayEngine
import com.nexa.app.ui.components.DelayItemDialog
import com.nexa.app.ui.components.NexaDatePickerField
import com.nexa.app.ui.components.nexaGlassPanel
import com.nexa.app.ui.theme.ColorUtils
import com.nexa.app.ui.theme.LocalNexaGlass
import androidx.compose.ui.graphics.Color
import java.time.LocalDate
import java.util.UUID

@Composable
fun GoalsScreen(
    goals: List<GoalUiModel>,
    categories: List<CategoryEntity>,
    filter: GoalFilterState,
    onUpdateFilter: ((GoalFilterState) -> GoalFilterState) -> Unit,
    onSaveGoal: (GoalEntity, List<GoalMilestoneEntity>) -> Unit,
    onToggleGoalComplete: (GoalEntity) -> Unit,
    onToggleMilestone: (GoalMilestoneEntity) -> Unit,
    onDelayGoal: (GoalEntity, String, String) -> Unit,
    onDeleteGoal: (String) -> Unit
) {
    var showAddEdit by remember { mutableStateOf(false) }
    var editingGoal by remember { mutableStateOf<GoalUiModel?>(null) }
    var delayingGoal by remember { mutableStateOf<GoalEntity?>(null) }

    val filtered = remember(goals, filter) {
        goals.filter { g ->
            val matchesTier = filter.tierFilter == null || g.tier == filter.tierFilter
            val matchesStatus = when (filter.statusFilter) {
                "ACTIVE" -> !g.entity.isCompleted
                "DONE" -> g.entity.isCompleted
                "ROLLED" -> g.entity.isRolledOver
                else -> true
            }
            val matchesCat = filter.categoryIdFilter == null || g.entity.categoryId == filter.categoryIdFilter
            matchesTier && matchesStatus && matchesCat
        }
    }

    val g = LocalNexaGlass.current
    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingGoal = null
                    showAddEdit = true
                },
                containerColor = g.neonCyan,
                contentColor = Color(0xFF041320)
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Goal")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 12.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (filter.isActive) {
                    FilterChip(
                        selected = false,
                        onClick = { onUpdateFilter { GoalFilterState() } },
                        label = { Text("Clear") },
                        leadingIcon = { Icon(Icons.Default.Clear, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                }
                GoalTier.entries.forEach { tier ->
                    FilterChip(
                        selected = filter.tierFilter == tier,
                        onClick = {
                            onUpdateFilter { it.copy(tierFilter = if (it.tierFilter == tier) null else tier) }
                        },
                        label = { Text(tier.label) }
                    )
                }
                listOf("ACTIVE" to "Active", "DONE" to "Done", "ROLLED" to "Rolled Over").forEach { (k, lbl) ->
                    FilterChip(
                        selected = filter.statusFilter == k,
                        onClick = {
                            onUpdateFilter { it.copy(statusFilter = if (it.statusFilter == k) "ALL" else k) }
                        },
                        label = { Text(lbl) }
                    )
                }
                categories.forEach { cat ->
                    FilterChip(
                        selected = filter.categoryIdFilter == cat.id,
                        onClick = {
                            onUpdateFilter { it.copy(categoryIdFilter = if (it.categoryIdFilter == cat.id) null else cat.id) }
                        },
                        label = { Text(cat.name) }
                    )
                }
            }

            if (filtered.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        "No goals yet. Tap + to create Short-Term, Mid-Term, or Long-Term goals.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 84.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GoalTier.entries.forEach { tier ->
                        val section = filtered.filter { it.tier == tier }
                        if (section.isNotEmpty()) {
                            item(key = "header_${tier.name}") {
                                Text(
                                    text = "${tier.label} (${section.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(top = 6.dp)
                                )
                            }
                            items(section, key = { it.entity.id }) { goalUi ->
                                GoalCard(
                                    goalUi = goalUi,
                                    onToggleComplete = { onToggleGoalComplete(goalUi.entity) },
                                    onToggleMilestone = onToggleMilestone,
                                    onEdit = {
                                        editingGoal = goalUi
                                        showAddEdit = true
                                    },
                                    onDelay = { delayingGoal = goalUi.entity },
                                    onDelete = { onDeleteGoal(goalUi.entity.id) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddEdit) {
        AddEditGoalDialog(
            categories = categories,
            existing = editingGoal,
            onDismiss = { showAddEdit = false },
            onSave = { g, ms ->
                onSaveGoal(g, ms)
                showAddEdit = false
            }
        )
    }

    val dGoal = delayingGoal
    if (dGoal != null) {
        DelayItemDialog(
            title = dGoal.title,
            initialDate = dGoal.targetDate,
            onDismiss = { delayingGoal = null },
            onConfirm = { reason, newDate ->
                onDelayGoal(dGoal, reason, newDate)
                delayingGoal = null
            }
        )
    }
}

@Composable
private fun GoalCard(
    goalUi: GoalUiModel,
    onToggleComplete: () -> Unit,
    onToggleMilestone: (GoalMilestoneEntity) -> Unit,
    onEdit: () -> Unit,
    onDelay: () -> Unit,
    onDelete: () -> Unit
) {
    val accent = ColorUtils.goalUrgencyColor(goalUi.urgencyStage)
    val badgeText = when (goalUi.urgencyStage) {
        GoalUrgencyStage.COMPLETED -> "Completed · On Track"
        GoalUrgencyStage.RED -> if (goalUi.daysRemaining < 0) "Overdue (${-goalUi.daysRemaining}d)" else "Due Today"
        GoalUrgencyStage.ORANGE -> "${goalUi.daysRemaining}d left"
        GoalUrgencyStage.YELLOW -> "${goalUi.daysRemaining}d left"
        GoalUrgencyStage.GREEN -> "${goalUi.daysRemaining}d left"
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .nexaGlassPanel(shape = RoundedCornerShape(18.dp), accentBorder = accent.copy(alpha = 0.65f)),
        color = Color.Transparent
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .width(6.dp)
                    .height(100.dp)
                    .background(accent)
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Checkbox(
                            checked = goalUi.entity.isCompleted,
                            onCheckedChange = { onToggleComplete() }
                        )
                        Column {
                            Text(
                                text = goalUi.entity.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Target: ${goalUi.entity.targetDate} · ${goalUi.category?.name ?: "General"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Surface(
                        color = accent.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = badgeText,
                            color = accent,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                if (goalUi.entity.notes.isNotBlank()) {
                    Text(goalUi.entity.notes, style = MaterialTheme.typography.bodySmall)
                }

                if (!goalUi.entity.delayReason.isNullOrBlank()) {
                    Text(
                        text = "Delayed ×${goalUi.entity.delayCount}: ${goalUi.entity.delayReason}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                if (goalUi.milestones.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        goalUi.milestones.forEach { ms ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = ms.isCompleted,
                                    onCheckedChange = { onToggleMilestone(ms) },
                                    modifier = Modifier.size(28.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "${ms.title} (${ms.targetDate})",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDelay) {
                        Icon(Icons.Default.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Delay")
                    }
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit Goal")
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete Goal")
                    }
                }
            }
        }
    }
}

@Composable
private fun AddEditGoalDialog(
    categories: List<CategoryEntity>,
    existing: GoalUiModel?,
    onDismiss: () -> Unit,
    onSave: (GoalEntity, List<GoalMilestoneEntity>) -> Unit
) {
    val goalId = remember { existing?.entity?.id ?: "goal_${UUID.randomUUID()}" }
    var title by remember { mutableStateOf(existing?.entity?.title ?: "") }
    var notes by remember { mutableStateOf(existing?.entity?.notes ?: "") }
    var categoryId by remember { mutableStateOf(existing?.entity?.categoryId ?: "cat_general") }
    var targetDate by remember {
        mutableStateOf(existing?.entity?.targetDate ?: LocalDate.now().plusDays(14).toString())
    }
    val milestones = remember {
        mutableStateListOf<GoalMilestoneEntity>().apply {
            addAll(existing?.milestones.orEmpty())
        }
    }
    var msTitle by remember { mutableStateOf("") }
    var msDate by remember { mutableStateOf(LocalDate.now().plusDays(5).toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "New Goal" else "Edit Goal") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Goal Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes / Why") },
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                NexaDatePickerField(
                    label = "Target Date",
                    selectedDate = targetDate,
                    onDateSelected = { targetDate = it }
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    categories.forEach { cat ->
                        FilterChip(
                            selected = categoryId == cat.id,
                            onClick = { categoryId = cat.id },
                            label = { Text(cat.name) }
                        )
                    }
                }
                Text("Milestones (${milestones.size})", style = MaterialTheme.typography.labelMedium)
                OutlinedTextField(
                    value = msTitle,
                    onValueChange = { msTitle = it },
                    label = { Text("Milestone title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    NexaDatePickerField(
                        label = "Milestone Date",
                        selectedDate = msDate,
                        onDateSelected = { msDate = it },
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        enabled = msTitle.isNotBlank(),
                        onClick = {
                            milestones += GoalMilestoneEntity(
                                id = "ms_${UUID.randomUUID()}",
                                goalId = goalId,
                                title = msTitle.trim(),
                                targetDate = msDate,
                                isCompleted = false,
                                sortOrder = milestones.size
                            )
                            msTitle = ""
                        }
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Add milestone")
                    }
                }
                milestones.forEachIndexed { idx, m ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("• ${m.title} (${m.targetDate})", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                        IconButton(onClick = { milestones.removeAt(idx) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Remove")
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = title.isNotBlank(),
                onClick = {
                    val parsed = LogicalDayEngine.parseDateOrNull(targetDate) ?: LocalDate.now().plusDays(14)
                    val tier = LogicalDayEngine.goalTierFor(parsed).name
                    val now = System.currentTimeMillis()
                    val entity = GoalEntity(
                        id = goalId,
                        title = title.trim(),
                        notes = notes.trim(),
                        categoryId = categoryId,
                        tier = tier,
                        targetDate = targetDate,
                        originalTargetDate = existing?.entity?.originalTargetDate ?: targetDate,
                        isCompleted = existing?.entity?.isCompleted ?: false,
                        isRolledOver = existing?.entity?.isRolledOver ?: false,
                        delayReason = existing?.entity?.delayReason,
                        delayCount = existing?.entity?.delayCount ?: 0,
                        createdAtEpochMs = existing?.entity?.createdAtEpochMs ?: now,
                        updatedAtEpochMs = now
                    )
                    onSave(entity, milestones.mapIndexed { i, m -> m.copy(sortOrder = i) })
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
