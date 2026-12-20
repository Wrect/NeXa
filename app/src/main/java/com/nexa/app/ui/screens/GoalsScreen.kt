package com.nexa.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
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
import androidx.compose.runtime.mutableStateListOf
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
import com.nexa.app.data.db.GoalEntity
import com.nexa.app.data.db.GoalMilestoneEntity
import com.nexa.app.domain.GoalTier
import com.nexa.app.domain.LogicalDayEngine
import com.nexa.app.ui.components.CompactBadge
import com.nexa.app.ui.components.DelayItemDialog
import com.nexa.app.ui.components.GoalUrgencyBadge
import com.nexa.app.ui.components.SectionHeaderRow
import com.nexa.app.ui.components.computeGoalUrgencyStage
import com.nexa.app.ui.components.formatPrettyDate
import com.nexa.app.ui.theme.LocalNexaColors
import com.nexa.app.ui.theme.NexaColorUtils
import com.nexa.app.ui.viewmodel.GoalFilterState
import com.nexa.app.ui.viewmodel.NexaUiState
import com.nexa.app.ui.viewmodel.NexaViewModel

@Composable
fun GoalsScreen(
    uiState: NexaUiState,
    filter: GoalFilterState,
    viewModel: NexaViewModel
) {
    val nexa = LocalNexaColors.current
    val settings = uiState.settings
    val rolloverAccent = NexaColorUtils.parseHexColor(settings.rolloverColorHex, Color(0xFFFF6B00))
    val categoriesMap = remember(uiState.categories) { uiState.categories.associateBy { it.id } }
    val milestonesByGoal = remember(uiState.milestones) { uiState.milestones.groupBy { it.goalId } }

    var showGoalEditor by remember { mutableStateOf(false) }
    var editingGoal by remember { mutableStateOf<GoalEntity?>(null) }
    var delayingGoal by remember { mutableStateOf<GoalEntity?>(null) }

    val filteredGoals = remember(uiState.goals, filter) {
        uiState.goals.filter { g ->
            val tier = LogicalDayEngine.classifyGoalTier(g.targetDate)
            if (filter.tier != null && tier != filter.tier) return@filter false
            if (filter.categoryId != null && g.categoryId != filter.categoryId) return@filter false
            val stOk = when (filter.status) {
                "ACTIVE" -> !g.isCompleted
                "DONE" -> g.isCompleted
                "ROLLED_OVER" -> g.isRolledOver
                else -> true
            }
            stOk
        }
    }

    val shortTerm = filteredGoals.filter { LogicalDayEngine.classifyGoalTier(it.targetDate) == GoalTier.SHORT_TERM }
    val midTerm = filteredGoals.filter { LogicalDayEngine.classifyGoalTier(it.targetDate) == GoalTier.MID_TERM }
    val longTerm = filteredGoals.filter { LogicalDayEngine.classifyGoalTier(it.targetDate) == GoalTier.LONG_TERM }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Unified Top Filter Tabs for Goals
        item(key = "goal_filters") {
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
                        onClick = { viewModel.clearGoalFilter() },
                        label = { Text("Clear", fontSize = 11.sp) },
                        leadingIcon = { Icon(Icons.Default.Clear, contentDescription = null, modifier = Modifier.size(14.dp)) }
                    )
                }
                GoalTier.entries.forEach { tier ->
                    FilterChip(
                        selected = filter.tier == tier,
                        onClick = { viewModel.updateGoalFilter { it.copy(tier = if (it.tier == tier) null else tier) } },
                        label = { Text("${tier.label} (${tier.subtitle})", fontSize = 11.sp) }
                    )
                }
                FilterChip(
                    selected = filter.status == "ACTIVE",
                    onClick = { viewModel.updateGoalFilter { it.copy(status = if (it.status == "ACTIVE") "ALL" else "ACTIVE") } },
                    label = { Text("Active", fontSize = 11.sp) }
                )
                FilterChip(
                    selected = filter.status == "DONE",
                    onClick = { viewModel.updateGoalFilter { it.copy(status = if (it.status == "DONE") "ALL" else "DONE") } },
                    label = { Text("Done", fontSize = 11.sp) }
                )
                FilterChip(
                    selected = filter.status == "ROLLED_OVER",
                    onClick = { viewModel.updateGoalFilter { it.copy(status = if (it.status == "ROLLED_OVER") "ALL" else "ROLLED_OVER") } },
                    label = { Text("Rolled Over", fontSize = 11.sp) }
                )
                Button(onClick = { editingGoal = null; showGoalEditor = true }) {
                    Text("+ Goal", fontSize = 11.5.sp)
                }
            }
        }

        if (filteredGoals.isEmpty()) {
            item(key = "empty_goals") {
                Surface(
                    shape = RoundedCornerShape(11.dp),
                    color = nexa.cardBg,
                    border = BorderStroke(1.dp, nexa.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("No goals yet", fontWeight = FontWeight.SemiBold, color = nexa.textMuted)
                        Text("Organize Short-Term (<7d), Mid-Term (7–30d), and Long-Term (>30d) horizons.", fontSize = 12.sp, color = nexa.textDim)
                    }
                }
            }
        } else {
            // Short-Term Section (< 1 week)
            if (shortTerm.isNotEmpty()) {
                item(key = "hdr_short") {
                    SectionHeaderRow(title = "Short-Term · < 7 Days", countText = "${shortTerm.size}", accentColor = nexa.urgOrangeText)
                }
                items(shortTerm, key = { it.id }) { goal ->
                    GoalHorizonCard(
                        goal = goal,
                        tier = GoalTier.SHORT_TERM,
                        categoryName = categoriesMap[goal.categoryId]?.name ?: "General",
                        milestones = milestonesByGoal[goal.id].orEmpty(),
                        rolloverAccent = rolloverAccent,
                        rolloverIntensity = settings.rolloverTintIntensity,
                        onToggleGoal = { viewModel.toggleGoal(goal) },
                        onToggleMilestone = { viewModel.toggleMilestone(it) },
                        onDelay = { delayingGoal = goal },
                        onEdit = { editingGoal = goal; showGoalEditor = true },
                        onDelete = { viewModel.deleteGoal(goal.id) }
                    )
                }
            }

            // Mid-Term Section (7 - 30 days)
            if (midTerm.isNotEmpty()) {
                item(key = "hdr_mid") {
                    SectionHeaderRow(title = "Mid-Term · 7–30 Days", countText = "${midTerm.size}", accentColor = MaterialTheme.colorScheme.primary)
                }
                items(midTerm, key = { it.id }) { goal ->
                    GoalHorizonCard(
                        goal = goal,
                        tier = GoalTier.MID_TERM,
                        categoryName = categoriesMap[goal.categoryId]?.name ?: "General",
                        milestones = milestonesByGoal[goal.id].orEmpty(),
                        rolloverAccent = rolloverAccent,
                        rolloverIntensity = settings.rolloverTintIntensity,
                        onToggleGoal = { viewModel.toggleGoal(goal) },
                        onToggleMilestone = { viewModel.toggleMilestone(it) },
                        onDelay = { delayingGoal = goal },
                        onEdit = { editingGoal = goal; showGoalEditor = true },
                        onDelete = { viewModel.deleteGoal(goal.id) }
                    )
                }
            }

            // Long-Term Section (> 30 days) — STRICTLY NO PROGRESS BARS
            if (longTerm.isNotEmpty()) {
                item(key = "hdr_long") {
                    SectionHeaderRow(title = "Long-Term · > 30 Days", countText = "${longTerm.size}", accentColor = MaterialTheme.colorScheme.secondary)
                }
                items(longTerm, key = { it.id }) { goal ->
                    GoalHorizonCard(
                        goal = goal,
                        tier = GoalTier.LONG_TERM,
                        categoryName = categoriesMap[goal.categoryId]?.name ?: "General",
                        milestones = milestonesByGoal[goal.id].orEmpty(),
                        rolloverAccent = rolloverAccent,
                        rolloverIntensity = settings.rolloverTintIntensity,
                        onToggleGoal = { viewModel.toggleGoal(goal) },
                        onToggleMilestone = { viewModel.toggleMilestone(it) },
                        onDelay = { delayingGoal = goal },
                        onEdit = { editingGoal = goal; showGoalEditor = true },
                        onDelete = { viewModel.deleteGoal(goal.id) }
                    )
                }
            }
        }

        item(key = "bottom_pad") { Spacer(Modifier.height(78.dp)) }
    }

    if (showGoalEditor) {
        GoalEditorDialog(
            existingGoal = editingGoal,
            existingMilestones = editingGoal?.let { milestonesByGoal[it.id].orEmpty() } ?: emptyList(),
            categories = uiState.categories,
            onDismiss = { showGoalEditor = false; editingGoal = null },
            onSave = { title, notes, catId, targetDate, msList ->
                viewModel.saveGoal(editingGoal?.id, title, notes, catId, targetDate, msList)
                showGoalEditor = false
                editingGoal = null
            }
        )
    }

    delayingGoal?.let { g ->
        DelayItemDialog(
            itemTitle = g.title,
            defaultNextDate = LogicalDayEngine.formatDate(LogicalDayEngine.currentLogicalDate().plusDays(3)),
            onDismiss = { delayingGoal = null },
            onConfirm = { reason, newDate ->
                viewModel.delayGoal(g, reason, newDate)
                delayingGoal = null
            }
        )
    }
}

