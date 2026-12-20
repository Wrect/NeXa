package com.nexa.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nexa.app.domain.MainTab
import com.nexa.app.domain.Workspace
import com.nexa.app.ui.viewmodel.NexaViewModel

@Composable
fun MainShell(
    viewModel: NexaViewModel,
    onImportJson: () -> Unit,
    onExportJson: () -> Unit
) {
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

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusMessage) {
        val msg = statusMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    val navTabs = if (workspace == Workspace.PERSONAL) {
        listOf(
            MainTab.TASKS to "Tasks",
            MainTab.GOALS to "Goals",
            MainTab.DETOX to "Detox",
            MainTab.RECORDS to "Records",
            MainTab.SETTINGS to "Settings"
        )
    } else {
        listOf(
            MainTab.TASKS to "Tasks",
            MainTab.RECORDS to "Performance",
            MainTab.SETTINGS to "Settings"
        )
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            if (activeTab != MainTab.PERSONAL_NOTES) {
                Surface(tonalElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Nexa",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            SingleChoiceSegmentedButtonRow {
                                Workspace.entries.forEachIndexed { idx, ws ->
                                    SegmentedButton(
                                        selected = workspace == ws,
                                        onClick = { viewModel.setWorkspace(ws) },
                                        shape = SegmentedButtonDefaults.itemShape(idx, Workspace.entries.size)
                                    ) {
                                        Text(ws.label)
                                    }
                                }
                            }
                            IconButton(onClick = { viewModel.setDarkTheme(!settings.isDarkTheme) }) {
                                Icon(
                                    imageVector = if (settings.isDarkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                                    contentDescription = "Toggle Theme"
                                )
                            }
                        }

                        // Prominent single-tap Personal Notes bar
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.setActiveTab(MainTab.PERSONAL_NOTES) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Default.Notes,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "Personal Notes (${personalNotes.size}) · Quick Notes, Rants & Ideas",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                                Icon(
                                    Icons.Default.ArrowForward,
                                    contentDescription = "Open Personal Notes",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        bottomBar = {
            if (activeTab != MainTab.PERSONAL_NOTES) {
                NavigationBar {
                    navTabs.forEach { (tab, label) ->
                        val icon = when (tab) {
                            MainTab.TASKS -> Icons.Default.CheckCircle
                            MainTab.GOALS -> Icons.Default.Flag
                            MainTab.DETOX -> Icons.Default.SelfImprovement
                            MainTab.RECORDS -> Icons.Default.Analytics
                            MainTab.SETTINGS -> Icons.Default.Settings
                            MainTab.PERSONAL_NOTES -> Icons.Default.Notes
                        }
                        NavigationBarItem(
                            selected = activeTab == tab,
                            onClick = { viewModel.setActiveTab(tab) },
                            icon = { Icon(icon, contentDescription = label) },
                            label = { Text(label) }
                        )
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
                    onOpenPinnedNotes = viewModel::openPersonalNotesPinnedOn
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
