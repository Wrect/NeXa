package com.nexa.app.data.repository

import androidx.room.withTransaction
import com.nexa.app.data.db.CategoryEntity
import com.nexa.app.data.db.DailyAnchorEntity
import com.nexa.app.data.db.DailyNoteEntity
import com.nexa.app.data.db.DetoxHabitEntity
import com.nexa.app.data.db.DetoxLogEntity
import com.nexa.app.data.db.GoalEntity
import com.nexa.app.data.db.GoalMilestoneEntity
import com.nexa.app.data.db.NexaDatabase
import com.nexa.app.data.db.PersonalNoteEntity
import com.nexa.app.data.db.SubtaskEntity
import com.nexa.app.data.db.TaskCompletionEntity
import com.nexa.app.data.db.TaskDayNoteEntity
import com.nexa.app.data.db.TaskEntity
import com.nexa.app.data.db.TaskHistoryEntity
import com.nexa.app.data.json.NexaJsonCodec
import com.nexa.app.data.prefs.SettingsDataStore
import com.nexa.app.domain.DetoxCalculator
import com.nexa.app.domain.DetoxEventType
import com.nexa.app.domain.LogicalDayEngine
import com.nexa.app.domain.TaskType
import com.nexa.app.domain.WorkspaceType
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.LocalDate
import java.util.UUID

data class ImportSummary(
    val sourceVersion: String,
    val tasksCount: Int,
    val goalsCount: Int,
    val personalNotesCount: Int,
    val dailyNotesCount: Int
)

data class UncheckedAlertSummary(
    val logicalDate: String,
    val uncheckedTasks: List<TaskEntity>,
    val uncheckedGoals: List<GoalEntity>
) {
    val totalCount: Int get() = uncheckedTasks.size + uncheckedGoals.size
}