@Composable
private fun GoalHorizonCard(
    goal: GoalEntity,
    tier: GoalTier,
    categoryName: String,
    milestones: List<GoalMilestoneEntity>,
    rolloverAccent: Color,
    rolloverIntensity: Float,
    onToggleGoal: () -> Unit,
    onToggleMilestone: (GoalMilestoneEntity) -> Unit,
    onDelay: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val nexa = LocalNexaColors.current
    val allDone = goal.isCompleted || (milestones.isNotEmpty() && milestones.all { it.isCompleted })
    val urgencyStage = computeGoalUrgencyStage(goal.targetDate, allDone)
    val diffDays = LogicalDayEngine.parseDate(goal.targetDate)?.let {
        LogicalDayEngine.daysBetween(LogicalDayEngine.currentLogicalDate(), it)
    }
    val countdownText = when {
        allDone -> "Completed · On Track"
        diffDays == null -> urgencyStage.label
        diffDays == 0L -> "Due Today"
        diffDays > 0L -> "T-${diffDays}d"
        else -> "${kotlin.math.abs(diffDays)}d Overdue"
    }

    val bg = if (goal.isRolledOver) rolloverAccent.copy(alpha = rolloverIntensity) else nexa.cardBg
    val border = if (goal.isRolledOver) rolloverAccent else nexa.border

    // Strictly NO progress bars rendered anywhere on goals (especially Long-Term Goals!)
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = bg,
        border = BorderStroke(if (goal.isRolledOver) 1.5.dp else 1.dp, border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                    CompactBadge(text = tier.label, containerColor = nexa.elevatedBg, contentColor = MaterialTheme.colorScheme.primary)
                    CompactBadge(text = categoryName, containerColor = nexa.elevatedBg, contentColor = nexa.textMuted)
                    CompactBadge(text = formatPrettyDate(goal.targetDate), containerColor = nexa.elevatedBg, contentColor = nexa.textMuted)
                }
                GoalUrgencyBadge(stage = urgencyStage, customLabel = countdownText)
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (allDone) MaterialTheme.colorScheme.primary else Color.Transparent)
                        .border(1.5.dp, if (allDone) MaterialTheme.colorScheme.primary else nexa.textMuted, RoundedCornerShape(6.dp))
                        .clickable { onToggleGoal() },
                    contentAlignment = Alignment.Center
                ) {
                    if (allDone) Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                }
                Text(
                    text = goal.title,
                    style = MaterialTheme.typography.titleSmall,
                    textDecoration = if (allDone) TextDecoration.LineThrough else TextDecoration.None
                )
            }

            if (goal.notes.isNotBlank()) {
                Text(goal.notes, fontSize = 12.sp, color = nexa.textMuted)
            }

            if (goal.isRolledOver) {
                CompactBadge(
                    text = "Auto-Rolled Over (Original: ${formatPrettyDate(goal.originalTargetDate)})",
                    containerColor = rolloverAccent,
                    contentColor = NexaColorUtils.readableForeground(rolloverAccent)
                )
            }
            if (!goal.delayReason.isNullOrBlank()) {
                CompactBadge(
                    text = "Delayed ×${goal.delayCount}: ${goal.delayReason}",
                    containerColor = Color(0xFF273043),
                    contentColor = Color(0xFFF1F5F9)
                )
            }

            if (milestones.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    milestones.forEach { ms ->
                        val msStage = computeGoalUrgencyStage(ms.targetDate, ms.isCompleted)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(7.dp))
                                .background(nexa.elevatedBg)
                                .clickable { onToggleMilestone(ms) }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(if (ms.isCompleted) MaterialTheme.colorScheme.primary else Color.Transparent)
                                    .border(1.5.dp, if (ms.isCompleted) MaterialTheme.colorScheme.primary else nexa.textMuted, RoundedCornerShape(4.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (ms.isCompleted) Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(11.dp))
                            }
                            Text(
                                text = ms.title,
                                fontSize = 12.5.sp,
                                textDecoration = if (ms.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                                modifier = Modifier.weight(1f)
                            )
                            GoalUrgencyBadge(stage = msStage, customLabel = formatPrettyDate(ms.targetDate))
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onDelay) { Text("Delay", fontSize = 11.5.sp) }
                TextButton(onClick = onEdit) { Text("Edit", fontSize = 11.5.sp) }
                TextButton(onClick = onDelete) { Text("Delete", fontSize = 11.5.sp, color = nexa.coral) }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GoalEditorDialog(
    existingGoal: GoalEntity?,
    existingMilestones: List<GoalMilestoneEntity>,
    categories: List<com.nexa.app.data.db.CategoryEntity>,
    onDismiss: () -> Unit,
    onSave: (title: String, notes: String, categoryId: String, targetDate: String, milestones: List<Pair<String, String>>) -> Unit
) {
    val today = LogicalDayEngine.currentLogicalDate()
    var title by remember { mutableStateOf(existingGoal?.title ?: "") }
    var notes by remember { mutableStateOf(existingGoal?.notes ?: "") }
    var targetDate by remember { mutableStateOf(existingGoal?.targetDate ?: LogicalDayEngine.formatDate(today.plusDays(14))) }
    var categoryId by remember { mutableStateOf(existingGoal?.categoryId ?: "cat_general") }
    val draftMilestones = remember {
        mutableStateListOf<Pair<String, String>>().apply {
            existingMilestones.forEach { add(it.title to it.targetDate) }
        }
    }
    var msTitle by remember { mutableStateOf("") }
    var msDate by remember { mutableStateOf(LogicalDayEngine.formatDate(today.plusDays(5))) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existingGoal == null) "New Goal" else "Edit Goal") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Goal Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = targetDate, onValueChange = { targetDate = it }, label = { Text("Target Date (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text(
                    "Horizon auto-classified: ${LogicalDayEngine.classifyGoalTier(targetDate).label} (${LogicalDayEngine.classifyGoalTier(targetDate).subtitle})",
                    fontSize = 11.5.sp,
                    color = LocalNexaColors.current.textMuted
                )
                Text("Category", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    categories.filter { it.id != "cat_unscheduled" }.forEach { cat ->
                        FilterChip(
                            selected = categoryId == cat.id,
                            onClick = { categoryId = cat.id },
                            label = { Text(cat.name, fontSize = 11.sp) }
                        )
                    }
                }
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes") }, minLines = 2, modifier = Modifier.fillMaxWidth())

                Text("Milestones", style = MaterialTheme.typography.labelMedium)
                draftMilestones.forEachIndexed { idx, (mT, mD) ->
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("• $mT ($mD)", fontSize = 12.sp, modifier = Modifier.weight(1f))
                        IconButton(onClick = { draftMilestones.removeAt(idx) }, modifier = Modifier.size(26.dp)) {
                            Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(15.dp))
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(value = msTitle, onValueChange = { msTitle = it }, label = { Text("Milestone") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = msDate, onValueChange = { msDate = it }, label = { Text("Date") }, singleLine = true, modifier = Modifier.weight(0.8f))
                    IconButton(onClick = {
                        if (msTitle.isNotBlank() && LogicalDayEngine.parseDate(msDate) != null) {
                            draftMilestones.add(msTitle.trim() to msDate.trim())
                            msTitle = ""
                        }
                    }) { Icon(Icons.Default.Add, contentDescription = "Add") }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title, notes, categoryId, targetDate.trim(), draftMilestones.toList()) },
                enabled = title.isNotBlank() && LogicalDayEngine.parseDate(targetDate) != null
            ) { Text("Save Goal") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
