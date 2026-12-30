package com.nexa.app.data.repository

import androidx.room.withTransaction
import com.nexa.app.data.db.CategoryEntity
import com.nexa.app.data.db.DailyAnchorEntity
import com.nexa.app.data.db.DailyNoteEntity
import com.nexa.app.data.db.DetoxHabitEntity
import com.nexa.app.data.db.DetoxLogEntity
import com.nexa.app.data.db.GoalEntity
import com.nexa.app.data.db.GoalMilestoneEntity
import com.nexa.app.data.db.LegacyMetadataEntity
import com.nexa.app.data.db.NexaDatabase
import com.nexa.app.data.db.PersonalNoteEntity
import com.nexa.app.data.db.SubtaskEntity
import com.nexa.app.data.db.TaskCompletionEntity
import com.nexa.app.data.db.TaskDayNoteEntity
import com.nexa.app.data.db.TaskEntity
import com.nexa.app.data.db.TaskHistoryEntity
import com.nexa.app.data.json.ImportedBundle
import com.nexa.app.data.json.NexaJsonCodec
import com.nexa.app.data.prefs.SettingsDataStore
import com.nexa.app.domain.LogicalDayEngine
import com.nexa.app.domain.PersonalNoteChecklistItem
import com.nexa.app.domain.PersonalNoteUiModel
import com.nexa.app.security.LocalKeystoreCrypto
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class NexaRepository(
    private val db: NexaDatabase,
    private val settingsDataStore: SettingsDataStore
) {
    private val json = Json { ignoreUnknownKeys = true }

    val categoriesFlow: Flow<List<CategoryEntity>> = db.categoryDao().observeAll()
    val tasksFlow: Flow<List<TaskEntity>> = db.taskDao().observeAll()
    val subtasksFlow: Flow<List<SubtaskEntity>> = db.subtaskDao().observeAll()
    val completionsFlow: Flow<List<TaskCompletionEntity>> = db.taskCompletionDao().observeAll()
    val taskHistoryFlow: Flow<List<TaskHistoryEntity>> = db.taskHistoryDao().observeAll()
    val goalsFlow: Flow<List<GoalEntity>> = db.goalDao().observeAll()
    val goalMilestonesFlow: Flow<List<GoalMilestoneEntity>> = db.goalMilestoneDao().observeAll()
    val detoxHabitsFlow: Flow<List<DetoxHabitEntity>> = db.detoxHabitDao().observeAll()
    val detoxLogsFlow: Flow<List<DetoxLogEntity>> = db.detoxLogDao().observeAll()
    val dailyAnchorsFlow: Flow<List<DailyAnchorEntity>> = db.dailyAnchorDao().observeAll()
    val legacyMetadataFlow: Flow<LegacyMetadataEntity?> = db.legacyMetadataDao().observe()

    val taskDayNotesFlow: Flow<Map<Pair<String, String>, String>> =
        db.taskDayNoteDao().observeAll()
            .map { list ->
                list.associate { (it.taskId to it.date) to LocalKeystoreCrypto.decrypt(it.content) }
            }
            .flowOn(Dispatchers.Default)

    val dailyNotesFlow: Flow<Map<Pair<String, String>, String>> =
        db.dailyNoteDao().observeAll()
            .map { list ->
                list.associate { (it.date to it.workspace) to LocalKeystoreCrypto.decrypt(it.content) }
            }
            .flowOn(Dispatchers.Default)

    val dailyNotesListFlow: Flow<List<DailyNoteEntity>> =
        db.dailyNoteDao().observeAll()
            .map { list ->
                list.map { it.copy(content = LocalKeystoreCrypto.decrypt(it.content)) }
            }
            .flowOn(Dispatchers.Default)

    val personalNotesFlow: Flow<List<PersonalNoteUiModel>> =
        db.personalNoteDao().observeAll()
            .map { list ->
                list.map { entity ->
                    val decryptedBody = LocalKeystoreCrypto.decrypt(entity.body)
                    val checklist = runCatching {
                        json.decodeFromString<List<PersonalNoteChecklistItem>>(entity.checklistJson)
                    }.getOrDefault(emptyList())
                    val labels = entity.labelsCsv.split(",")
                        .map { it.trim() }
                        .filter { it.isNotEmpty() }
                    PersonalNoteUiModel(
                        entity = entity,
                        decryptedBody = decryptedBody,
                        checklist = checklist,
                        labels = labels
                    )
                }
            }
            .flowOn(Dispatchers.Default)

    suspend fun runRolloverCatchUp(activeLogicalDate: LocalDate = LogicalDayEngine.currentLogicalDate()) {
        val settings = settingsDataStore.getSnapshot()
        if (!settings.rolloverEnabled) return
        val activeStr = activeLogicalDate.toString()
        if (settings.lastProcessedLogicalDate == activeStr) return

        val now = System.currentTimeMillis()
        db.withTransaction {
            val allTasks = db.taskDao().getAll()
            val allCompletions = db.taskCompletionDao().getAll()
                .filter { it.isCompleted }
                .map { it.taskId to it.date }
                .toSet()

            for (task in allTasks) {
                val shouldRollOver = when (task.taskType) {
                    "OFFICIAL" -> {
                        val date = LogicalDayEngine.parseDateOrNull(task.scheduledDate)
                        date != null && date.isBefore(activeLogicalDate) && !task.isCompleted &&
                            (task.deletedFromDate == null || activeLogicalDate.isBefore(LocalDate.parse(task.deletedFromDate)))
                    }
                    "FREQUENT" -> {
                        val date = LogicalDayEngine.parseDateOrNull(task.scheduledDate)
                        val doneOnScheduled = task.scheduledDate != null && (task.id to task.scheduledDate) in allCompletions
                        date != null && date.isBefore(activeLogicalDate) && !doneOnScheduled &&
                            (task.deletedFromDate == null || activeLogicalDate.isBefore(LocalDate.parse(task.deletedFromDate)))
                    }
                    else -> false // DAILY & NORMAL stay anchored
                }
                if (shouldRollOver) {
                    val prevDate = task.scheduledDate
                    val updated = task.copy(
                        scheduledDate = activeStr,
                        isRolledOver = true,
                        originalDate = task.originalDate ?: prevDate,
                        updatedAtEpochMs = now
                    )
                    db.taskDao().upsert(updated)
                    db.taskHistoryDao().insert(
                        TaskHistoryEntity(
                            taskId = task.id,
                            timestampEpochMs = now,
                            fieldChanged = "autoRollover",
                            oldValue = prevDate,
                            newValue = activeStr
                        )
                    )
                }
            }

            val allGoals = db.goalDao().getAll()
            for (goal in allGoals) {
                val target = LogicalDayEngine.parseDateOrNull(goal.targetDate)
                if (target != null && target.isBefore(activeLogicalDate) && !goal.isCompleted) {
                    val updatedGoal = goal.copy(
                        targetDate = activeStr,
                        isRolledOver = true,
                        tier = LogicalDayEngine.goalTierFor(activeLogicalDate, activeLogicalDate).name,
                        updatedAtEpochMs = now
                    )
                    db.goalDao().upsert(updatedGoal)
                }
            }
        }
        settingsDataStore.setLastProcessedLogicalDate(activeStr)
    }

    suspend fun upsertTask(task: TaskEntity, subtasks: List<SubtaskEntity>, isNew: Boolean) {
        val now = System.currentTimeMillis()
        db.withTransaction {
            val existing = if (isNew) null else db.taskDao().getById(task.id)
            db.taskDao().upsert(task.copy(updatedAtEpochMs = now))
            db.subtaskDao().deleteForTask(task.id)
            if (subtasks.isNotEmpty()) {
                db.subtaskDao().upsertAll(subtasks)
            }
            if (existing != null) {
                val changes = mutableListOf<TaskHistoryEntity>()
                if (existing.title != task.title) changes += TaskHistoryEntity(0, task.id, now, "title", existing.title, task.title)
                if (existing.taskType != task.taskType) changes += TaskHistoryEntity(0, task.id, now, "taskType", existing.taskType, task.taskType)
                if (existing.categoryId != task.categoryId) changes += TaskHistoryEntity(0, task.id, now, "category", existing.categoryId, task.categoryId)
                if (existing.urgency != task.urgency) changes += TaskHistoryEntity(0, task.id, now, "urgency", existing.urgency, task.urgency)
                if (existing.scheduledDate != task.scheduledDate) changes += TaskHistoryEntity(0, task.id, now, "scheduledDate", existing.scheduledDate, task.scheduledDate)
                if (existing.startDate != task.startDate || existing.endDate != task.endDate) {
                    changes += TaskHistoryEntity(0, task.id, now, "multiDaySpan", "${existing.startDate}..${existing.endDate}", "${task.startDate}..${task.endDate}")
                }
                if (changes.isNotEmpty()) db.taskHistoryDao().insertAll(changes)
            }
        }
    }

    suspend fun toggleTaskCompletion(task: TaskEntity, dateStr: String, completed: Boolean) {
        val now = System.currentTimeMillis()
        db.withTransaction {
            val subtasks = db.subtaskDao().getForTask(task.id)
            if (task.taskType == "DAILY" || task.taskType == "FREQUENT") {
                val stateMap = subtasks.associate { it.id to completed }
                db.taskCompletionDao().upsert(
                    TaskCompletionEntity(
                        taskId = task.id,
                        date = dateStr,
                        isCompleted = completed,
                        subtaskStatesJson = json.encodeToString(stateMap),
                        updatedAtEpochMs = now
                    )
                )
            } else {
                db.taskDao().upsert(task.copy(isCompleted = completed, updatedAtEpochMs = now))
                // Bulk-check/uncheck subtasks for non-recurring tasks only (recurring keeps per-day JSON)
                if (subtasks.isNotEmpty()) {
                    db.subtaskDao().upsertAll(subtasks.map { it.copy(isCompleted = completed) })
                }
            }
            db.taskHistoryDao().insert(
                TaskHistoryEntity(0, task.id, now, "completion ($dateStr)", (!completed).toString(), completed.toString())
            )
        }
    }

    suspend fun toggleSubtask(task: TaskEntity, subtask: SubtaskEntity, dateStr: String) {
        val now = System.currentTimeMillis()
        db.withTransaction {
            val allSubs = db.subtaskDao().getForTask(task.id)
            if (task.taskType == "DAILY" || task.taskType == "FREQUENT") {
                val existingComp = db.taskCompletionDao().get(task.id, dateStr)
                val existingMap = existingComp?.subtaskStatesJson?.let { raw ->
                    runCatching { json.decodeFromString<Map<String, Boolean>>(raw) }.getOrNull()
                } ?: allSubs.associate { it.id to it.isCompleted }
                val currentChecked = existingMap[subtask.id] ?: subtask.isCompleted
                val newChecked = !currentChecked
                val updatedMap = allSubs.associate { s ->
                    s.id to if (s.id == subtask.id) newChecked else (existingMap[s.id] ?: false)
                }
                val allDone = allSubs.isNotEmpty() && updatedMap.values.all { it }
                db.taskCompletionDao().upsert(
                    TaskCompletionEntity(
                        taskId = task.id,
                        date = dateStr,
                        isCompleted = allDone,
                        subtaskStatesJson = json.encodeToString(updatedMap),
                        updatedAtEpochMs = now
                    )
                )
                db.taskHistoryDao().insert(
                    TaskHistoryEntity(0, task.id, now, "subtask:${subtask.title} ($dateStr)", currentChecked.toString(), newChecked.toString())
                )
            } else {
                val newChecked = !subtask.isCompleted
                db.subtaskDao().upsert(subtask.copy(isCompleted = newChecked))
                val updatedSubs = allSubs.map {
                    if (it.id == subtask.id) it.copy(isCompleted = newChecked) else it
                }
                val allDone = updatedSubs.isNotEmpty() && updatedSubs.all { it.isCompleted }
                if (task.isCompleted != allDone) {
                    db.taskDao().upsert(task.copy(isCompleted = allDone, updatedAtEpochMs = now))
                }
                db.taskHistoryDao().insert(
                    TaskHistoryEntity(0, task.id, now, "subtask:${subtask.title}", subtask.isCompleted.toString(), newChecked.toString())
                )
            }
        }
    }

    suspend fun updateSubtasksList(taskId: String, subtasks: List<SubtaskEntity>, actionDescription: String) {
        val now = System.currentTimeMillis()
        db.withTransaction {
            db.subtaskDao().deleteForTask(taskId)
            db.subtaskDao().upsertAll(subtasks.mapIndexed { idx, s -> s.copy(sortOrder = idx) })
            db.taskHistoryDao().insert(TaskHistoryEntity(0, taskId, now, "subtasks", null, actionDescription))
        }
    }

    suspend fun toggleTaskPin(task: TaskEntity) {
        val now = System.currentTimeMillis()
        val next = !task.isPinned
        db.withTransaction {
            db.taskDao().upsert(task.copy(isPinned = next, updatedAtEpochMs = now))
            db.taskHistoryDao().insert(TaskHistoryEntity(0, task.id, now, "pinned", task.isPinned.toString(), next.toString()))
        }
    }

    suspend fun updateTaskCustomFill(task: TaskEntity, hex: String?) {
        val now = System.currentTimeMillis()
        db.withTransaction {
            db.taskDao().upsert(task.copy(customFillHex = hex, updatedAtEpochMs = now))
            db.taskHistoryDao().insert(TaskHistoryEntity(0, task.id, now, "customFill", task.customFillHex ?: "None", hex ?: "None"))
        }
    }

    suspend fun delayTask(task: TaskEntity, reason: String, newDate: String) {
        val now = System.currentTimeMillis()
        db.withTransaction {
            val prevDate = task.scheduledDate
            db.taskDao().upsert(
                task.copy(
                    scheduledDate = newDate,
                    originalDate = task.originalDate ?: prevDate,
                    delayReason = reason,
                    delayCount = task.delayCount + 1,
                    updatedAtEpochMs = now
                )
            )
            db.taskHistoryDao().insert(
                TaskHistoryEntity(0, task.id, now, "delayed ($reason)", prevDate, newDate)
            )
        }
    }

    suspend fun quickRollTaskToNextDay(task: TaskEntity, newDate: String) {
        val now = System.currentTimeMillis()
        db.withTransaction {
            val prevDate = task.scheduledDate
            db.taskDao().upsert(
                task.copy(
                    scheduledDate = newDate,
                    originalDate = task.originalDate ?: prevDate,
                    isRolledOver = true,
                    updatedAtEpochMs = now
                )
            )
            db.taskHistoryDao().insert(
                TaskHistoryEntity(0, task.id, now, "rolled_next_day", prevDate, newDate)
            )
        }
    }

    suspend fun scheduleUnscheduledTask(task: TaskEntity, targetDate: String) {
        val now = System.currentTimeMillis()
        db.withTransaction {
            val targetType = if (task.workspace == "OFFICIAL") "OFFICIAL" else "NORMAL"
            val targetCat = if (task.categoryId == "cat_unscheduled") "cat_general" else task.categoryId
            db.taskDao().upsert(
                task.copy(
                    taskType = targetType,
                    categoryId = targetCat,
                    scheduledDate = targetDate,
                    updatedAtEpochMs = now
                )
            )
            db.taskHistoryDao().insert(
                TaskHistoryEntity(0, task.id, now, "scheduledFromUnscheduled", "Unscheduled", targetDate)
            )
        }
    }

    suspend fun deleteTask(task: TaskEntity, activeDate: String) {
        db.withTransaction {
            if (task.taskType == "DAILY" || task.taskType == "FREQUENT") {
                db.taskDao().upsert(task.copy(deletedFromDate = activeDate, updatedAtEpochMs = System.currentTimeMillis()))
            } else {
                db.taskDao().deleteById(task.id)
            }
        }
    }

    suspend fun saveTaskDayNote(taskId: String, date: String, plainContent: String) {
        val now = System.currentTimeMillis()
        val encrypted = LocalKeystoreCrypto.encrypt(plainContent)
        db.withTransaction {
            if (plainContent.isBlank()) {
                db.taskDayNoteDao().delete(taskId, date)
            } else {
                db.taskDayNoteDao().upsert(TaskDayNoteEntity(taskId, date, encrypted, now))
            }
            db.taskHistoryDao().insert(
                TaskHistoryEntity(0, taskId, now, "dayNote ($date)", null, if (plainContent.isBlank()) "(cleared)" else "(updated)")
            )
        }
    }

    suspend fun saveDailyNote(date: String, workspace: String, plainContent: String) {
        val encrypted = LocalKeystoreCrypto.encrypt(plainContent)
        db.dailyNoteDao().upsert(DailyNoteEntity(date, workspace, encrypted, System.currentTimeMillis()))
    }

    suspend fun upsertPersonalNote(
        id: String?,
        title: String,
        plainBody: String,
        checklist: List<PersonalNoteChecklistItem>,
        labelsCsv: String,
        isPinned: Boolean,
        pinnedCalendarDate: String?,
        pinColorHex: String?
    ) {
        val now = System.currentTimeMillis()
        val existing = if (id != null) db.personalNoteDao().getById(id) else null
        val entity = PersonalNoteEntity(
            id = existing?.id ?: "pnote_${UUID.randomUUID()}",
            title = title.trim(),
            body = LocalKeystoreCrypto.encrypt(plainBody),
            checklistJson = json.encodeToString(checklist),
            labelsCsv = labelsCsv,
            isPinned = isPinned,
            pinnedCalendarDate = pinnedCalendarDate,
            pinColorHex = pinColorHex,
            createdAtEpochMs = existing?.createdAtEpochMs ?: now,
            updatedAtEpochMs = now
        )
        db.personalNoteDao().upsert(entity)
    }

    suspend fun togglePersonalNoteChecklistItem(note: PersonalNoteUiModel, itemId: String) {
        val updated = note.checklist.map {
            if (it.id == itemId) it.copy(isChecked = !it.isChecked) else it
        }
        db.personalNoteDao().upsert(
            note.entity.copy(
                checklistJson = json.encodeToString(updated),
                updatedAtEpochMs = System.currentTimeMillis()
            )
        )
    }

    suspend fun deletePersonalNote(id: String) = db.personalNoteDao().deleteById(id)

    suspend fun upsertCategory(category: CategoryEntity) = db.categoryDao().upsert(category)

    suspend fun deleteCustomCategory(categoryId: String) {
        db.withTransaction {
            db.taskDao().reassignCategory(categoryId, "cat_general")
            db.goalDao().reassignCategory(categoryId, "cat_general")
            db.categoryDao().deleteCustom(categoryId)
        }
    }

    suspend fun upsertGoal(goal: GoalEntity, milestones: List<GoalMilestoneEntity>) {
        db.withTransaction {
            db.goalDao().upsert(goal.copy(updatedAtEpochMs = System.currentTimeMillis()))
            db.goalMilestoneDao().deleteForGoal(goal.id)
            if (milestones.isNotEmpty()) {
                db.goalMilestoneDao().upsertAll(milestones)
            }
        }
    }

    suspend fun toggleGoalComplete(goal: GoalEntity) {
        db.goalDao().upsert(goal.copy(isCompleted = !goal.isCompleted, updatedAtEpochMs = System.currentTimeMillis()))
    }

    suspend fun toggleGoalMilestone(milestone: GoalMilestoneEntity) {
        db.goalMilestoneDao().upsert(milestone.copy(isCompleted = !milestone.isCompleted))
    }

    suspend fun delayGoal(goal: GoalEntity, reason: String, newDate: String) {
        val newTarget = LocalDate.parse(newDate)
        val tier = LogicalDayEngine.goalTierFor(newTarget).name
        db.goalDao().upsert(
            goal.copy(
                targetDate = newDate,
                tier = tier,
                delayReason = reason,
                delayCount = goal.delayCount + 1,
                updatedAtEpochMs = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteGoal(goalId: String) = db.goalDao().deleteById(goalId)

    suspend fun upsertDetoxHabit(habit: DetoxHabitEntity) = db.detoxHabitDao().upsert(habit)

    suspend fun deleteDetoxHabit(habitId: String) = db.detoxHabitDao().deleteById(habitId)

    suspend fun logDetoxEvent(
        habit: DetoxHabitEntity,
        logicalDate: String,
        eventType: String,
        note: String = "",
        minutesUsed: Int? = null
    ) {
        val now = System.currentTimeMillis()
        val resetsStreak = eventType == "SKIP" || eventType == "SLIP" || eventType == "LEVERAGE_BREACH"
        val badge = when (eventType) {
            "SKIP" -> "badge_neg_skip"
            "SLIP" -> "badge_neg_slip"
            "LEVERAGE_BREACH" -> "badge_neg_breach"
            else -> null
        }
        db.withTransaction {
            db.detoxLogDao().insert(
                DetoxLogEntity(
                    habitId = habit.id,
                    logicalDate = logicalDate,
                    eventType = eventType,
                    note = note,
                    minutesUsed = minutesUsed,
                    badgeAwarded = badge,
                    timestampEpochMs = now
                )
            )
            if (resetsStreak) {
                db.detoxHabitDao().upsert(habit.copy(streakAnchorEpochMs = now))
            }
        }
    }

    suspend fun addDailyAnchor(logicalDate: String, label: String, timeText: String) {
        val existing = db.dailyAnchorDao().getAll().filter { it.logicalDate == logicalDate }
        db.dailyAnchorDao().upsert(
            DailyAnchorEntity(
                id = "anchor_${UUID.randomUUID()}",
                logicalDate = logicalDate,
                label = label.trim(),
                timeText = timeText.trim(),
                sortOrder = existing.size
            )
        )
    }

    suspend fun deleteDailyAnchor(id: String) = db.dailyAnchorDao().deleteById(id)

    suspend fun importBundle(bundle: ImportedBundle) {
        db.withTransaction {
            db.taskHistoryDao().deleteAll()
            db.taskDayNoteDao().deleteAll()
            db.taskCompletionDao().deleteAll()
            db.subtaskDao().deleteAll()
            db.taskDao().deleteAll()
            db.dailyNoteDao().deleteAll()
            db.personalNoteDao().deleteAll()
            db.goalMilestoneDao().deleteAll()
            db.goalDao().deleteAll()
            db.detoxLogDao().deleteAll()
            db.detoxHabitDao().deleteAll()
            db.dailyAnchorDao().deleteAll()
            db.categoryDao().deleteAllCustom()

            db.categoryDao().upsert(CategoryEntity("cat_general", "General", "#4C8BF5", true))
            db.categoryDao().upsert(CategoryEntity("cat_unscheduled", "Unscheduled", "#F59E0B", true))
            if (bundle.categories.isNotEmpty()) db.categoryDao().upsertAll(bundle.categories)
            if (bundle.tasks.isNotEmpty()) db.taskDao().upsertAll(bundle.tasks)
            if (bundle.subtasks.isNotEmpty()) db.subtaskDao().upsertAll(bundle.subtasks)
            if (bundle.taskCompletions.isNotEmpty()) db.taskCompletionDao().upsertAll(bundle.taskCompletions)
            if (bundle.taskDayNotes.isNotEmpty()) db.taskDayNoteDao().upsertAll(bundle.taskDayNotes)
            if (bundle.taskHistory.isNotEmpty()) db.taskHistoryDao().insertAll(bundle.taskHistory)
            if (bundle.dailyNotes.isNotEmpty()) db.dailyNoteDao().upsertAll(bundle.dailyNotes)
            if (bundle.personalNotes.isNotEmpty()) db.personalNoteDao().upsertAll(bundle.personalNotes)
            if (bundle.goals.isNotEmpty()) db.goalDao().upsertAll(bundle.goals)
            if (bundle.goalMilestones.isNotEmpty()) db.goalMilestoneDao().upsertAll(bundle.goalMilestones)
            if (bundle.detoxHabits.isNotEmpty()) db.detoxHabitDao().upsertAll(bundle.detoxHabits)
            if (bundle.detoxLogs.isNotEmpty()) db.detoxLogDao().insertAll(bundle.detoxLogs)
            if (bundle.dailyAnchors.isNotEmpty()) db.dailyAnchorDao().upsertAll(bundle.dailyAnchors)
            db.legacyMetadataDao().upsert(bundle.legacyMetadata)
        }
        settingsDataStore.setOnboardingCompleted(true)
    }

    suspend fun exportNativeJson(): String {
        val meta = db.legacyMetadataDao().get()
        return NexaJsonCodec.exportNativeJson(
            categories = db.categoryDao().getAll(),
            tasks = db.taskDao().getAll(),
            subtasks = db.subtaskDao().getAll(),
            taskCompletions = db.taskCompletionDao().getAll(),
            taskDayNotes = db.taskDayNoteDao().getAll(),
            taskHistory = db.taskHistoryDao().getAll(),
            dailyNotes = db.dailyNoteDao().getAll(),
            personalNotes = db.personalNoteDao().getAll(),
            goals = db.goalDao().getAll(),
            goalMilestones = db.goalMilestoneDao().getAll(),
            detoxHabits = db.detoxHabitDao().getAll(),
            detoxLogs = db.detoxLogDao().getAll(),
            dailyAnchors = db.dailyAnchorDao().getAll(),
            rawUnknownFieldsJson = meta?.rawUnknownFieldsJson ?: "{}"
        )
    }

    suspend fun getUncheckedSummaryForDate(logicalDate: LocalDate): Pair<List<String>, List<String>> {
        val dateStr = logicalDate.toString()
        val tasks = db.taskDao().getAll()
        val completions = db.taskCompletionDao().getAll()
            .filter { it.date == dateStr && it.isCompleted }
            .map { it.taskId }
            .toSet()

        val uncheckedTasks = tasks.filter { task ->
            task.taskType != "UNSCHEDULED" &&
                LogicalDayEngine.shouldTaskAppearOnDate(task, logicalDate) &&
                !(if (task.taskType == "DAILY" || task.taskType == "FREQUENT") task.id in completions else task.isCompleted)
        }.map { it.title }

        val uncheckedGoals = db.goalDao().getAll()
            .filter { !it.isCompleted }
            .map { it.title }

        return uncheckedTasks to uncheckedGoals
    }
}
