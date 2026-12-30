package com.nexa.app.ui.viewmodel

import android.app.Application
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
import com.nexa.app.data.db.SubtaskEntity
import com.nexa.app.data.db.TaskCompletionEntity
import com.nexa.app.data.db.TaskEntity
import com.nexa.app.data.db.TaskHistoryEntity
import com.nexa.app.data.json.NexaJsonCodec
import com.nexa.app.data.prefs.NexaSettings
import com.nexa.app.domain.DetoxCalculator
import com.nexa.app.domain.DetoxHabitUiModel
import com.nexa.app.domain.GoalFilterState
import com.nexa.app.domain.GoalUiModel
import com.nexa.app.domain.LogicalDayEngine
import com.nexa.app.domain.MainTab
import com.nexa.app.domain.PersonalNoteChecklistItem
import com.nexa.app.domain.PersonalNoteUiModel
import com.nexa.app.domain.PersonalNotesFilterState
import com.nexa.app.domain.TaskFilterState
import com.nexa.app.domain.Workspace
import com.nexa.app.notifications.NotificationHelper
import com.nexa.app.notifications.UncheckedAlarmScheduler
import com.nexa.app.security.BackupCrypto
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class NexaViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as NexaApplication
    private val repo = app.repository
    private val prefs = app.settingsDataStore

    val settings: StateFlow<NexaSettings> = prefs.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, NexaSettings())

    val categories: StateFlow<List<CategoryEntity>> = repo.categoriesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val tasks: StateFlow<List<TaskEntity>> = repo.tasksFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val subtasks: StateFlow<List<SubtaskEntity>> = repo.subtasksFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val completions: StateFlow<List<TaskCompletionEntity>> = repo.completionsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val taskDayNotes: StateFlow<Map<Pair<String, String>, String>> = repo.taskDayNotesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val taskHistory: StateFlow<List<TaskHistoryEntity>> = repo.taskHistoryFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dailyNotes: StateFlow<Map<Pair<String, String>, String>> = repo.dailyNotesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val dailyNotesList: StateFlow<List<DailyNoteEntity>> = repo.dailyNotesListFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val personalNotes: StateFlow<List<PersonalNoteUiModel>> = repo.personalNotesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val goals: StateFlow<List<GoalEntity>> = repo.goalsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val goalMilestones: StateFlow<List<GoalMilestoneEntity>> = repo.goalMilestonesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val detoxHabits: StateFlow<List<DetoxHabitEntity>> = repo.detoxHabitsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val detoxLogs: StateFlow<List<DetoxLogEntity>> = repo.detoxLogsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dailyAnchors: StateFlow<List<DailyAnchorEntity>> = repo.dailyAnchorsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val legacyMetadata: StateFlow<LegacyMetadataEntity?> = repo.legacyMetadataFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val goalUiModels: StateFlow<List<GoalUiModel>> = combine(
        goals,
        categories,
        goalMilestones
    ) { goalList, catList, milestoneList ->
        val catMap = catList.associateBy { it.id }
        val today = LogicalDayEngine.currentLogicalDate()
        goalList.map { g ->
            val target = LogicalDayEngine.parseDateOrNull(g.targetDate) ?: today
            val days = ChronoUnit.DAYS.between(today, target)
            val ms = milestoneList.filter { it.goalId == g.id }
            val allMsDone = ms.isNotEmpty() && ms.all { it.isCompleted }
            val effectiveDone = g.isCompleted || allMsDone
            GoalUiModel(
                entity = g,
                category = catMap[g.categoryId],
                milestones = ms,
                tier = LogicalDayEngine.goalTierFor(target, today),
                urgencyStage = LogicalDayEngine.goalUrgencyStage(target, effectiveDone, today),
                daysRemaining = days
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val detoxUiModels: StateFlow<List<DetoxHabitUiModel>> = combine(
        detoxHabits,
        detoxLogs
    ) { habits, logs ->
        val today = LogicalDayEngine.currentLogicalDate()
        habits.map { DetoxCalculator.computeUiModel(it, logs, today) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _workspace = MutableStateFlow(Workspace.PERSONAL)
    val workspace: StateFlow<Workspace> = _workspace.asStateFlow()

    private val _activeTab = MutableStateFlow(MainTab.TASKS)
    val activeTab: StateFlow<MainTab> = _activeTab.asStateFlow()

    private val _selectedDate = MutableStateFlow(LogicalDayEngine.currentLogicalDate())
    val selectedDate: StateFlow<LocalDate> = _selectedDate.asStateFlow()

    private val _taskFilter = MutableStateFlow(TaskFilterState())
    val taskFilter: StateFlow<TaskFilterState> = _taskFilter.asStateFlow()

    private val _goalFilter = MutableStateFlow(GoalFilterState())
    val goalFilter: StateFlow<GoalFilterState> = _goalFilter.asStateFlow()

    private val _notesFilter = MutableStateFlow(PersonalNotesFilterState())
    val notesFilter: StateFlow<PersonalNotesFilterState> = _notesFilter.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _showReviewPopup = MutableStateFlow(false)
    val showReviewPopup: StateFlow<Boolean> = _showReviewPopup.asStateFlow()

    private val _reviewTasks = MutableStateFlow<List<String>>(emptyList())
    val reviewTasks: StateFlow<List<String>> = _reviewTasks.asStateFlow()

    private val _reviewGoals = MutableStateFlow<List<String>>(emptyList())
    val reviewGoals: StateFlow<List<String>> = _reviewGoals.asStateFlow()

    private val _isLocked = MutableStateFlow(false)
    val isLocked: StateFlow<Boolean> = _isLocked.asStateFlow()

    private val _pendingEncryptedImportJson = MutableStateFlow<String?>(null)
    val pendingEncryptedImportJson: StateFlow<String?> = _pendingEncryptedImportJson.asStateFlow()

    @Volatile
    var isLaunchingSystemPicker: Boolean = false

    private var dailyNoteJob: Job? = null
    private val taskDayNoteJobs = mutableMapOf<Pair<String, String>, Job>()

    init {
        viewModelScope.launch {
            repo.runRolloverCatchUp()
            val snap = prefs.getSnapshot()
            if (snap.appLockEnabled) {
                _isLocked.value = true
            }
            val todayStr = LogicalDayEngine.currentLogicalDate().toString()
            if (snap.hasCompletedOnboarding && snap.lastDailyCheckInLogicalDate != todayStr) {
                _showReviewPopup.value = true
            }
        }
    }

    fun setLocked(locked: Boolean) {
        _isLocked.value = locked
    }

    fun onAppBackgrounded() {
        if (isLaunchingSystemPicker) return
        if (settings.value.appLockEnabled) {
            _isLocked.value = true
        }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun postStatus(msg: String) {
        _statusMessage.value = msg
    }

    fun setWorkspace(ws: Workspace) {
        _workspace.value = ws
        if (ws == Workspace.OFFICIAL && (_activeTab.value == MainTab.GOALS || _activeTab.value == MainTab.DETOX)) {
            _activeTab.value = MainTab.TASKS
        }
    }

    fun setActiveTab(tab: MainTab) {
        _activeTab.value = tab
    }

    fun setSelectedDate(date: LocalDate) {
        _selectedDate.value = date
    }

    fun openDayInTasks(date: LocalDate, ws: Workspace? = null) {
        ws?.let { _workspace.value = it }
        _selectedDate.value = date
        _activeTab.value = MainTab.TASKS
    }

    fun openPersonalNotesPinnedOn(date: LocalDate) {
        _notesFilter.value = PersonalNotesFilterState(
            period = "CUSTOM",
            customStartDate = null,
            customEndDate = null,
            calendarPinnedOnly = true
        )
        _activeTab.value = MainTab.PERSONAL_NOTES
    }

    fun updateTaskFilter(transform: (TaskFilterState) -> TaskFilterState) {
        _taskFilter.value = transform(_taskFilter.value)
    }

    fun updateGoalFilter(transform: (GoalFilterState) -> GoalFilterState) {
        _goalFilter.value = transform(_goalFilter.value)
    }

    fun updateNotesFilter(transform: (PersonalNotesFilterState) -> PersonalNotesFilterState) {
        _notesFilter.value = transform(_notesFilter.value)
    }

    fun completeOnboardingFresh() {
        viewModelScope.launch {
            prefs.setOnboardingCompleted(true)
        }
    }

    fun openReviewPopup() {
        viewModelScope.launch {
            val (t, g) = repo.getUncheckedSummaryForDate(LogicalDayEngine.currentLogicalDate())
            _reviewTasks.value = t
            _reviewGoals.value = g
            _showReviewPopup.value = true
        }
    }

    fun dismissReviewPopup() {
        _showReviewPopup.value = false
        markDailyCheckInSeen()
    }

    // Settings updates
    fun setDarkTheme(dark: Boolean) = viewModelScope.launch { prefs.setDarkTheme(dark) }
    fun setCompactDensity(compact: Boolean) = viewModelScope.launch { prefs.setCompactDensity(compact) }
    fun setFlagSecure(enabled: Boolean) = viewModelScope.launch { prefs.setFlagSecureEnabled(enabled) }
    fun setAppLock(enabled: Boolean) = viewModelScope.launch { prefs.setAppLockEnabled(enabled) }
    fun setRolloverEnabled(enabled: Boolean) = viewModelScope.launch { prefs.setRolloverEnabled(enabled) }
    fun setRolloverColor(hex: String) = viewModelScope.launch { prefs.setRolloverColorHex(hex) }
    fun setRolloverIntensity(intensity: Float) = viewModelScope.launch { prefs.setRolloverIntensity(intensity) }
    fun setUnscheduledColor(hex: String) = viewModelScope.launch { prefs.setUnscheduledColorHex(hex) }
    fun setUnscheduledOpacity(opacity: Float) = viewModelScope.launch { prefs.setUnscheduledOpacity(opacity) }
    fun setPersonalNotesGridMode(grid: Boolean) = viewModelScope.launch { prefs.setPersonalNotesGridMode(grid) }
    fun setThemePreset(presetName: String) = viewModelScope.launch { prefs.setThemePreset(presetName) }
    fun setCustomAccentHex(hex: String) = viewModelScope.launch { prefs.setCustomAccentHex(hex) }
    fun setGlassOpacity(opacity: Float) = viewModelScope.launch { prefs.setGlassOpacity(opacity) }
    fun setAuroraIntensity(intensity: Float) = viewModelScope.launch { prefs.setAuroraIntensity(intensity) }
    fun setSpecularRimEnabled(enabled: Boolean) = viewModelScope.launch { prefs.setSpecularRimEnabled(enabled) }

    fun quickRollToNextDay(task: TaskEntity, baseDate: LocalDate) = viewModelScope.launch {
        val anchor = LogicalDayEngine.parseDateOrNull(task.scheduledDate) ?: baseDate
        val nextDate = anchor.plusDays(1).toString()
        repo.quickRollTaskToNextDay(task, nextDate)
        _statusMessage.value = "Rolled '${task.title}' → $nextDate"
    }

    fun setUncheckedAlertEnabled(enabled: Boolean) = viewModelScope.launch {
        prefs.setUncheckedAlertEnabled(enabled)
        val snap = prefs.getSnapshot()
        if (enabled) {
            UncheckedAlarmScheduler.scheduleNext(app, snap.uncheckedAlertHour, snap.uncheckedAlertMinute)
        } else {
            UncheckedAlarmScheduler.cancel(app)
        }
    }

    fun setUncheckedAlertTime(hour: Int, minute: Int) = viewModelScope.launch {
        prefs.setUncheckedAlertTime(hour, minute)
        if (prefs.getSnapshot().uncheckedAlertEnabled) {
            UncheckedAlarmScheduler.scheduleNext(app, hour, minute)
        }
    }

    fun fireTestNotification() = viewModelScope.launch {
        val (t, g) = repo.getUncheckedSummaryForDate(LogicalDayEngine.currentLogicalDate())
        NotificationHelper.showUncheckedReminder(app, t.size, g.size, isTest = true)
        _statusMessage.value = "Test notification sent"
    }

    // Tasks CRUD
    fun saveTask(task: TaskEntity, subtasks: List<SubtaskEntity>, isNew: Boolean) = viewModelScope.launch {
        repo.upsertTask(task, subtasks, isNew)
    }

    fun toggleTaskCompletion(task: TaskEntity, dateStr: String, completed: Boolean) = viewModelScope.launch {
        repo.toggleTaskCompletion(task, dateStr, completed)
    }

    fun toggleSubtask(task: TaskEntity, subtask: SubtaskEntity, dateStr: String) = viewModelScope.launch {
        repo.toggleSubtask(task, subtask, dateStr)
    }

    fun updateSubtasksList(taskId: String, subtasks: List<SubtaskEntity>, action: String) = viewModelScope.launch {
        repo.updateSubtasksList(taskId, subtasks, action)
    }

    fun toggleTaskPin(task: TaskEntity) = viewModelScope.launch {
        repo.toggleTaskPin(task)
    }

    fun updateTaskCustomFill(task: TaskEntity, hex: String?) = viewModelScope.launch {
        repo.updateTaskCustomFill(task, hex)
    }

    fun delayTask(task: TaskEntity, reason: String, newDate: String) = viewModelScope.launch {
        repo.delayTask(task, reason, newDate)
    }

    fun scheduleUnscheduledTask(task: TaskEntity, targetDate: String) = viewModelScope.launch {
        repo.scheduleUnscheduledTask(task, targetDate)
    }

    fun deleteTask(task: TaskEntity, activeDate: String) = viewModelScope.launch {
        repo.deleteTask(task, activeDate)
    }

    fun updateTaskDayNoteDebounced(taskId: String, date: String, content: String) {
        val key = taskId to date
        taskDayNoteJobs[key]?.cancel()
        taskDayNoteJobs[key] = viewModelScope.launch {
            delay(400)
            repo.saveTaskDayNote(taskId, date, content)
        }
    }

    fun updateDailyNoteDebounced(date: String, workspace: Workspace, content: String) {
        dailyNoteJob?.cancel()
        dailyNoteJob = viewModelScope.launch {
            delay(400)
            repo.saveDailyNote(date, workspace.name, content)
        }
    }

    // Categories
    fun upsertCategory(category: CategoryEntity) = viewModelScope.launch {
        repo.upsertCategory(category)
    }

    fun deleteCategory(id: String) = viewModelScope.launch {
        repo.deleteCustomCategory(id)
    }

    // Personal Notes
    fun savePersonalNote(
        id: String?,
        title: String,
        body: String,
        checklist: List<PersonalNoteChecklistItem>,
        labelsCsv: String,
        isPinned: Boolean,
        pinnedCalendarDate: String?,
        pinColorHex: String?
    ) = viewModelScope.launch {
        repo.upsertPersonalNote(id, title, body, checklist, labelsCsv, isPinned, pinnedCalendarDate, pinColorHex)
    }

    fun togglePersonalNoteChecklistItem(note: PersonalNoteUiModel, itemId: String) = viewModelScope.launch {
        repo.togglePersonalNoteChecklistItem(note, itemId)
    }

    fun deletePersonalNote(id: String) = viewModelScope.launch {
        repo.deletePersonalNote(id)
    }

    // Goals
    fun saveGoal(goal: GoalEntity, milestones: List<GoalMilestoneEntity>) = viewModelScope.launch {
        repo.upsertGoal(goal, milestones)
    }

    fun toggleGoalComplete(goal: GoalEntity) = viewModelScope.launch {
        repo.toggleGoalComplete(goal)
    }

    fun toggleGoalMilestone(milestone: GoalMilestoneEntity) = viewModelScope.launch {
        repo.toggleGoalMilestone(milestone)
    }

    fun delayGoal(goal: GoalEntity, reason: String, newDate: String) = viewModelScope.launch {
        repo.delayGoal(goal, reason, newDate)
    }

    fun deleteGoal(goalId: String) = viewModelScope.launch {
        repo.deleteGoal(goalId)
    }

    // Detox
    fun saveDetoxHabit(habit: DetoxHabitEntity) = viewModelScope.launch {
        repo.upsertDetoxHabit(habit)
    }

    fun deleteDetoxHabit(id: String) = viewModelScope.launch {
        repo.deleteDetoxHabit(id)
    }

    fun logDetoxEvent(
        habit: DetoxHabitEntity,
        eventType: String,
        note: String = "",
        minutesUsed: Int? = null
    ) = viewModelScope.launch {
        val dateStr = LogicalDayEngine.currentLogicalDate().toString()
        if (eventType == "CLEAN") {
            val alreadyCleanToday = detoxLogs.value.any {
                it.habitId == habit.id && it.logicalDate == dateStr && it.eventType == "CLEAN"
            }
            if (alreadyCleanToday) {
                _statusMessage.value = "${habit.name}: Already logged Clean today"
                return@launch
            }
        }
        repo.logDetoxEvent(habit, dateStr, eventType, note, minutesUsed)
    }

    fun markDailyCheckInSeen() = viewModelScope.launch {
        prefs.setLastDailyCheckInLogicalDate(LogicalDayEngine.currentLogicalDate().toString())
    }

    // Daily Anchors
    fun addDailyAnchor(logicalDate: String, label: String, timeText: String) = viewModelScope.launch {
        repo.addDailyAnchor(logicalDate, label, timeText)
    }

    fun deleteDailyAnchor(id: String) = viewModelScope.launch {
        repo.deleteDailyAnchor(id)
    }

    // Import / Export
    fun importRawJson(raw: String) {
        viewModelScope.launch {
            try {
                if (BackupCrypto.isEncryptedEnvelope(raw)) {
                    _pendingEncryptedImportJson.value = raw
                } else {
                    val bundle = withContext(Dispatchers.Default) {
                        NexaJsonCodec.parseImport(raw)
                    }
                    repo.importBundle(bundle)
                    _statusMessage.value = "Imported ${bundle.tasks.size} tasks, ${bundle.personalNotes.size} notes, ${bundle.goals.size} goals"
                }
            } catch (e: Exception) {
                _statusMessage.value = "Import failed: ${e.message ?: "Invalid JSON"}"
            }
        }
    }

    fun cancelEncryptedImport() {
        _pendingEncryptedImportJson.value = null
    }

    fun decryptAndImport(passphrase: String) {
        val envelope = _pendingEncryptedImportJson.value ?: return
        viewModelScope.launch {
            try {
                val decrypted = withContext(Dispatchers.Default) {
                    BackupCrypto.decryptJson(envelope, passphrase)
                }
                val bundle = withContext(Dispatchers.Default) {
                    NexaJsonCodec.parseImport(decrypted)
                }
                repo.importBundle(bundle)
                _pendingEncryptedImportJson.value = null
                _statusMessage.value = "Encrypted backup restored (${bundle.tasks.size} tasks, ${bundle.personalNotes.size} notes)"
            } catch (e: Exception) {
                _statusMessage.value = e.message ?: "Decryption failed"
            }
        }
    }

    suspend fun buildExportPayload(encrypt: Boolean, passphrase: String?): String = withContext(Dispatchers.Default) {
        val plain = repo.exportNativeJson()
        if (encrypt) {
            BackupCrypto.encryptJson(plain, passphrase.orEmpty())
        } else {
            plain
        }
    }
}
