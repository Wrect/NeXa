package com.nexa.app.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nexa.app.NexaApplication
import com.nexa.app.data.db.CategoryEntity
import com.nexa.app.data.db.DailyAnchorEntity
import com.nexa.app.data.db.DailyNoteEntity
import com.nexa.app.data.db.DetoxHabitEntity
import com.nexa.app.data.db.DetoxLogEntity
import com.nexa.app.data.db.GoalEntity
import com.nexa.app.data.db.GoalMilestoneEntity
import com.nexa.app.data.db.LegacyMetadataEntity
import com.nexa.app.data.db.PersonalNoteEntity
import com.nexa.app.data.db.SubtaskEntity
import com.nexa.app.data.db.TaskCompletionEntity
import com.nexa.app.data.db.TaskDayNoteEntity
import com.nexa.app.data.db.TaskEntity
import com.nexa.app.data.db.TaskHistoryEntity
import com.nexa.app.data.prefs.NexaSettings
import com.nexa.app.data.repository.NexaRepository
import com.nexa.app.data.repository.UncheckedAlertSummary
import com.nexa.app.domain.DetoxEventType
import com.nexa.app.domain.GoalTier
import com.nexa.app.domain.LogicalDayEngine
import com.nexa.app.domain.MainNavTab
import com.nexa.app.domain.NoteTimeFilter
import com.nexa.app.domain.TaskType
import com.nexa.app.domain.UrgencyLevel
import com.nexa.app.domain.WorkspaceType
import com.nexa.app.notifications.NotificationHelper
import com.nexa.app.notifications.UncheckedAlarmScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.util.UUID

data class TaskFilterState(
    val workspaceScope: String = "CURRENT", // CURRENT | PERSONAL | OFFICIAL | ALL
    val status: String = "ALL", // ALL | PENDING | DONE | ROLLED_OVER | PINNED
    val taskType: TaskType? = null,
    val categoryId: String? = null,
    val urgency: UrgencyLevel? = null,
    val customColorHex: String? = null,
    val dateScope: String = "SELECTED_DAY" // SELECTED_DAY | ALL_DATES
) {
    val hasActiveFilter: Boolean
        get() = workspaceScope != "CURRENT" || status != "ALL" || taskType != null ||
            categoryId != null || urgency != null || customColorHex != null || dateScope != "SELECTED_DAY"
}

data class GoalFilterState(
    val tier: GoalTier? = null,
    val status: String = "ALL", // ALL | ACTIVE | DONE | ROLLED_OVER
    val categoryId: String? = null
) {
    val hasActiveFilter: Boolean get() = tier != null || status != "ALL" || categoryId != null
}

data class PersonalNotesFilterState(
    val timeFilter: NoteTimeFilter = NoteTimeFilter.ALL,
    val customStartDate: String = "",
    val customEndDate: String = "",
    val onlyCalendarPinned: Boolean = false,
    val labelFilter: String? = null,
    val colorFilter: String? = null,
    val searchQuery: String = ""
) {
    val hasActiveFilter: Boolean
        get() = timeFilter != NoteTimeFilter.ALL || onlyCalendarPinned ||
            !labelFilter.isNullOrBlank() || !colorFilter.isNullOrBlank() || searchQuery.isNotBlank()
}

data class NexaUiState(
    val settings: NexaSettings = NexaSettings(),
    val categories: List<CategoryEntity> = emptyList(),
    val tasks: List<TaskEntity> = emptyList(),
    val subtasks: List<SubtaskEntity> = emptyList(),
    val completions: List<TaskCompletionEntity> = emptyList(),
    val taskDayNotes: List<TaskDayNoteEntity> = emptyList(),
    val taskHistory: List<TaskHistoryEntity> = emptyList(),
    val dailyNotes: List<DailyNoteEntity> = emptyList(),
    val personalNotes: List<PersonalNoteEntity> = emptyList(),
    val goals: List<GoalEntity> = emptyList(),
    val milestones: List<GoalMilestoneEntity> = emptyList(),
    val detoxHabits: List<DetoxHabitEntity> = emptyList(),
    val detoxLogs: List<DetoxLogEntity> = emptyList(),
    val dailyAnchors: List<DailyAnchorEntity> = emptyList(),
    val legacyMetadata: LegacyMetadataEntity? = null
)