class NexaRepository(
    private val db: NexaDatabase,
    val settingsStore: SettingsDataStore
) {
    private val mapJson = Json { ignoreUnknownKeys = true }

    val categoriesFlow: Flow<List<CategoryEntity>> = db.categoryDao().observeAll()
    val tasksFlow: Flow<List<TaskEntity>> = db.taskDao().observeAll()
    val subtasksFlow: Flow<List<SubtaskEntity>> = db.subtaskDao().observeAll()
    val completionsFlow: Flow<List<TaskCompletionEntity>> = db.taskCompletionDao().observeAll()
    val taskDayNotesFlow: Flow<List<TaskDayNoteEntity>> = db.taskDayNoteDao().observeAll()
    val taskHistoryFlow: Flow<List<TaskHistoryEntity>> = db.taskHistoryDao().observeAll()
    val dailyNotesFlow: Flow<List<DailyNoteEntity>> = db.dailyNoteDao().observeAll()
    val personalNotesFlow: Flow<List<PersonalNoteEntity>> = db.personalNoteDao().observeAll()
    val goalsFlow: Flow<List<GoalEntity>> = db.goalDao().observeAll()
    val milestonesFlow: Flow<List<GoalMilestoneEntity>> = db.goalMilestoneDao().observeAll()
    val detoxHabitsFlow: Flow<List<DetoxHabitEntity>> = db.detoxDao().observeHabits()
    val detoxLogsFlow: Flow<List<DetoxLogEntity>> = db.detoxDao().observeLogs()
    val dailyAnchorsFlow: Flow<List<DailyAnchorEntity>> = db.dailyAnchorDao().observeAll()
    val legacyMetadataFlow = db.legacyMetadataDao().observe()

    suspend fun ensureSystemCategoriesOnly() {
        val existing = db.categoryDao().getAllNow()
        val required = NexaJsonCodec.ensureSystemCategories(existing)
        if (required.size != existing.size) {
            db.categoryDao().upsertAll(required)
        }
    }

    // ==================== IDEMPOTENT 08:00 AM TAB-ISOLATED AUTO-ROLLOVER ====================
    suspend fun runRolloverCatchUp(): Int {
        val settings = settingsStore.getCurrent()
        val today = LogicalDayEngine.currentLogicalDate()
        val todayStr = LogicalDayEngine.formatDate(today)
        val lastProcessedStr = settings.lastProcessedLogicalDate

        if (!settings.rolloverEnabled) {
            if (lastProcessedStr != todayStr) settingsStore.setLastProcessedLogicalDate(todayStr)
            return 0
        }

        if (lastProcessedStr == todayStr) return 0

        var rolledCount = 0
        db.withTransaction {
            val allTasks = db.taskDao().getAllNow()
            val allCompletions = db.taskCompletionDao().getAllNow()
                .associateBy { "${it.taskId}::${it.date}" }
            val nowMs = System.currentTimeMillis()

            for (task in allTasks) {
                if (task.deletedFromDate != null) continue
                val type = TaskType.fromString(task.taskType)

                // Rule: Daily tasks & Normal tasks do NOT auto-rollover!
                // Official tasks roll over inside Official. Frequent tasks roll over inside Personal.
                when (type) {
                    TaskType.OFFICIAL -> {
                        val sched = LogicalDayEngine.parseDate(task.scheduledDate) ?: continue
                        if (sched.isBefore(today) && !task.isCompleted) {
                            val updated = task.copy(
                                scheduledDate = todayStr,
                                isRolledOver = true,
                                originalDate = task.originalDate ?: task.scheduledDate,
                                updatedAtEpochMs = nowMs
                            )
                            db.taskDao().upsert(updated)
                            db.taskHistoryDao().insert(
                                TaskHistoryEntity(
                                    taskId = task.id,
                                    timestampEpochMs = nowMs,
                                    fieldChanged = "Auto-Rollover (08:00 AM)",
                                    oldValue = task.scheduledDate ?: "-",
                                    newValue = todayStr
                                )
                            )
                            rolledCount++
                        }
                    }
                    TaskType.FREQUENT -> {
                        val anchor = LogicalDayEngine.parseDate(task.scheduledDate ?: task.startDate) ?: continue
                        val prevDay = today.minusDays(1)
                        val cycle = task.recurrenceCycleDays.coerceAtLeast(2)
                        // Check if task had an uncompleted due occurrence strictly before today
                        val targetCheckDate = if (task.scheduledDate != null && anchor.isBefore(today)) {
                            anchor
                        } else if (!prevDay.isBefore(anchor) && LogicalDayEngine.daysBetween(anchor, prevDay) % cycle == 0L) {
                            prevDay
                        } else null

                        if (targetCheckDate != null) {
                            val checkDateStr = LogicalDayEngine.formatDate(targetCheckDate)
                            val wasDone = allCompletions["${task.id}::$checkDateStr"]?.isCompleted ?: task.isCompleted
                            if (!wasDone) {
                                val updated = task.copy(
                                    scheduledDate = todayStr,
                                    isRolledOver = true,
                                    originalDate = task.originalDate ?: checkDateStr,
                                    updatedAtEpochMs = nowMs
                                )
                                db.taskDao().upsert(updated)
                                db.taskHistoryDao().insert(
                                    TaskHistoryEntity(
                                        taskId = task.id,
                                        timestampEpochMs = nowMs,
                                        fieldChanged = "Auto-Rollover (08:00 AM)",
                                        oldValue = checkDateStr,
                                        newValue = todayStr
                                    )
                                )
                                rolledCount++
                            }
                        }
                    }
                    else -> {
                        // DAILY, NORMAL, MULTI_DAY, UNSCHEDULED, MILESTONE do not auto-rollover here
                    }
                }
            }

            // Goals: Incomplete goals roll over inside Goals view after 08:00 AM
            val allGoals = db.goalDao().getAllNow()
            for (goal in allGoals) {
                val target = LogicalDayEngine.parseDate(goal.targetDate) ?: continue
                if (target.isBefore(today) && !goal.isCompleted) {
                    val updated = goal.copy(
                        targetDate = todayStr,
                        isRolledOver = true,
                        tier = LogicalDayEngine.classifyGoalTier(todayStr, today).name,
                        updatedAtEpochMs = nowMs
                    )
                    db.goalDao().upsert(updated)
                    rolledCount++
                }
            }
        }

        settingsStore.setLastProcessedLogicalDate(todayStr)
        return rolledCount
    }

    // ==================== SINGLE @TRANSACTION JSON IMPORT & EXPORT ====================
    suspend fun importJson(rawText: String): Result<ImportSummary> = runCatching {
        val bundle = NexaJsonCodec.parseImportJson(rawText).getOrThrow()
        db.withTransaction {
            db.categoryDao().upsertAll(bundle.categories)

            db.taskDao().deleteAll()
            db.subtaskDao().deleteAll()
            db.taskCompletionDao().deleteAll()
            db.taskDayNoteDao().deleteAll()
            db.taskHistoryDao().deleteAll()
            db.dailyNoteDao().deleteAll()
            db.personalNoteDao().deleteAll()
            db.goalDao().deleteAll()
            db.goalMilestoneDao().deleteAll()
            db.detoxDao().deleteAllHabits()
            db.detoxDao().deleteAllLogs()
            db.dailyAnchorDao().deleteAll()

            db.taskDao().upsertAll(bundle.tasks)
            db.subtaskDao().upsertAll(bundle.subtasks)
            db.taskCompletionDao().upsertAll(bundle.completions)
            db.taskDayNoteDao().upsertAll(bundle.taskDayNotes)
            db.taskHistoryDao().insertAll(bundle.taskHistory)
            db.dailyNoteDao().upsertAll(bundle.dailyNotes)
            db.personalNoteDao().upsertAll(bundle.personalNotes)
            db.goalDao().upsertAll(bundle.goals)
            db.goalMilestoneDao().upsertAll(bundle.milestones)
            db.detoxDao().upsertHabits(bundle.detoxHabits)
            db.detoxDao().insertLogs(bundle.detoxLogs)
            db.dailyAnchorDao().upsertAll(bundle.dailyAnchors)
            db.legacyMetadataDao().upsert(bundle.legacyMetadata)
        }
        settingsStore.setOnboardingComplete(true)
        ImportSummary(
            sourceVersion = bundle.sourceSchemaVersion,
            tasksCount = bundle.tasks.size,
            goalsCount = bundle.goals.size,
            personalNotesCount = bundle.personalNotes.size,
            dailyNotesCount = bundle.dailyNotes.size
        )
    }

    suspend fun exportJson(): String = db.withTransaction {
        NexaJsonCodec.encodeNativeExport(
            categories = db.categoryDao().getAllNow(),
            tasks = db.taskDao().getAllNow(),
            subtasks = db.subtaskDao().getAllNow(),
            completions = db.taskCompletionDao().getAllNow(),
            taskDayNotes = db.taskDayNoteDao().getAllNow(),
            taskHistory = db.taskHistoryDao().getAllNow(),
            dailyNotes = db.dailyNoteDao().getAllNow(),
            personalNotes = db.personalNoteDao().getAllNow(),
            goals = db.goalDao().getAllNow(),
            milestones = db.goalMilestoneDao().getAllNow(),
            detoxHabits = db.detoxDao().getHabitsNow(),
            detoxLogs = db.detoxDao().getLogsNow(),
            dailyAnchors = db.dailyAnchorDao().getAllNow(),
            legacyMeta = db.legacyMetadataDao().getNow()
        )
    }

    // ==================== TASK CRUD + AUDIT HISTORY ====================
    suspend fun saveTaskWithSubtasks(
        task: TaskEntity,
        subtaskTitles: List<Pair<String?, String>>,
        dayNoteDate: String?,
        dayNoteText: String?
    ) {
        val nowMs = System.currentTimeMillis()
        db.withTransaction {
            val existing = db.taskDao().getById(task.id)
            val normalizedTask = if (task.taskType == TaskType.UNSCHEDULED.name) {
                task.copy(
                    categoryId = "cat_unscheduled",
                    scheduledDate = null,
                    startDate = null,
                    endDate = null,
                    updatedAtEpochMs = nowMs
                )
            } else {
                task.copy(updatedAtEpochMs = nowMs)
            }

            if (existing != null) {
                recordDiff(existing.id, nowMs, "Title", existing.title, normalizedTask.title)
                recordDiff(existing.id, nowMs, "Task Type", existing.taskType, normalizedTask.taskType)
                recordDiff(existing.id, nowMs, "Category", existing.categoryId, normalizedTask.categoryId)
                recordDiff(existing.id, nowMs, "Urgency", existing.urgency, normalizedTask.urgency)
                recordDiff(existing.id, nowMs, "Custom Fill", existing.customFillHex ?: "None", normalizedTask.customFillHex ?: "None")
                recordDiff(existing.id, nowMs, "Pinned", existing.isPinned.toString(), normalizedTask.isPinned.toString())
                recordDiff(existing.id, nowMs, "Scheduled Date", existing.scheduledDate ?: "Unscheduled", normalizedTask.scheduledDate ?: "Unscheduled")
                recordDiff(existing.id, nowMs, "Multi-Day Span", "${existing.startDate ?: "-"} -> ${existing.endDate ?: "-"}", "${normalizedTask.startDate ?: "-"} -> ${normalizedTask.endDate ?: "-"}")
            }

            db.taskDao().upsert(normalizedTask)

            // Sync subtasks
            val oldSubs = db.subtaskDao().getForTask(normalizedTask.id)
            val oldMap = oldSubs.associateBy { it.id }
            val newSubs = subtaskTitles.mapIndexed { idx, (optId, title) ->
                val sid = optId ?: "st_${UUID.randomUUID()}"
                val prev = oldMap[sid]
                SubtaskEntity(
                    id = sid,
                    taskId = normalizedTask.id,
                    title = title.trim(),
                    sortOrder = idx,
                    isCompleted = prev?.isCompleted ?: false
                )
            }
            if (existing != null && oldSubs.map { it.title } != newSubs.map { it.title }) {
                db.taskHistoryDao().insert(
                    TaskHistoryEntity(
                        taskId = normalizedTask.id,
                        timestampEpochMs = nowMs,
                        fieldChanged = "Subtasks",
                        oldValue = oldSubs.joinToString(", ") { it.title }.ifEmpty { "None" },
                        newValue = newSubs.joinToString(", ") { it.title }.ifEmpty { "None" }
                    )
                )
            }
            db.subtaskDao().deleteForTask(normalizedTask.id)
            if (newSubs.isNotEmpty()) db.subtaskDao().upsertAll(newSubs)

            if (dayNoteDate != null && dayNoteText != null) {
                saveTaskDayNoteInternal(normalizedTask.id, dayNoteDate, dayNoteText, nowMs)
            }
        }
    }

    private suspend fun recordDiff(taskId: String, ts: Long, field: String, oldVal: String, newVal: String) {
        if (oldVal != newVal) {
            db.taskHistoryDao().insert(TaskHistoryEntity(0L, taskId, ts, field, oldVal, newVal))
        }
    }

    suspend fun toggleTaskCompletion(task: TaskEntity, dateStr: String) {
        if (LogicalDayEngine.isPastLogicalDay(dateStr)) return
        val nowMs = System.currentTimeMillis()
        db.withTransaction {
            val type = TaskType.fromString(task.taskType)
            val subs = db.subtaskDao().getForTask(task.id)

            if (type == TaskType.MULTI_DAY || type == TaskType.NORMAL || type == TaskType.OFFICIAL || type == TaskType.UNSCHEDULED || type == TaskType.MILESTONE) {
                // Single shared checkbox (propagates immediately across every day in MULTI_DAY span!)
                val nextChecked = !task.isCompleted
                db.taskDao().upsert(task.copy(isCompleted = nextChecked, updatedAtEpochMs = nowMs))
                if (subs.isNotEmpty()) {
                    db.subtaskDao().upsertAll(subs.map { it.copy(isCompleted = nextChecked) })
                }
                db.taskHistoryDao().insert(
                    TaskHistoryEntity(0L, task.id, nowMs, "Completion ($dateStr)", task.isCompleted.toString(), nextChecked.toString())
                )
            } else {
                // Recurring DAILY / FREQUENT: per-day completion row
                val current = db.taskCompletionDao().get(task.id, dateStr)
                val nextChecked = !(current?.isCompleted ?: false)
                val subMap = subs.associate { it.id to nextChecked }
                db.taskCompletionDao().upsert(
                    TaskCompletionEntity(
                        taskId = task.id,
                        date = dateStr,
                        isCompleted = nextChecked,
                        subtaskStatesJson = mapJson.encodeToString(subMap),
                        updatedAtEpochMs = nowMs
                    )
                )
                db.taskHistoryDao().insert(
                    TaskHistoryEntity(0L, task.id, nowMs, "Completion ($dateStr)", (!nextChecked).toString(), nextChecked.toString())
                )
            }
        }
    }

    suspend fun toggleSubtaskCompletion(task: TaskEntity, subtask: SubtaskEntity, dateStr: String) {
        if (LogicalDayEngine.isPastLogicalDay(dateStr)) return
        val nowMs = System.currentTimeMillis()
        db.withTransaction {
            val type = TaskType.fromString(task.taskType)
            val allSubs = db.subtaskDao().getForTask(task.id)

            if (type == TaskType.DAILY || type == TaskType.FREQUENT) {
                val cur = db.taskCompletionDao().get(task.id, dateStr)
                val map = decodeSubtaskMap(cur?.subtaskStatesJson).toMutableMap()
                val prev = map[subtask.id] ?: (cur?.isCompleted ?: false)
                val next = !prev
                map[subtask.id] = next
                val allDone = allSubs.isNotEmpty() && allSubs.all { map[it.id] == true }
                db.taskCompletionDao().upsert(
                    TaskCompletionEntity(
                        taskId = task.id,
                        date = dateStr,
                        isCompleted = allDone,
                        subtaskStatesJson = mapJson.encodeToString(map),
                        updatedAtEpochMs = nowMs
                    )
                )
                db.taskHistoryDao().insert(
                    TaskHistoryEntity(0L, task.id, nowMs, "Subtask '${subtask.title}' ($dateStr)", prev.toString(), next.toString())
                )
            } else {
                val next = !subtask.isCompleted
                val updatedSub = subtask.copy(isCompleted = next)
                db.subtaskDao().upsert(updatedSub)
                val allDone = allSubs.all { if (it.id == subtask.id) next else it.isCompleted }
                db.taskDao().upsert(task.copy(isCompleted = allDone, updatedAtEpochMs = nowMs))
                db.taskHistoryDao().insert(
                    TaskHistoryEntity(0L, task.id, nowMs, "Subtask '${subtask.title}'", subtask.isCompleted.toString(), next.toString())
                )
            }
        }
    }

    suspend fun editSubtaskTitle(task: TaskEntity, subtask: SubtaskEntity, newTitle: String, dateStr: String) {
        if (LogicalDayEngine.isPastLogicalDay(dateStr)) return
        val clean = newTitle.trim()
        if (clean.isEmpty() || clean == subtask.title) return
        val nowMs = System.currentTimeMillis()
        db.withTransaction {
            db.subtaskDao().upsert(subtask.copy(title = clean))
            db.taskHistoryDao().insert(TaskHistoryEntity(0L, task.id, nowMs, "Subtask Renamed", subtask.title, clean))
        }
    }

    suspend fun reorderSubtask(task: TaskEntity, subtaskId: String, direction: Int, dateStr: String) {
        if (LogicalDayEngine.isPastLogicalDay(dateStr)) return
        val nowMs = System.currentTimeMillis()
        db.withTransaction {
            val list = db.subtaskDao().getForTask(task.id).sortedBy { it.sortOrder }.toMutableList()
            val idx = list.indexOfFirst { it.id == subtaskId }
            val targetIdx = idx + direction
            if (idx == -1 || targetIdx !in list.indices) return@withTransaction
            val moved = list.removeAt(idx)
            list.add(targetIdx, moved)
            val reindexed = list.mapIndexed { i, s -> s.copy(sortOrder = i) }
            db.subtaskDao().upsertAll(reindexed)
            db.taskHistoryDao().insert(
                TaskHistoryEntity(0L, task.id, nowMs, "Subtask Reordered", "pos ${idx + 1}", "pos ${targetIdx + 1} (${moved.title})")
            )
        }
    }

    suspend fun updateTaskFillColor(task: TaskEntity, colorHex: String?, dateStr: String) {
        if (LogicalDayEngine.isPastLogicalDay(dateStr)) return
        val nowMs = System.currentTimeMillis()
        db.withTransaction {
            db.taskDao().upsert(task.copy(customFillHex = colorHex, updatedAtEpochMs = nowMs))
            db.taskHistoryDao().insert(
                TaskHistoryEntity(0L, task.id, nowMs, "Custom Fill Color", task.customFillHex ?: "None", colorHex ?: "None")
            )
        }
    }

    suspend fun toggleTaskPin(task: TaskEntity, dateStr: String) {
        if (LogicalDayEngine.isPastLogicalDay(dateStr)) return
        val nowMs = System.currentTimeMillis()
        val next = !task.isPinned
        db.withTransaction {
            db.taskDao().upsert(task.copy(isPinned = next, updatedAtEpochMs = nowMs))
            db.taskHistoryDao().insert(TaskHistoryEntity(0L, task.id, nowMs, "Pinned", task.isPinned.toString(), next.toString()))
        }
    }

    suspend fun delayTask(task: TaskEntity, reason: String, newDateStr: String, fromDateStr: String) {
        if (LogicalDayEngine.isPastLogicalDay(fromDateStr)) return
        val nowMs = System.currentTimeMillis()
        db.withTransaction {
            val updated = task.copy(
                scheduledDate = newDateStr,
                taskType = if (task.taskType == TaskType.UNSCHEDULED.name) {
                    if (task.workspace == WorkspaceType.OFFICIAL.name) TaskType.OFFICIAL.name else TaskType.NORMAL.name
                } else task.taskType,
                originalDate = task.originalDate ?: fromDateStr,
                delayReason = reason.trim(),
                delayCount = task.delayCount + 1,
                isRolledOver = false,
                updatedAtEpochMs = nowMs
            )
            db.taskDao().upsert(updated)
            db.taskHistoryDao().insert(
                TaskHistoryEntity(
                    taskId = task.id,
                    timestampEpochMs = nowMs,
                    fieldChanged = "Delayed",
                    oldValue = fromDateStr,
                    newValue = "$newDateStr (Reason: ${reason.trim()})"
                )
            )
        }
    }

    suspend fun scheduleUnscheduledTask(task: TaskEntity, targetDateStr: String) {
        val nowMs = System.currentTimeMillis()
        db.withTransaction {
            val newType = if (task.workspace == WorkspaceType.OFFICIAL.name) TaskType.OFFICIAL.name else TaskType.NORMAL.name
            val updated = task.copy(
                taskType = newType,
                categoryId = if (task.categoryId == "cat_unscheduled") "cat_general" else task.categoryId,
                scheduledDate = targetDateStr,
                updatedAtEpochMs = nowMs
            )
            db.taskDao().upsert(updated)
            db.taskHistoryDao().insert(
                TaskHistoryEntity(0L, task.id, nowMs, "Scheduled From Unscheduled", "Unscheduled", targetDateStr)
            )
        }
    }

    suspend fun deleteTask(task: TaskEntity, currentSelectedDate: String) {
        if (LogicalDayEngine.isPastLogicalDay(currentSelectedDate)) return
        val nowMs = System.currentTimeMillis()
        db.withTransaction {
            val type = TaskType.fromString(task.taskType)
            if (type == TaskType.DAILY || type == TaskType.FREQUENT) {
                // Non-destructive soft-delete from active date forward so past days remain intact!
                db.taskDao().upsert(task.copy(deletedFromDate = currentSelectedDate, updatedAtEpochMs = nowMs))
                db.taskHistoryDao().insert(
                    TaskHistoryEntity(0L, task.id, nowMs, "Removed From Date Forward", "Active", "Deleted from $currentSelectedDate")
                )
            } else {
                db.subtaskDao().deleteForTask(task.id)
                db.taskDao().deleteById(task.id)
            }
        }
    }

    suspend fun saveTaskDayNote(taskId: String, dateStr: String, content: String) {
        if (LogicalDayEngine.isPastLogicalDay(dateStr)) return
        db.withTransaction {
            saveTaskDayNoteInternal(taskId, dateStr, content, System.currentTimeMillis())
        }
    }

    private suspend fun saveTaskDayNoteInternal(taskId: String, dateStr: String, content: String, nowMs: Long) {
        val old = db.taskDayNoteDao().getAllNow().firstOrNull { it.taskId == taskId && it.date == dateStr }?.content ?: ""
        if (content.isBlank()) {
            db.taskDayNoteDao().delete(taskId, dateStr)
        } else {
            db.taskDayNoteDao().upsert(TaskDayNoteEntity(taskId, dateStr, content, nowMs))
        }
        if (old != content) {
            db.taskHistoryDao().insert(
                TaskHistoryEntity(0L, taskId, nowMs, "Day Note ($dateStr)", old.ifEmpty { "Empty" }, content.ifEmpty { "Cleared" })
            )
        }
    }

    // ==================== DAILY NOTES (EDITABLE EVEN ON PAST LOGICAL DAYS) ====================
    suspend fun saveDailyNote(dateStr: String, workspace: WorkspaceType, content: String) {
        // Explicit spec exception: Daily Notes remains editable even on past logical days!
        db.dailyNoteDao().upsert(DailyNoteEntity(dateStr, workspace.name, content, System.currentTimeMillis()))
    }

    // ==================== STANDALONE PERSONAL NOTES (100% ISOLATED) ====================
    suspend fun savePersonalNote(note: PersonalNoteEntity) {
        db.personalNoteDao().upsert(note.copy(updatedAtEpochMs = System.currentTimeMillis()))
    }

    suspend fun deletePersonalNote(noteId: String) {
        db.personalNoteDao().deleteById(noteId)
    }

    // ==================== CATEGORIES CRUD ====================
    suspend fun saveCategory(category: CategoryEntity) {
        db.categoryDao().upsert(category)
    }

    suspend fun deleteCustomCategory(categoryId: String, fallbackCategoryId: String = "cat_general") {
        db.withTransaction {
            db.taskDao().reassignCategory(categoryId, fallbackCategoryId)
            db.categoryDao().deleteCustom(categoryId)
        }
    }

    // ==================== GOALS & MILESTONES ====================
    suspend fun saveGoal(goal: GoalEntity, milestones: List<GoalMilestoneEntity>) {
        val tier = LogicalDayEngine.classifyGoalTier(goal.targetDate).name
        val nowMs = System.currentTimeMillis()
        db.withTransaction {
            db.goalDao().upsert(goal.copy(tier = tier, updatedAtEpochMs = nowMs))
            db.goalMilestoneDao().deleteForGoal(goal.id)
            if (milestones.isNotEmpty()) db.goalMilestoneDao().upsertAll(milestones)
        }
    }

    suspend fun toggleGoalCompletion(goal: GoalEntity) {
        db.goalDao().upsert(goal.copy(isCompleted = !goal.isCompleted, isRolledOver = false, updatedAtEpochMs = System.currentTimeMillis()))
    }

    suspend fun toggleMilestoneCompletion(milestone: GoalMilestoneEntity) {
        db.goalMilestoneDao().upsert(milestone.copy(isCompleted = !milestone.isCompleted))
    }

    suspend fun delayGoal(goal: GoalEntity, reason: String, newDateStr: String) {
        val tier = LogicalDayEngine.classifyGoalTier(newDateStr).name
        db.goalDao().upsert(
            goal.copy(
                targetDate = newDateStr,
                tier = tier,
                isRolledOver = false,
                delayReason = reason.trim(),
                delayCount = goal.delayCount + 1,
                updatedAtEpochMs = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteGoal(goalId: String) {
        db.withTransaction {
            db.goalMilestoneDao().deleteForGoal(goalId)
            db.goalDao().deleteById(goalId)
        }
    }

    // ==================== DETOX & LEVERAGE LIMIT BREACH ====================
    suspend fun saveDetoxHabit(habit: DetoxHabitEntity) {
        db.detoxDao().upsertHabit(habit)
    }

    suspend fun deleteDetoxHabit(habitId: String) {
        db.withTransaction {
            db.detoxDao().deleteLogsForHabit(habitId)
            db.detoxDao().deleteHabit(habitId)
        }
    }

    suspend fun logDetoxEvent(
        habit: DetoxHabitEntity,
        eventType: DetoxEventType,
        note: String = "",
        minutesUsed: Int? = null
    ) {
        val nowMs = System.currentTimeMillis()
        val logicalDate = LogicalDayEngine.currentLogicalDateStr()
        val negBadge = DetoxCalculator.negativeBadgeFor(eventType)?.key
        db.withTransaction {
            db.detoxDao().insertLog(
                DetoxLogEntity(
                    habitId = habit.id,
                    logicalDate = logicalDate,
                    eventType = eventType.name,
                    note = note.trim(),
                    minutesUsed = minutesUsed,
                    badgeAwarded = negBadge,
                    timestampEpochMs = nowMs
                )
            )
            // Skip, Slip, or Leverage Limit Breach resets BOTH streak AND active positive badges for this habit
            if (eventType == DetoxEventType.SKIP || eventType == DetoxEventType.SLIP || eventType == DetoxEventType.LEVERAGE_BREACH) {
                db.detoxDao().upsertHabit(habit.copy(streakAnchorEpochMs = nowMs))
            }
        }
    }

    // ==================== DAILY ANCHORS ====================
    suspend fun saveDailyAnchor(anchor: DailyAnchorEntity) {
        db.dailyAnchorDao().upsert(anchor)
    }

    suspend fun deleteDailyAnchor(id: String) {
        db.dailyAnchorDao().deleteById(id)
    }

    // ==================== UNCHECKED ITEMS QUERY (FOR 12:00 AM NOTIFICATION & REVIEW POPUP) ====================
    suspend fun computeUncheckedForCurrentLogicalDay(): UncheckedAlertSummary {
        val logicalDate = LogicalDayEngine.currentLogicalDate()
        val dateStr = LogicalDayEngine.formatDate(logicalDate)
        val allTasks = db.taskDao().getAllNow()
        val completionsMap = db.taskCompletionDao().getAllNow()
            .filter { it.date == dateStr }
            .associateBy { it.taskId }

        val uncheckedTasks = allTasks.filter { task ->
            // STRICT EXCLUSION: Never include Empty/Unscheduled tasks in the 12:00 AM notification
            if (task.taskType == TaskType.UNSCHEDULED.name) return@filter false
            if (!isTaskActiveOnDate(task, logicalDate)) return@filter false
            val isDone = isTaskCompletedOnDate(task, completionsMap[task.id])
            !isDone
        }

        val uncheckedGoals = db.goalDao().getAllNow().filter { goal ->
            !goal.isCompleted && goal.targetDate <= dateStr
        }

        return UncheckedAlertSummary(dateStr, uncheckedTasks, uncheckedGoals)
    }

    fun isTaskActiveOnDate(task: TaskEntity, date: LocalDate): Boolean {
        val dateStr = LogicalDayEngine.formatDate(date)
        if (task.deletedFromDate != null && dateStr >= task.deletedFromDate) return false
        return when (TaskType.fromString(task.taskType)) {
            TaskType.UNSCHEDULED -> true
            TaskType.MULTI_DAY -> {
                val s = LogicalDayEngine.parseDate(task.startDate) ?: return false
                val e = LogicalDayEngine.parseDate(task.endDate) ?: s
                !date.isBefore(s) && !date.isAfter(e)
            }
            TaskType.DAILY -> {
                val anchor = LogicalDayEngine.parseDate(task.startDate) ?: LocalDate.of(2026, 1, 1)
                !date.isBefore(anchor)
            }
            TaskType.FREQUENT -> {
                if (task.isRolledOver && task.scheduledDate == dateStr) return true
                val anchor = LogicalDayEngine.parseDate(task.startDate ?: task.scheduledDate) ?: return false
                if (date.isBefore(anchor)) return false
                val cycle = task.recurrenceCycleDays.coerceAtLeast(2)
                LogicalDayEngine.daysBetween(anchor, date) % cycle == 0L
            }
            TaskType.NORMAL, TaskType.OFFICIAL, TaskType.MILESTONE -> {
                task.scheduledDate == dateStr
            }
        }
    }

    fun isTaskCompletedOnDate(task: TaskEntity, dayCompletion: TaskCompletionEntity?): Boolean {
        return when (TaskType.fromString(task.taskType)) {
            TaskType.DAILY, TaskType.FREQUENT -> dayCompletion?.isCompleted ?: false
            else -> task.isCompleted
        }
    }

    fun decodeSubtaskMap(rawJson: String?): Map<String, Boolean> {
        if (rawJson.isNullOrBlank() || rawJson == "{}") return emptyMap()
        return try {
            mapJson.decodeFromString<Map<String, Boolean>>(rawJson)
        } catch (_: Exception) {
            emptyMap()
        }
    }
}
