package com.nexa.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Notes
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexa.app.domain.GoalUrgencyStage
import com.nexa.app.domain.MainTab
import com.nexa.app.domain.Workspace
import com.nexa.app.ui.components.AlertSeverity
import com.nexa.app.ui.components.NexaAlertBannerData
import com.nexa.app.ui.components.NexaAuroraBackdrop
import com.nexa.app.ui.components.SlidingAlertBanner
import com.nexa.app.ui.components.nexaGlassPanel
import com.nexa.app.ui.theme.LocalNexaGlass
import com.nexa.app.ui.viewmodel.NexaViewModel
import kotlinx.coroutines.delay

@Composable
fun MainShell(
    viewModel: NexaViewModel,
    onImportJson: () -> Unit,
    onExportJson: () -> Unit
) {
    val g = LocalNexaGlass.current
    val settings by viewModel.settings.collectAsState()
    val workspace by viewModel.workspace.collectAsState()
    val activeTab by viewModel.activeTab.collectAsState()
    val selectedDate by viewModel.selectedDate.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val tasks by viewModel.tasks.collectAsState()
    val subtasks by viewModel.subtasks.collectAsState()
    val completions by viewModel.completions.collectAsState()
    val taskDayNotes by viewModel.taskDayNotes.collectAsState()
    val taskHistory by viewModel.taskHistory.collectAsState()
    val dailyNotes by viewModel.dailyNotes.collectAsState()
    val dailyNotesList by viewModel.dailyNotesList.collectAsState()
    val personalNotes by viewModel.personalNotes.collectAsState()
    val goalUiModels by viewModel.goalUiModels.collectAsState()
    val detoxHabits by viewModel.detoxHabits.collectAsState()
    val detoxUiModels by viewModel.detoxUiModels.collectAsState()
    val dailyAnchors by viewModel.dailyAnchors.collectAsState()
    val legacyMetadata by viewModel.legacyMetadata.collectAsState()

    val taskFilter by viewModel.taskFilter.collectAsState()
    val goalFilter by viewModel.goalFilter.collectAsState()
    val notesFilter by viewModel.notesFilter.collectAsState()
    val statusMessage by viewModel.statusMessage.collectAsState()

    val dismissedContextualIds = remember { mutableStateListOf<String>() }

    // Auto-dismiss transient live status sliding alert after 4 seconds
    LaunchedEffect(statusMessage) {
        if (statusMessage != null) {
            delay(4000)
            viewModel.clearStatusMessage()
        }
    }

    // Build prioritized sliding alert banner
    val overdueGoalsCount = remember(goalUiModels) {
        goalUiModels.count { !it.entity.isCompleted && it.urgencyStage == GoalUrgencyStage.RED }
    }
    val rolledOverCount = remember(tasks, workspace) {
        tasks.count { it.workspace == workspace.name && it.isRolledOver && !it.isCompleted }
    }
    val unscheduledCount = remember(tasks, workspace) {
        tasks.count { it.workspace == workspace.name && it.taskType == "UNSCHEDULED" && !it.isCompleted }
    }

    val activeAlert: NexaAlertBannerData? = remember(
        statusMessage,
        overdueGoalsCount,
        rolledOverCount,
        unscheduledCount,
        activeTab,
        workspace,
        dismissedContextualIds.toList()
    ) {
        val msg = statusMessage
        when {
            msg != null -> {
                val lower = msg.lowercase()
                val sev = when {
                    "fail" in lower || "error" in lower || "incorrect" in lower -> AlertSeverity.ERROR
                    "imported" in lower || "restored" in lower || "exported" in lower || "sent" in lower -> AlertSeverity.SUCCESS
                    else -> AlertSeverity.INFO
                }
                NexaAlertBannerData(
                    id = "status_$msg",
                    title = when (sev) {
                        AlertSeverity.SUCCESS -> "Sync Complete"
                        AlertSeverity.ERROR -> "Action Failed"
                        else -> "Nexa Update"
                    },
                    message = msg,
                    severity = sev
                )
            }
            activeTab != MainTab.PERSONAL_NOTES && overdueGoalsCount > 0 && "ctx_overdue_goals" !in dismissedContextualIds && workspace == Workspace.PERSONAL -> {
                NexaAlertBannerData(
                    id = "ctx_overdue_goals",
                    title = "$overdueGoalsCount Urgent Goal(s)",
                    message = "Due today or overdue — tap to review horizon goals.",
                    severity = AlertSeverity.ERROR,
                    actionLabel = "Goals",
                    onAction = { viewModel.setActiveTab(MainTab.GOALS) }
                )
            }
            activeTab == MainTab.TASKS && rolledOverCount > 0 && "ctx_rolled_${workspace.name}" !in dismissedContextualIds -> {
                NexaAlertBannerData(
                    id = "ctx_rolled_${workspace.name}",
                    title = "$rolledOverCount Rolled-Over Task(s)",
                    message = "Carried forward from earlier dates in ${workspace.label}.",
                    severity = AlertSeverity.WARNING,
                    actionLabel = "Filter",
                    onAction = {
                        viewModel.updateTaskFilter { it.copy(statusFilter = "ROLLED") }
                        dismissedContextualIds.add("ctx_rolled_${workspace.name}")
                    }
                )
            }
            activeTab == MainTab.TASKS && unscheduledCount > 0 && "ctx_unsched_${workspace.name}" !in dismissedContextualIds -> {
                NexaAlertBannerData(
                    id = "ctx_unsched_${workspace.name}",
                    title = "$unscheduledCount Unscheduled Task(s)",
                    message = "Assign a date anytime (excluded from 12 AM alerts).",
                    severity = AlertSeverity.INFO,
                    actionLabel = "View",
                    onAction = {
                        viewModel.updateTaskFilter { it.copy(typeFilter = "UNSCHEDULED") }
                        dismissedContextualIds.add("ctx_unsched_${workspace.name}")
                    }
                )
            }
            else -> null
        }
    }

    val navTabs = if (workspace == Workspace.PERSONAL) {
        listOf(
            MainTab.TASKS to "Today",
            MainTab.GOALS to "Goals",
            MainTab.PERSONAL_NOTES to "Notes",
            MainTab.DETOX to "Detox"
        )
    } else {
        listOf(
            MainTab.TASKS to "Today",
            MainTab.RECORDS to "Perf",
            MainTab.SETTINGS to "Settings"
        )
    }

    NexaAuroraBackdrop(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .nexaGlassPanel(shape = RoundedCornerShape(18.dp), strong = true)
                        .padding(horizontal = 11.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(g.neonCyan)
                        )
                        Text(
                            text = "NEXA",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 2.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    // Sleek Obsidian & Emerald segmented workspace switch
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (g.isDark) Color(0x8808120F) else Color(0x140D201A))
                            .border(0.75.dp, g.glassBorderTop.copy(alpha = 0.32f), RoundedCornerShape(999.dp))
                            .padding(2.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Workspace.entries.forEach { ws ->
                            val selected = workspace == ws
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(
                                        if (selected) g.neonCyan else Color.Transparent
                                    )
                                    .clickable { viewModel.setWorkspace(ws) }
                                    .padding(horizontal = 11.dp, vertical = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = ws.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontSize = 11.sp,
                                    color = if (selected) {
                                        if (g.isDark) Color(0xFF041A12) else Color.White
                                    } else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (workspace == Workspace.PERSONAL) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (activeTab == MainTab.RECORDS) g.neonCyan.copy(alpha = 0.18f) else Color.Transparent)
                                    .border(
                                        0.75.dp,
                                        if (activeTab == MainTab.RECORDS) g.neonCyan.copy(alpha = 0.45f) else g.glassBorderTop.copy(alpha = 0.25f),
                                        RoundedCornerShape(10.dp)
                                    )
                                    .clickable { viewModel.setActiveTab(MainTab.RECORDS) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Analytics,
                                    contentDescription = "Records",
                                    tint = if (activeTab == MainTab.RECORDS) g.neonCyan else g.subtleText,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (activeTab == MainTab.SETTINGS) g.neonCyan.copy(alpha = 0.18f) else Color.Transparent)
                                    .border(
                                        0.75.dp,
                                        if (activeTab == MainTab.SETTINGS) g.neonCyan.copy(alpha = 0.45f) else g.glassBorderTop.copy(alpha = 0.25f),
                                        RoundedCornerShape(10.dp)
                                    )
                                    .clickable { viewModel.setActiveTab(MainTab.SETTINGS) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Settings,
                                    contentDescription = "Settings",
                                    tint = if (activeTab == MainTab.SETTINGS) g.neonCyan else g.subtleText,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (g.isDark) Color(0x4014231F) else Color(0x120D201A))
                                .border(0.75.dp, g.glassBorderTop.copy(alpha = 0.30f), RoundedCornerShape(10.dp))
                                .clickable { viewModel.setDarkTheme(!settings.isDarkTheme) },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (settings.isDarkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                                contentDescription = "Toggle Theme",
                                tint = if (settings.isDarkTheme) g.neonAmber else g.neonIndigo,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            },
            bottomBar = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(58.dp)
                            .nexaGlassPanel(
                                shape = RoundedCornerShape(22.dp),
                                strong = true,
                                accentBorder = g.neonCyan.copy(alpha = 0.30f)
                            )
                            .padding(horizontal = 5.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        navTabs.forEach { (tab, label) ->
                            val selected = activeTab == tab
                            val icon = when (tab) {
                                MainTab.TASKS -> Icons.Default.CheckCircle
                                MainTab.GOALS -> Icons.Default.Flag
                                MainTab.DETOX -> Icons.Default.SelfImprovement
                                MainTab.RECORDS -> Icons.Default.Analytics
                                MainTab.SETTINGS -> Icons.Default.Settings
                                MainTab.PERSONAL_NOTES -> Icons.Default.Notes
                            }
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(17.dp))
                                    .background(
                                        if (selected) g.neonCyan.copy(alpha = 0.16f) else Color.Transparent
                                    )
                                    .then(
                                        if (selected) {
                                            Modifier.border(
                                                0.75.dp,
                                                g.neonCyan.copy(alpha = 0.36f),
                                                RoundedCornerShape(17.dp)
                                            )
                                        } else Modifier
                                    )
                                    .clickable { viewModel.setActiveTab(tab) }
                                    .padding(vertical = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = label,
                                    tint = if (selected) g.neonCyan else g.subtleText,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 10.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) g.neonCyan else g.subtleText
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    SlidingAlertBanner(
                        alert = activeAlert,
                        onDismiss = {
                            val current = activeAlert ?: return@SlidingAlertBanner
                            if (current.id.startsWith("status_")) {
                                viewModel.clearStatusMessage()
                            } else {
                                dismissedContextualIds.add(current.id)
                            }
                        }
                    )

                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        when (activeTab) {
                            MainTab.TASKS -> TasksScreen(
                                workspace = workspace,
                                selectedDate = selectedDate,
                                settings = settings,
                                categories = categories,
                                tasks = tasks,
                                subtasks = subtasks,
                                completions = completions,
                                taskDayNotes = taskDayNotes,
                                taskHistory = taskHistory,
                                dailyNotes = dailyNotes,
                                dailyAnchors = dailyAnchors,
                                goals = goalUiModels,
                                detoxHabits = detoxHabits,
                                detoxUiModels = detoxUiModels,
                                personalNotes = personalNotes,
                                filter = taskFilter,
                                onSelectDate = viewModel::setSelectedDate,
                                onUpdateFilter = viewModel::updateTaskFilter,
                                onSaveTask = viewModel::saveTask,
                                onToggleTaskCompletion = viewModel::toggleTaskCompletion,
                                onToggleSubtask = viewModel::toggleSubtask,
                                onUpdateSubtasksList = viewModel::updateSubtasksList,
                                onTogglePin = viewModel::toggleTaskPin,
                                onUpdateCustomFill = viewModel::updateTaskCustomFill,
                                onDelayTask = viewModel::delayTask,
                                onScheduleUnscheduled = viewModel::scheduleUnscheduledTask,
                                onDeleteTask = viewModel::deleteTask,
                                onUpdateTaskDayNote = viewModel::updateTaskDayNoteDebounced,
                                onUpdateDailyNote = viewModel::updateDailyNoteDebounced,
                                onUpsertCategory = viewModel::upsertCategory,
                                onDeleteCategory = viewModel::deleteCategory,
                                onAddAnchor = viewModel::addDailyAnchor,
                                onDeleteAnchor = viewModel::deleteDailyAnchor,
                                onOpenPinnedNotes = viewModel::openPersonalNotesPinnedOn,
                                onOpenCheckIn = viewModel::openReviewPopup,
                                onOpenGoals = { viewModel.setActiveTab(MainTab.GOALS) },
                                onOpenDetox = { viewModel.setActiveTab(MainTab.DETOX) },
                                onOpenAllNotes = { viewModel.setActiveTab(MainTab.PERSONAL_NOTES) },
                                onQuickRollNextDay = { task -> viewModel.quickRollToNextDay(task, selectedDate) }
                            )
                            MainTab.GOALS -> GoalsScreen(
                                goals = goalUiModels,
                                categories = categories,
                                filter = goalFilter,
                                onUpdateFilter = viewModel::updateGoalFilter,
                                onSaveGoal = viewModel::saveGoal,
                                onToggleGoalComplete = viewModel::toggleGoalComplete,
                                onToggleMilestone = viewModel::toggleGoalMilestone,
                                onDelayGoal = viewModel::delayGoal,
                                onDeleteGoal = viewModel::deleteGoal
                            )
                            MainTab.DETOX -> DetoxScreen(
                                habits = detoxUiModels,
                                onSaveHabit = viewModel::saveDetoxHabit,
                                onDeleteHabit = viewModel::deleteDetoxHabit,
                                onLogEvent = viewModel::logDetoxEvent
                            )
                            MainTab.RECORDS -> RecordsScreen(
                                workspace = workspace,
                                tasks = tasks,
                                completions = completions,
                                taskHistory = taskHistory,
                                dailyNotesList = dailyNotesList,
                                onImportJson = onImportJson,
                                onExportJson = onExportJson,
                                onOpenDay = { date -> viewModel.openDayInTasks(date, workspace) }
                            )
                            MainTab.SETTINGS -> SettingsScreen(
                                settings = settings,
                                legacyMetadata = legacyMetadata,
                                onSetFlagSecure = viewModel::setFlagSecure,
                                onSetAppLock = viewModel::setAppLock,
                                onSetUncheckedAlertEnabled = viewModel::setUncheckedAlertEnabled,
                                onSetUncheckedAlertTime = viewModel::setUncheckedAlertTime,
                                onTestNotification = viewModel::fireTestNotification,
                                onSetRolloverEnabled = viewModel::setRolloverEnabled,
                                onSetRolloverColor = viewModel::setRolloverColor,
                                onSetRolloverIntensity = viewModel::setRolloverIntensity,
                                onSetUnscheduledColor = viewModel::setUnscheduledColor,
                                onSetUnscheduledOpacity = viewModel::setUnscheduledOpacity,
                                onSetDarkTheme = viewModel::setDarkTheme,
                                onSetCompactDensity = viewModel::setCompactDensity,
                                onSetThemePreset = viewModel::setThemePreset,
                                onSetCustomAccentHex = viewModel::setCustomAccentHex,
                                onSetGlassOpacity = viewModel::setGlassOpacity,
                                onSetAuroraIntensity = viewModel::setAuroraIntensity,
                                onSetSpecularRimEnabled = viewModel::setSpecularRimEnabled,
                                onImportJson = onImportJson,
                                onExportJson = onExportJson
                            )
                            MainTab.PERSONAL_NOTES -> PersonalNotesScreen(
                                notes = personalNotes,
                                filter = notesFilter,
                                isGridMode = settings.personalNotesGridMode,
                                onUpdateFilter = viewModel::updateNotesFilter,
                                onToggleGridMode = viewModel::setPersonalNotesGridMode,
                                onSaveNote = viewModel::savePersonalNote,
                                onToggleChecklistItem = viewModel::togglePersonalNoteChecklistItem,
                                onDeleteNote = viewModel::deletePersonalNote,
                                onBack = { viewModel.setActiveTab(MainTab.TASKS) }
                            )
                        }
                    }
                }
            }
        }
    }
}