private data class CoreBundle(
    val settings: NexaSettings,
    val categories: List<CategoryEntity>,
    val tasks: List<TaskEntity>,
    val subtasks: List<SubtaskEntity>,
    val completions: List<TaskCompletionEntity>
)

private data class NotesBundle(
    val taskDayNotes: List<TaskDayNoteEntity>,
    val taskHistory: List<TaskHistoryEntity>,
    val dailyNotes: List<DailyNoteEntity>,
    val personalNotes: List<PersonalNoteEntity>,
    val dailyAnchors: List<DailyAnchorEntity>
)

private data class GoalsDetoxBundle(
    val goals: List<GoalEntity>,
    val milestones: List<GoalMilestoneEntity>,
    val detoxHabits: List<DetoxHabitEntity>,
    val detoxLogs: List<DetoxLogEntity>,
    val legacyMetadata: LegacyMetadataEntity?
)

class NexaViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as NexaApplication
    val repository: NexaRepository = app.repository

    private val coreFlow = combine(
        repository.settingsStore.settingsFlow,
        repository.categoriesFlow,
        repository.tasksFlow,
        repository.subtasksFlow,
        repository.completionsFlow
    ) { settings, cats, tasks, subs, comps ->
        CoreBundle(settings, cats, tasks, subs, comps)
    }

    private val notesFlow = combine(
        repository.taskDayNotesFlow,
        repository.taskHistoryFlow,
        repository.dailyNotesFlow,
        repository.personalNotesFlow,
        repository.dailyAnchorsFlow
    ) { dayNotes, history, dailyNotes, personalNotes, anchors ->
        NotesBundle(dayNotes, history, dailyNotes, personalNotes, anchors)
    }

    private val goalsDetoxFlow = combine(
        repository.goalsFlow,
        repository.milestonesFlow,
        repository.detoxHabitsFlow,
        repository.detoxLogsFlow,
        repository.legacyMetadataFlow
    ) { goals, milestones, habits, logs, legacy ->
        GoalsDetoxBundle(goals, milestones, habits, logs, legacy)
    }

    val uiState: StateFlow<NexaUiState> = combine(coreFlow, notesFlow, goalsDetoxFlow) { core, notes, gd ->
        NexaUiState(
            settings = core.settings,
            categories = core.categories,
            tasks = core.tasks,
            subtasks = core.subtasks,
            completions = core.completions,
            taskDayNotes = notes.taskDayNotes,
            taskHistory = notes.taskHistory,
            dailyNotes = notes.dailyNotes,
            personalNotes = notes.personalNotes,
            goals = gd.goals,
            milestones = gd.milestones,
            detoxHabits = gd.detoxHabits,
            detoxLogs = gd.detoxLogs,
            dailyAnchors = notes.dailyAnchors,
            legacyMetadata = gd.legacyMetadata
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), NexaUiState())

    private val _activeWorkspace = MutableStateFlow(WorkspaceType.PERSONAL)
    val activeWorkspace: StateFlow<WorkspaceType> = _activeWorkspace.asStateFlow()

    private val _activeTab = MutableStateFlow(MainNavTab.TASKS)
    val activeTab: StateFlow<MainNavTab> = _activeTab.asStateFlow()

    private val _selectedDate = MutableStateFlow(LogicalDayEngine.currentLogicalDate())
    val selectedDate: StateFlow<LocalDate> = _selectedDate.asStateFlow()

    private val _showPersonalNotesSheet = MutableStateFlow(false)
    val showPersonalNotesSheet: StateFlow<Boolean> = _showPersonalNotesSheet.asStateFlow()

    private val _showReviewPopup = MutableStateFlow(false)
    val showReviewPopup: StateFlow<Boolean> = _showReviewPopup.asStateFlow()

    private val _reviewSummary = MutableStateFlow<UncheckedAlertSummary?>(null)
    val reviewSummary: StateFlow<UncheckedAlertSummary?> = _reviewSummary.asStateFlow()

    private val _taskFilter = MutableStateFlow(TaskFilterState())
    val taskFilter: StateFlow<TaskFilterState> = _taskFilter.asStateFlow()

    private val _goalFilter = MutableStateFlow(GoalFilterState())
    val goalFilter: StateFlow<GoalFilterState> = _goalFilter.asStateFlow()

    private val _notesFilter = MutableStateFlow(PersonalNotesFilterState())
    val notesFilter: StateFlow<PersonalNotesFilterState> = _notesFilter.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureSystemCategoriesOnly()
            val rolled = repository.runRolloverCatchUp()
            if (rolled > 0) {
                showBanner("Rolled over $rolled incomplete item(s) after 08:00 AM cutoff")
            }
        }
    }

    fun showBanner(message: String) {
        _statusBanner.value = message
    }

    fun clearBanner() {
        _statusBanner.value = null
    }

    fun setWorkspace(ws: WorkspaceType) {
        _activeWorkspace.value = ws
        // Official workspace keeps navigation clean (Tasks, Records/Performance, Settings)
        if (ws == WorkspaceType.OFFICIAL && (_activeTab.value == MainNavTab.GOALS || _activeTab.value == MainNavTab.DETOX)) {
            _activeTab.value = MainNavTab.TASKS
        }
    }

    fun setActiveTab(tab: MainNavTab) {
        _activeTab.value = tab
    }

    fun setSelectedDate(date: LocalDate) {
        _selectedDate.value = date
    }

    fun jumpToToday() {
        _selectedDate.value = LogicalDayEngine.currentLogicalDate()
    }

    fun setShowPersonalNotes(show: Boolean) {
        _showPersonalNotesSheet.value = show
    }

    fun openReviewPopup() {
        viewModelScope.launch {
            _reviewSummary.value = repository.computeUncheckedForCurrentLogicalDay()
            _showReviewPopup.value = true
        }
    }

    fun dismissReviewPopup() {
        _showReviewPopup.value = false
    }

    fun updateTaskFilter(transform: (TaskFilterState) -> TaskFilterState) {
        _taskFilter.value = transform(_taskFilter.value)
    }

    fun clearTaskFilter() {
        _taskFilter.value = TaskFilterState()
    }

    fun updateGoalFilter(transform: (GoalFilterState) -> GoalFilterState) {
        _goalFilter.value = transform(_goalFilter.value)
    }

    fun clearGoalFilter() {
        _goalFilter.value = GoalFilterState()
    }

    fun updateNotesFilter(transform: (PersonalNotesFilterState) -> PersonalNotesFilterState) {
        _notesFilter.value = transform(_notesFilter.value)
    }

    fun clearNotesFilter() {
        _notesFilter.value = PersonalNotesFilterState()
    }

    fun startFresh() {
        viewModelScope.launch {
            repository.ensureSystemCategoriesOnly()
            repository.settingsStore.setOnboardingComplete(true)
            showBanner("Started fresh offline workspace")
        }
    }

    // ==================== SAF JSON IMPORT & EXPORT ====================
    fun importFromUri(uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val raw = app.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                        ?: error("Unable to open selected file.")
                    repository.importJson(raw).getOrThrow()
                }
            }
            result.onSuccess { summary ->
                showBanner("Imported ${summary.tasksCount} tasks, ${summary.goalsCount} goals, ${summary.personalNotesCount} notes (${summary.sourceVersion})")
            }.onFailure { err ->
                showBanner("Import failed: ${err.message ?: "Malformed JSON"}")
            }
        }
    }

    fun exportToUri(uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val payload = repository.exportJson()
                    app.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(payload) }
                        ?: error("Unable to write to destination file.")
                }
            }
            result.onSuccess {
                showBanner("Exported JSON backup successfully")
            }.onFailure { err ->
                showBanner("Export failed: ${err.message ?: "Write error"}")
            }
        }
    }

    // ==================== TASK OPERATIONS ====================
    fun saveTask(
        existingId: String?,
        workspace: WorkspaceType,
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
        dayNoteDate: String?,
        dayNoteText: String?
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return
        viewModelScope.launch {
            val existing = uiState.value.tasks.firstOrNull { it.id == existingId }
            val id = existing?.id ?: "t_${UUID.randomUUID()}"
            val entity = TaskEntity(
                id = id,
                workspace = workspace.name,
                title = cleanTitle,
                taskType = taskType.name,
                categoryId = if (taskType == TaskType.UNSCHEDULED) "cat_unscheduled" else categoryId,
                urgency = urgency.name,
                customFillHex = customFillHex,
                isPinned = isPinned,
                scheduledDate = scheduledDate,
                startDate = startDate,
                endDate = endDate,
                timeWindow = timeWindow,
                startTime = startTime?.takeIf { it.isNotBlank() },
                endTime = endTime?.takeIf { it.isNotBlank() },
                deadlineTime = deadlineTime?.takeIf { it.isNotBlank() },
                recurrenceCycleDays = recurrenceCycleDays,
                isCompleted = existing?.isCompleted ?: false,
                isRolledOver = existing?.isRolledOver ?: false,
                originalDate = existing?.originalDate,
                delayReason = existing?.delayReason,
                delayCount = existing?.delayCount ?: 0,
                sortOrder = existing?.sortOrder ?: uiState.value.tasks.size,
                createdAtEpochMs = existing?.createdAtEpochMs ?: System.currentTimeMillis(),
                updatedAtEpochMs = System.currentTimeMillis(),
                deletedFromDate = existing?.deletedFromDate
            )
            repository.saveTaskWithSubtasks(entity, subtasks, dayNoteDate, dayNoteText)
            showBanner(if (existing == null) "Task added" else "Task updated")
        }
    }

    fun toggleTaskCompletion(task: TaskEntity) {
        val dateStr = LogicalDayEngine.formatDate(_selectedDate.value)
        if (LogicalDayEngine.isPastLogicalDay(dateStr)) {
            showBanner("Past logical days are locked read-only after 08:00 AM")
            return
        }
        viewModelScope.launch { repository.toggleTaskCompletion(task, dateStr) }
    }

    fun toggleSubtask(task: TaskEntity, subtask: SubtaskEntity) {
        val dateStr = LogicalDayEngine.formatDate(_selectedDate.value)
        if (LogicalDayEngine.isPastLogicalDay(dateStr)) {
            showBanner("Past logical days are locked read-only after 08:00 AM")
            return
        }
        viewModelScope.launch { repository.toggleSubtaskCompletion(task, subtask, dateStr) }
    }

    fun editSubtaskTitle(task: TaskEntity, subtask: SubtaskEntity, newTitle: String) {
        val dateStr = LogicalDayEngine.formatDate(_selectedDate.value)
        if (LogicalDayEngine.isPastLogicalDay(dateStr)) return
        viewModelScope.launch { repository.editSubtaskTitle(task, subtask, newTitle, dateStr) }
    }

    fun reorderSubtask(task: TaskEntity, subtaskId: String, direction: Int) {
        val dateStr = LogicalDayEngine.formatDate(_selectedDate.value)
        if (LogicalDayEngine.isPastLogicalDay(dateStr)) return
        viewModelScope.launch { repository.reorderSubtask(task, subtaskId, direction, dateStr) }
    }

    fun setTaskFillColor(task: TaskEntity, colorHex: String?) {
        val dateStr = LogicalDayEngine.formatDate(_selectedDate.value)
        if (LogicalDayEngine.isPastLogicalDay(dateStr)) {
            showBanner("Past logical days are locked read-only")
            return
        }
        viewModelScope.launch { repository.updateTaskFillColor(task, colorHex, dateStr) }
    }

    fun toggleTaskPin(task: TaskEntity) {
        val dateStr = LogicalDayEngine.formatDate(_selectedDate.value)
        if (LogicalDayEngine.isPastLogicalDay(dateStr)) return
        viewModelScope.launch { repository.toggleTaskPin(task, dateStr) }
    }

    fun delayTask(task: TaskEntity, reason: String, newDateStr: String) {
        val dateStr = LogicalDayEngine.formatDate(_selectedDate.value)
        if (LogicalDayEngine.isPastLogicalDay(dateStr)) return
        viewModelScope.launch {
            repository.delayTask(task, reason, newDateStr, dateStr)
            showBanner("Delayed to $newDateStr")
        }
    }

    fun scheduleUnscheduledTask(task: TaskEntity, dateStr: String) {
        viewModelScope.launch {
            repository.scheduleUnscheduledTask(task, dateStr)
            showBanner("Scheduled for $dateStr")
        }
    }

    fun deleteTask(task: TaskEntity) {
        val dateStr = LogicalDayEngine.formatDate(_selectedDate.value)
        if (LogicalDayEngine.isPastLogicalDay(dateStr)) return
        viewModelScope.launch {
            repository.deleteTask(task, dateStr)
            showBanner("Task removed")
        }
    }

    fun saveTaskDayNote(taskId: String, content: String) {
        val dateStr = LogicalDayEngine.formatDate(_selectedDate.value)
        if (LogicalDayEngine.isPastLogicalDay(dateStr)) return
        viewModelScope.launch { repository.saveTaskDayNote(taskId, dateStr, content) }
    }

    // ==================== DAILY NOTES & PERSONAL NOTES ====================
    fun saveDailyNote(content: String) {
        val dateStr = LogicalDayEngine.formatDate(_selectedDate.value)
        val ws = _activeWorkspace.value
        viewModelScope.launch { repository.saveDailyNote(dateStr, ws, content) }
    }

    fun savePersonalNote(note: PersonalNoteEntity) {
        viewModelScope.launch {
            repository.savePersonalNote(note)
            showBanner("Personal note saved")
        }
    }

    fun deletePersonalNote(noteId: String) {
        viewModelScope.launch {
            repository.deletePersonalNote(noteId)
            showBanner("Personal note deleted")
        }
    }

    fun togglePersonalNotesLayout() {
        viewModelScope.launch {
            repository.settingsStore.setPersonalNotesGridView(!uiState.value.settings.personalNotesGridView)
        }
    }

    // ==================== CATEGORIES ====================
    fun saveCategory(id: String?, name: String, colorHex: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        val catId = id ?: "cat_${UUID.randomUUID()}"
        viewModelScope.launch {
            repository.saveCategory(CategoryEntity(catId, clean, colorHex, isSystem = false))
            showBanner("Category saved")
        }
    }

    fun deleteCategory(categoryId: String) {
        viewModelScope.launch {
            repository.deleteCustomCategory(categoryId, "cat_general")
            showBanner("Category deleted (tasks reassigned to General)")
        }
    }

    // ==================== GOALS ====================
    fun saveGoal(
        existingId: String?,
        title: String,
        notes: String,
        categoryId: String,
        targetDate: String,
        milestones: List<Pair<String, String>>
    ) {
        val clean = title.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            val existing = uiState.value.goals.firstOrNull { it.id == existingId }
            val goalId = existing?.id ?: "g_${UUID.randomUUID()}"
            val goal = GoalEntity(
                id = goalId,
                title = clean,
                notes = notes.trim(),
                categoryId = categoryId,
                tier = LogicalDayEngine.classifyGoalTier(targetDate).name,
                targetDate = targetDate,
                originalTargetDate = existing?.originalTargetDate ?: targetDate,
                isCompleted = existing?.isCompleted ?: false,
                isRolledOver = false,
                delayReason = existing?.delayReason,
                delayCount = existing?.delayCount ?: 0,
                createdAtEpochMs = existing?.createdAtEpochMs ?: System.currentTimeMillis(),
                updatedAtEpochMs = System.currentTimeMillis()
            )
            val msEntities = milestones.mapIndexed { idx, (mTitle, mDate) ->
                GoalMilestoneEntity(
                    id = "${goalId}_ms_${idx}_${UUID.randomUUID()}",
                    goalId = goalId,
                    title = mTitle.trim(),
                    targetDate = mDate,
                    isCompleted = false,
                    sortOrder = idx
                )
            }
            repository.saveGoal(goal, msEntities)
            showBanner("Goal saved")
        }
    }

    fun toggleGoal(goal: GoalEntity) {
        viewModelScope.launch { repository.toggleGoalCompletion(goal) }
    }

    fun toggleMilestone(milestone: GoalMilestoneEntity) {
        viewModelScope.launch { repository.toggleMilestoneCompletion(milestone) }
    }

    fun delayGoal(goal: GoalEntity, reason: String, newDateStr: String) {
        viewModelScope.launch {
            repository.delayGoal(goal, reason, newDateStr)
            showBanner("Goal delayed to $newDateStr")
        }
    }

    fun deleteGoal(goalId: String) {
        viewModelScope.launch {
            repository.deleteGoal(goalId)
            showBanner("Goal deleted")
        }
    }

    // ==================== DETOX ====================
    fun saveDetoxHabit(habit: DetoxHabitEntity) {
        viewModelScope.launch {
            repository.saveDetoxHabit(habit)
            showBanner("Detox habit saved")
        }
    }

    fun deleteDetoxHabit(habitId: String) {
        viewModelScope.launch {
            repository.deleteDetoxHabit(habitId)
            showBanner("Detox habit removed")
        }
    }

    fun logDetoxEvent(habit: DetoxHabitEntity, type: DetoxEventType, note: String = "", minutesUsed: Int? = null) {
        viewModelScope.launch {
            repository.logDetoxEvent(habit, type, note, minutesUsed)
            val msg = when (type) {
                DetoxEventType.LEVERAGE_BREACH -> "Leverage limit breached — streak & active badges reset"
                DetoxEventType.SKIP -> "Skipped day logged — streak reset & negative badge awarded"
                DetoxEventType.SLIP -> "Slip logged — streak reset & negative badge awarded"
                DetoxEventType.LEVERAGE_OK -> "Leverage day logged within limit"
                DetoxEventType.CLEAN -> "Clean day logged"
            }
            showBanner(msg)
        }
    }

    // ==================== DAILY ANCHORS ====================
    fun saveDailyAnchor(existingId: String?, label: String, timeText: String) {
        val clean = label.trim()
        if (clean.isEmpty()) return
        val dateStr = LogicalDayEngine.formatDate(_selectedDate.value)
        viewModelScope.launch {
            repository.saveDailyAnchor(
                DailyAnchorEntity(
                    id = existingId ?: "anc_${UUID.randomUUID()}",
                    logicalDate = dateStr,
                    label = clean,
                    timeText = timeText.trim().ifEmpty { "Logged" },
                    sortOrder = uiState.value.dailyAnchors.count { it.logicalDate == dateStr }
                )
            )
        }
    }

    fun deleteDailyAnchor(id: String) {
        viewModelScope.launch { repository.deleteDailyAnchor(id) }
    }

    // ==================== SETTINGS & NOTIFICATIONS ====================
    fun setDarkTheme(dark: Boolean) {
        viewModelScope.launch { repository.settingsStore.setDarkTheme(dark) }
    }

    fun setCompactDensity(compact: Boolean) {
        viewModelScope.launch { repository.settingsStore.setCompactDensity(compact) }
    }

    fun setRolloverConfig(enabled: Boolean, colorHex: String, intensity: Float) {
        viewModelScope.launch { repository.settingsStore.setRolloverConfig(enabled, colorHex, intensity) }
    }

    fun setUnscheduledStyle(opacity: Float, accentHex: String) {
        viewModelScope.launch { repository.settingsStore.setUnscheduledStyle(opacity, accentHex) }
    }

    fun setNotificationConfig(enabled: Boolean, hour: Int, minute: Int) {
        viewModelScope.launch {
            repository.settingsStore.setNotificationConfig(enabled, hour, minute)
            UncheckedAlarmScheduler.syncScheduleFromSettings(app)
            showBanner(if (enabled) "Alert scheduled for %02d:%02d".format(hour, minute) else "Unchecked alerts disabled")
        }
    }

    fun triggerTestNotification() {
        viewModelScope.launch {
            val summary = repository.computeUncheckedForCurrentLogicalDay()
            val sent = NotificationHelper.showUncheckedReviewNotification(
                context = app,
                taskCount = summary.uncheckedTasks.size,
                goalCount = summary.uncheckedGoals.size,
                logicalDate = summary.logicalDate,
                isTest = true
            )
            showBanner(
                if (sent) "Test notification sent! Tap it to preview the Review Popup."
                else "Notification permission required — please allow notifications."
            )
        }
    }
}
