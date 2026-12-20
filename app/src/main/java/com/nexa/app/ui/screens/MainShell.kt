package com.nexa.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Notes
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nexa.app.data.db.TaskEntity
import com.nexa.app.domain.LogicalDayEngine
import com.nexa.app.domain.MainNavTab
import com.nexa.app.domain.WorkspaceType
import com.nexa.app.ui.components.AddEditTaskDialog
import com.nexa.app.ui.components.FullCalendarBottomSheet
import com.nexa.app.ui.components.ReviewPopupDialog
import com.nexa.app.ui.components.ScrollableDateStripCard
import com.nexa.app.ui.theme.LocalNexaColors
import com.nexa.app.ui.viewmodel.NexaViewModel

@Composable
fun NexaRootShell(
    viewModel: NexaViewModel,
    onRequestImportJson: () -> Unit,
    onRequestExportJson: () -> Unit,
    onRequestTestNotification: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val workspace by viewModel.activeWorkspace.collectAsStateWithLifecycle()
    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val selectedDate by viewModel.selectedDate.collectAsStateWithLifecycle()
    val showPersonalNotes by viewModel.showPersonalNotesSheet.collectAsStateWithLifecycle()
    val showReviewPopup by viewModel.showReviewPopup.collectAsStateWithLifecycle()
    val reviewSummary by viewModel.reviewSummary.collectAsStateWithLifecycle()
    val taskFilter by viewModel.taskFilter.collectAsStateWithLifecycle()
    val goalFilter by viewModel.goalFilter.collectAsStateWithLifecycle()
    val notesFilter by viewModel.notesFilter.collectAsStateWithLifecycle()
    val bannerMessage by viewModel.statusBanner.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(bannerMessage) {
        if (!bannerMessage.isNullOrBlank()) {
            snackbarHostState.showSnackbar(bannerMessage!!)
            viewModel.clearBanner()
        }
    }

    if (!uiState.settings.hasCompletedOnboarding) {
        OnboardingScreen(
            onImportJson = onRequestImportJson,
            onStartFresh = { viewModel.startFresh() }
        )
        return
    }

    if (showPersonalNotes) {
        PersonalNotesScreen(
            uiState = uiState,
            filter = notesFilter,
            viewModel = viewModel,
            onClose = { viewModel.setShowPersonalNotes(false) }
        )
        return
    }

    val nexa = LocalNexaColors.current
    var showFullCalendar by remember { mutableStateOf(false) }
    var showTaskDialog by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<TaskEntity?>(null) }

    val navTabs = if (workspace == WorkspaceType.OFFICIAL) {
        listOf(MainNavTab.TASKS, MainNavTab.RECORDS, MainNavTab.SETTINGS)
    } else {
        listOf(MainNavTab.TASKS, MainNavTab.GOALS, MainNavTab.DETOX, MainNavTab.RECORDS, MainNavTab.SETTINGS)
    }

    Scaffold(
        containerColor = nexa.pageBg,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        floatingActionButton = {
            if (activeTab == MainNavTab.TASKS && !LogicalDayEngine.isPastLogicalDay(selectedDate)) {
                FloatingActionButton(onClick = { editingTask = null; showTaskDialog = true }) {
                    Icon(Icons.Default.Add, contentDescription = "Add Task")
                }
            }
        },
        bottomBar = {
            NavigationBar(containerColor = nexa.cardBg) {
                navTabs.forEach { tab ->
                    val icon = when (tab) {
                        MainNavTab.TASKS -> Icons.Default.CheckCircle
                        MainNavTab.GOALS -> Icons.Default.Flag
                        MainNavTab.DETOX -> Icons.Default.Shield
                        MainNavTab.RECORDS -> Icons.Default.BarChart
                        MainNavTab.SETTINGS -> Icons.Default.Settings
                    }
                    val label = if (workspace == WorkspaceType.OFFICIAL && tab == MainNavTab.RECORDS) "Performance" else tab.label
                    NavigationBarItem(
                        selected = activeTab == tab,
                        onClick = { viewModel.setActiveTab(tab) },
                        icon = { Icon(icon, contentDescription = label, modifier = Modifier.size(20.dp)) },
                        label = { Text(label, fontSize = 10.5.sp) }
                    )
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Top Bar: Nexa Brand + Prominent Standalone PERSONAL NOTES Bar + Personal/Official Toggle + Theme
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = nexa.cardBg,
                border = BorderStroke(1.dp, nexa.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(nexa.elevatedBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("N", fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                            }
                            Text("Nexa", style = MaterialTheme.typography.titleMedium)
                        }

                        // Segmented Personal / Official Workspace Switcher
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(9.dp))
                                .background(nexa.elevatedBg)
                                .padding(2.dp)
                        ) {
                            WorkspaceType.entries.forEach { ws ->
                                val active = workspace == ws
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(if (active) MaterialTheme.colorScheme.primary else Color.Transparent)
                                        .clickable { viewModel.setWorkspace(ws) }
                                        .padding(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    Text(
                                        text = ws.label,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (active) Color.White else nexa.textMuted
                                    )
                                }
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { viewModel.setDarkTheme(!uiState.settings.isDarkTheme) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    if (uiState.settings.isDarkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                                    contentDescription = "Toggle Theme",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    // Prominently Anchored Standalone Personal Notes Quick Bar (Top of Main Window!)
                    Surface(
                        shape = RoundedCornerShape(9.dp),
                        color = nexa.elevatedBg,
                        border = BorderStroke(1.dp, nexa.borderStrong),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.setShowPersonalNotes(true) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.Notes, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "Personal Notes (${uiState.personalNotes.size})",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp
                                )
                            }
                            Text(
                                text = "Quick Notes, Rants & Ideas →",
                                fontSize = 11.sp,
                                color = nexa.textMuted
                            )
                        }
                    }
                }
            }

            // Shared Scrollable Calendar Strip (on Tasks & Goals screens)
            if (activeTab == MainNavTab.TASKS || activeTab == MainNavTab.GOALS) {
                ScrollableDateStripCard(
                    selectedDate = selectedDate,
                    uiState = uiState,
                    repository = viewModel.repository,
                    onSelectDate = { viewModel.setSelectedDate(it) },
                    onOpenFullCalendar = { showFullCalendar = true },
                    onOpenPersonalNotesForDate = { dateStr ->
                        viewModel.updateNotesFilter { it.copy(onlyCalendarPinned = true, searchQuery = dateStr) }
                        viewModel.setShowPersonalNotes(true)
                    }
                )
            }

            // Active Screen Content
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when (activeTab) {
                    MainNavTab.TASKS -> TasksScreen(
                        uiState = uiState,
                        workspace = workspace,
                        selectedDate = selectedDate,
                        filter = taskFilter,
                        viewModel = viewModel,
                        onRequestEditTask = { task ->
                            editingTask = task
                            showTaskDialog = true
                        }
                    )
                    MainNavTab.GOALS -> GoalsScreen(
                        uiState = uiState,
                        filter = goalFilter,
                        viewModel = viewModel
                    )
                    MainNavTab.DETOX -> DetoxScreen(
                        uiState = uiState,
                        viewModel = viewModel
                    )
                    MainNavTab.RECORDS -> RecordsScreen(
                        uiState = uiState,
                        workspace = workspace,
                        onInspectDate = { d ->
                            viewModel.setSelectedDate(d)
                            viewModel.setActiveTab(MainNavTab.TASKS)
                        },
                        onExportJson = onRequestExportJson,
                        onImportJson = onRequestImportJson
                    )
                    MainNavTab.SETTINGS -> SettingsScreen(
                        uiState = uiState,
                        viewModel = viewModel,
                        onRequestImportJson = onRequestImportJson,
                        onRequestExportJson = onRequestExportJson,
                        onRequestTestNotification = onRequestTestNotification
                    )
                }
            }
        }
    }

    if (showFullCalendar) {
        FullCalendarBottomSheet(
            selectedDate = selectedDate,
            uiState = uiState,
            repository = viewModel.repository,
            onDismiss = { showFullCalendar = false },
            onSelectDate = { viewModel.setSelectedDate(it) }
        )
    }

    if (showTaskDialog) {
        val dateStr = LogicalDayEngine.formatDate(selectedDate)
        val existingSubs = editingTask?.let { t -> uiState.subtasks.filter { it.taskId == t.id } } ?: emptyList()
        val existingDayNote = editingTask?.let { t ->
            uiState.taskDayNotes.firstOrNull { it.taskId == t.id && it.date == dateStr }?.content
        } ?: ""
        AddEditTaskDialog(
            workspace = workspace,
            selectedDate = selectedDate,
            existingTask = editingTask,
            existingSubtasks = existingSubs,
            existingDayNote = existingDayNote,
            categories = uiState.categories,
            onDismiss = { showTaskDialog = false; editingTask = null },
            onSave = { title, type, catId, urg, fillHex, pinned, schedDate, sDate, eDate, win, sTime, eTime, dTime, cycle, subs, noteTxt ->
                viewModel.saveTask(
                    existingId = editingTask?.id,
                    workspace = workspace,
                    title = title,
                    taskType = type,
                    categoryId = catId,
                    urgency = urg,
                    customFillHex = fillHex,
                    isPinned = pinned,
                    scheduledDate = schedDate,
                    startDate = sDate,
                    endDate = eDate,
                    timeWindow = win,
                    startTime = sTime,
                    endTime = eTime,
                    deadlineTime = dTime,
                    recurrenceCycleDays = cycle,
                    subtasks = subs,
                    dayNoteDate = dateStr,
                    dayNoteText = noteTxt
                )
                showTaskDialog = false
                editingTask = null
            }
        )
    }

    if (showReviewPopup && reviewSummary != null) {
        ReviewPopupDialog(
            summary = reviewSummary!!,
            onReviewNow = {
                viewModel.dismissReviewPopup()
                viewModel.jumpToToday()
                viewModel.setActiveTab(MainNavTab.TASKS)
            },
            onDismiss = { viewModel.dismissReviewPopup() }
        )
    }
}
