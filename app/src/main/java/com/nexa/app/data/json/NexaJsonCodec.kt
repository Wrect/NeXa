package com.nexa.app.data.json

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
import com.nexa.app.security.LocalKeystoreCrypto
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.UUID
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull

@Serializable
data class NativeBackupDto(
    val schemaVersion: String = "5.0.0-nexa-native",
    val exportedAtEpochMs: Long = System.currentTimeMillis(),
    val categories: List<CategoryDto> = emptyList(),
    val tasks: List<TaskDto> = emptyList(),
    val subtasks: List<SubtaskDto> = emptyList(),
    val taskCompletions: List<TaskCompletionDto> = emptyList(),
    val taskDayNotes: List<TaskDayNoteDto> = emptyList(),
    val taskHistory: List<TaskHistoryDto> = emptyList(),
    val dailyNotes: List<DailyNoteDto> = emptyList(),
    val personalNotes: List<PersonalNoteDto> = emptyList(),
    val goals: List<GoalDto> = emptyList(),
    val goalMilestones: List<GoalMilestoneDto> = emptyList(),
    val detoxHabits: List<DetoxHabitDto> = emptyList(),
    val detoxLogs: List<DetoxLogDto> = emptyList(),
    val dailyAnchors: List<DailyAnchorDto> = emptyList(),
    val rawUnknownFieldsJson: String = "{}"
)

@Serializable data class CategoryDto(val id: String, val name: String, val colorHex: String, val isSystem: Boolean = false)
@Serializable data class TaskDto(
    val id: String, val workspace: String, val title: String, val taskType: String,
    val categoryId: String, val urgency: String, val customFillHex: String? = null,
    val isPinned: Boolean = false, val scheduledDate: String? = null,
    val startDate: String? = null, val endDate: String? = null,
    val timeWindow: String = "Anytime", val startTime: String? = null,
    val endTime: String? = null, val deadlineTime: String? = null,
    val recurrenceCycleDays: Int? = null, val isCompleted: Boolean = false,
    val isRolledOver: Boolean = false, val originalDate: String? = null,
    val delayReason: String? = null, val delayCount: Int = 0,
    val sortOrder: Int = 0, val createdAtEpochMs: Long = 0L,
    val updatedAtEpochMs: Long = 0L, val deletedFromDate: String? = null
)
@Serializable data class SubtaskDto(val id: String, val taskId: String, val title: String, val sortOrder: Int, val isCompleted: Boolean = false)
@Serializable data class TaskCompletionDto(val taskId: String, val date: String, val isCompleted: Boolean, val subtaskStatesJson: String? = null, val updatedAtEpochMs: Long = 0L)
@Serializable data class TaskDayNoteDto(val taskId: String, val date: String, val content: String, val updatedAtEpochMs: Long = 0L)
@Serializable data class TaskHistoryDto(val id: Long = 0, val taskId: String, val timestampEpochMs: Long, val fieldChanged: String, val oldValue: String? = null, val newValue: String? = null)
@Serializable data class DailyNoteDto(val date: String, val workspace: String, val content: String, val updatedAtEpochMs: Long = 0L)
@Serializable data class PersonalNoteDto(
    val id: String, val title: String = "", val body: String = "", val checklistJson: String = "[]",
    val labelsCsv: String = "", val isPinned: Boolean = false, val pinnedCalendarDate: String? = null,
    val pinColorHex: String? = null, val createdAtEpochMs: Long = 0L, val updatedAtEpochMs: Long = 0L
)
@Serializable data class GoalDto(
    val id: String, val title: String, val notes: String = "", val categoryId: String = "cat_general",
    val tier: String, val targetDate: String, val originalTargetDate: String,
    val isCompleted: Boolean = false, val isRolledOver: Boolean = false,
    val delayReason: String? = null, val delayCount: Int = 0,
    val createdAtEpochMs: Long = 0L, val updatedAtEpochMs: Long = 0L
)
@Serializable data class GoalMilestoneDto(val id: String, val goalId: String, val title: String, val targetDate: String, val isCompleted: Boolean = false, val sortOrder: Int = 0, val delayReason: String? = null)
@Serializable data class DetoxHabitDto(
    val id: String, val name: String, val regularRule: String = "", val leverageRuleText: String = "",
    val leverageTimeLimitMinutes: Int? = null, val leverageWeekdaysCsv: String = "",
    val leverageDatesCsv: String = "", val replacementAction: String = "",
    val streakAnchorEpochMs: Long = 0L, val createdAtEpochMs: Long = 0L
)
@Serializable data class DetoxLogDto(
    val id: Long = 0, val habitId: String, val logicalDate: String, val eventType: String,
    val note: String = "", val minutesUsed: Int? = null, val badgeAwarded: String? = null,
    val timestampEpochMs: Long = 0L
)
@Serializable data class DailyAnchorDto(val id: String, val logicalDate: String, val label: String, val timeText: String, val sortOrder: Int = 0)

data class ImportedBundle(
    val schemaVersion: String,
    val categories: List<CategoryEntity>,
    val tasks: List<TaskEntity>,
    val subtasks: List<SubtaskEntity>,
    val taskCompletions: List<TaskCompletionEntity>,
    val taskDayNotes: List<TaskDayNoteEntity>,
    val taskHistory: List<TaskHistoryEntity>,
    val dailyNotes: List<DailyNoteEntity>,
    val personalNotes: List<PersonalNoteEntity>,
    val goals: List<GoalEntity>,
    val goalMilestones: List<GoalMilestoneEntity>,
    val detoxHabits: List<DetoxHabitEntity>,
    val detoxLogs: List<DetoxLogEntity>,
    val dailyAnchors: List<DailyAnchorEntity>,
    val legacyMetadata: LegacyMetadataEntity
)

object NexaJsonCodec {
    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
        encodeDefaults = true
    }

    private val knownTopKeys = setOf(
        "schemaVersion", "version", "exportedAtEpochMs", "categories", "tasks", "taskTemplates",
        "oneOffTasks", "subtasks", "taskCompletions", "completions", "taskDayNotes", "taskNotes",
        "taskHistory", "dailyNotes", "dailyLogs", "personalNotes", "notes", "goals",
        "goalMilestones", "detoxHabits", "addictions", "detoxLogs", "dailyAnchors",
        "rawUnknownFieldsJson"
    )

    fun exportNativeJson(
        categories: List<CategoryEntity>,
        tasks: List<TaskEntity>,
        subtasks: List<SubtaskEntity>,
        taskCompletions: List<TaskCompletionEntity>,
        taskDayNotes: List<TaskDayNoteEntity>,
        taskHistory: List<TaskHistoryEntity>,
        dailyNotes: List<DailyNoteEntity>,
        personalNotes: List<PersonalNoteEntity>,
        goals: List<GoalEntity>,
        goalMilestones: List<GoalMilestoneEntity>,
        detoxHabits: List<DetoxHabitEntity>,
        detoxLogs: List<DetoxLogEntity>,
        dailyAnchors: List<DailyAnchorEntity>,
        rawUnknownFieldsJson: String
    ): String {
        val dto = NativeBackupDto(
            schemaVersion = "5.0.0-nexa-native",
            exportedAtEpochMs = System.currentTimeMillis(),
            categories = categories.map { CategoryDto(it.id, it.name, it.colorHex, it.isSystem) },
            tasks = tasks.map {
                TaskDto(
                    id = it.id, workspace = it.workspace, title = it.title, taskType = it.taskType,
                    categoryId = it.categoryId, urgency = it.urgency, customFillHex = it.customFillHex,
                    isPinned = it.isPinned, scheduledDate = it.scheduledDate,
                    startDate = it.startDate, endDate = it.endDate,
                    timeWindow = it.timeWindow, startTime = it.startTime,
                    endTime = it.endTime, deadlineTime = it.deadlineTime,
                    recurrenceCycleDays = it.recurrenceCycleDays, isCompleted = it.isCompleted,
                    isRolledOver = it.isRolledOver, originalDate = it.originalDate,
                    delayReason = it.delayReason, delayCount = it.delayCount,
                    sortOrder = it.sortOrder, createdAtEpochMs = it.createdAtEpochMs,
                    updatedAtEpochMs = it.updatedAtEpochMs, deletedFromDate = it.deletedFromDate
                )
            },
            subtasks = subtasks.map { SubtaskDto(it.id, it.taskId, it.title, it.sortOrder, it.isCompleted) },
            taskCompletions = taskCompletions.map {
                TaskCompletionDto(it.taskId, it.date, it.isCompleted, it.subtaskStatesJson, it.updatedAtEpochMs)
            },
            taskDayNotes = taskDayNotes.map {
                TaskDayNoteDto(it.taskId, it.date, LocalKeystoreCrypto.decrypt(it.content), it.updatedAtEpochMs)
            },
            taskHistory = taskHistory.map {
                TaskHistoryDto(it.id, it.taskId, it.timestampEpochMs, it.fieldChanged, it.oldValue, it.newValue)
            },
            dailyNotes = dailyNotes.map {
                DailyNoteDto(it.date, it.workspace, LocalKeystoreCrypto.decrypt(it.content), it.updatedAtEpochMs)
            },
            personalNotes = personalNotes.map {
                PersonalNoteDto(
                    id = it.id, title = it.title, body = LocalKeystoreCrypto.decrypt(it.body),
                    checklistJson = it.checklistJson, labelsCsv = it.labelsCsv,
                    isPinned = it.isPinned, pinnedCalendarDate = it.pinnedCalendarDate,
                    pinColorHex = it.pinColorHex, createdAtEpochMs = it.createdAtEpochMs,
                    updatedAtEpochMs = it.updatedAtEpochMs
                )
            },
            goals = goals.map {
                GoalDto(
                    id = it.id, title = it.title, notes = it.notes, categoryId = it.categoryId,
                    tier = it.tier, targetDate = it.targetDate, originalTargetDate = it.originalTargetDate,
                    isCompleted = it.isCompleted, isRolledOver = it.isRolledOver,
                    delayReason = it.delayReason, delayCount = it.delayCount,
                    createdAtEpochMs = it.createdAtEpochMs, updatedAtEpochMs = it.updatedAtEpochMs
                )
            },
            goalMilestones = goalMilestones.map {
                GoalMilestoneDto(it.id, it.goalId, it.title, it.targetDate, it.isCompleted, it.sortOrder, it.delayReason)
            },
            detoxHabits = detoxHabits.map {
                DetoxHabitDto(
                    id = it.id, name = it.name, regularRule = it.regularRule,
                    leverageRuleText = it.leverageRuleText,
                    leverageTimeLimitMinutes = it.leverageTimeLimitMinutes,
                    leverageWeekdaysCsv = it.leverageWeekdaysCsv,
                    leverageDatesCsv = it.leverageDatesCsv,
                    replacementAction = it.replacementAction,
                    streakAnchorEpochMs = it.streakAnchorEpochMs,
                    createdAtEpochMs = it.createdAtEpochMs
                )
            },
            detoxLogs = detoxLogs.map {
                DetoxLogDto(it.id, it.habitId, it.logicalDate, it.eventType, it.note, it.minutesUsed, it.badgeAwarded, it.timestampEpochMs)
            },
            dailyAnchors = dailyAnchors.map { DailyAnchorDto(it.id, it.logicalDate, it.label, it.timeText, it.sortOrder) },
            rawUnknownFieldsJson = rawUnknownFieldsJson
        )
        return json.encodeToString(dto)
    }

    fun parseImport(rawJson: String): ImportedBundle {
        val cleaned = rawJson.trim().removePrefix("\uFEFF")
        val root = json.parseToJsonElement(cleaned).jsonObject
        val schemaVersion = root["schemaVersion"]?.jsonPrimitive?.contentOrNull
            ?: root["version"]?.jsonPrimitive?.contentOrNull
            ?: "2.0.0-fresh"

        if (schemaVersion.startsWith("5.")) {
            val dto = json.decodeFromString<NativeBackupDto>(cleaned)
            return ImportedBundle(
                schemaVersion = dto.schemaVersion,
                categories = dto.categories.map { CategoryEntity(it.id, it.name, it.colorHex, it.isSystem) },
                tasks = dto.tasks.map {
                    TaskEntity(
                        id = it.id, workspace = it.workspace, title = it.title, taskType = it.taskType,
                        categoryId = it.categoryId, urgency = it.urgency, customFillHex = it.customFillHex,
                        isPinned = it.isPinned, scheduledDate = it.scheduledDate,
                        startDate = it.startDate, endDate = it.endDate,
                        timeWindow = it.timeWindow, startTime = it.startTime,
                        endTime = it.endTime, deadlineTime = it.deadlineTime,
                        recurrenceCycleDays = it.recurrenceCycleDays, isCompleted = it.isCompleted,
                        isRolledOver = it.isRolledOver, originalDate = it.originalDate,
                        delayReason = it.delayReason, delayCount = it.delayCount,
                        sortOrder = it.sortOrder, createdAtEpochMs = it.createdAtEpochMs,
                        updatedAtEpochMs = it.updatedAtEpochMs, deletedFromDate = it.deletedFromDate
                    )
                },
                subtasks = dto.subtasks.map { SubtaskEntity(it.id, it.taskId, it.title, it.sortOrder, it.isCompleted) },
                taskCompletions = dto.taskCompletions.map {
                    TaskCompletionEntity(it.taskId, it.date, it.isCompleted, it.subtaskStatesJson, it.updatedAtEpochMs)
                },
                taskDayNotes = dto.taskDayNotes.map {
                    TaskDayNoteEntity(it.taskId, it.date, LocalKeystoreCrypto.encrypt(it.content), it.updatedAtEpochMs)
                },
                taskHistory = dto.taskHistory.map {
                    TaskHistoryEntity(0, it.taskId, it.timestampEpochMs, it.fieldChanged, it.oldValue, it.newValue)
                },
                dailyNotes = dto.dailyNotes.map {
                    DailyNoteEntity(it.date, it.workspace, LocalKeystoreCrypto.encrypt(it.content), it.updatedAtEpochMs)
                },
                personalNotes = dto.personalNotes.map {
                    PersonalNoteEntity(
                        id = it.id, title = it.title, body = LocalKeystoreCrypto.encrypt(it.body),
                        checklistJson = it.checklistJson, labelsCsv = it.labelsCsv,
                        isPinned = it.isPinned, pinnedCalendarDate = it.pinnedCalendarDate,
                        pinColorHex = it.pinColorHex, createdAtEpochMs = it.createdAtEpochMs,
                        updatedAtEpochMs = it.updatedAtEpochMs
                    )
                },
                goals = dto.goals.map {
                    GoalEntity(
                        id = it.id, title = it.title, notes = it.notes, categoryId = it.categoryId,
                        tier = it.tier, targetDate = it.targetDate, originalTargetDate = it.originalTargetDate,
                        isCompleted = it.isCompleted, isRolledOver = it.isRolledOver,
                        delayReason = it.delayReason, delayCount = it.delayCount,
                        createdAtEpochMs = it.createdAtEpochMs, updatedAtEpochMs = it.updatedAtEpochMs
                    )
                },
                goalMilestones = dto.goalMilestones.map {
                    GoalMilestoneEntity(it.id, it.goalId, it.title, it.targetDate, it.isCompleted, it.sortOrder, it.delayReason)
                },
                detoxHabits = dto.detoxHabits.map {
                    DetoxHabitEntity(
                        id = it.id, name = it.name, regularRule = it.regularRule,
                        leverageRuleText = it.leverageRuleText,
                        leverageTimeLimitMinutes = it.leverageTimeLimitMinutes,
                        leverageWeekdaysCsv = it.leverageWeekdaysCsv,
                        leverageDatesCsv = it.leverageDatesCsv,
                        replacementAction = it.replacementAction,
                        streakAnchorEpochMs = it.streakAnchorEpochMs,
                        createdAtEpochMs = it.createdAtEpochMs
                    )
                },
                detoxLogs = dto.detoxLogs.map {
                    DetoxLogEntity(0, it.habitId, it.logicalDate, it.eventType, it.note, it.minutesUsed, it.badgeAwarded, it.timestampEpochMs)
                },
                dailyAnchors = dto.dailyAnchors.map { DailyAnchorEntity(it.id, it.logicalDate, it.label, it.timeText, it.sortOrder) },
                legacyMetadata = LegacyMetadataEntity(
                    sourceSchemaVersion = dto.schemaVersion,
                    rawUnknownFieldsJson = dto.rawUnknownFieldsJson,
                    importedAtEpochMs = System.currentTimeMillis()
                )
            )
        }

        return parseLegacy(root, schemaVersion)
    }

    private fun parseLegacy(root: JsonObject, schemaVersion: String): ImportedBundle {
        val now = System.currentTimeMillis()
        val categories = mutableListOf<CategoryEntity>()
        val tasks = mutableListOf<TaskEntity>()
        val subtasks = mutableListOf<SubtaskEntity>()
        val completions = mutableListOf<TaskCompletionEntity>()
        val taskDayNotes = mutableListOf<TaskDayNoteEntity>()
        val dailyNotes = mutableListOf<DailyNoteEntity>()
        val personalNotes = mutableListOf<PersonalNoteEntity>()
        val goals = mutableListOf<GoalEntity>()
        val detoxHabits = mutableListOf<DetoxHabitEntity>()
        val dailyAnchors = mutableListOf<DailyAnchorEntity>()

        // Categories
        root["categories"]?.asArrayOrNull()?.forEach { el ->
            val obj = el.asObjectOrNull() ?: return@forEach
            val id = obj.str("id") ?: UUID.randomUUID().toString()
            val name = obj.str("name") ?: return@forEach
            val color = obj.str("colorHex") ?: obj.str("color") ?: "#4C8BF5"
            categories += CategoryEntity(id, name, color, isSystem = id == "cat_general" || id == "cat_unscheduled")
        }

        // Legacy 2.0/3.0 flat tasks + 4.x taskTemplates + oneOffTasks
        val allLegacyTaskObjects = buildList {
            root["tasks"]?.asArrayOrNull()?.forEach { it.asObjectOrNull()?.let(::add) }
            root["taskTemplates"]?.asArrayOrNull()?.forEach { it.asObjectOrNull()?.let(::add) }
            root["oneOffTasks"]?.asArrayOrNull()?.forEach { it.asObjectOrNull()?.let(::add) }
        }

        allLegacyTaskObjects.forEachIndexed { idx, obj ->
            val id = obj.str("id") ?: "task_${UUID.randomUUID()}"
            val title = obj.str("title") ?: obj.str("text") ?: "Untitled Task"
            val rawType = (obj.str("taskType") ?: obj.str("type") ?: "NORMAL").uppercase()
            val rawWorkspace = (obj.str("workspace") ?: obj.str("section") ?: "").uppercase()
            val workspace = when {
                rawWorkspace == "OFFICIAL" || rawType == "OFFICIAL" -> "OFFICIAL"
                else -> "PERSONAL"
            }
            val mappedType = when (rawType) {
                "DAILY" -> "DAILY"
                "FREQUENT", "RECURRING" -> "FREQUENT"
                "OFFICIAL" -> "OFFICIAL"
                "MULTI_DAY", "MULTIDAY" -> "MULTI_DAY"
                "MILESTONE" -> "MILESTONE"
                "UNSCHEDULED", "EMPTY" -> "UNSCHEDULED"
                else -> if (workspace == "OFFICIAL") "OFFICIAL" else "NORMAL"
            }
            val scheduledDate = obj.str("scheduledDate") ?: obj.str("date")
            val categoryId = obj.str("categoryId") ?: if (mappedType == "UNSCHEDULED") "cat_unscheduled" else "cat_general"
            val urgency = (obj.str("urgency") ?: "MEDIUM").uppercase()
            val cycleDays = obj.int("recurrenceCycleDays") ?: obj.int("cycleDays") ?: obj.int("intervalDays")

            tasks += TaskEntity(
                id = id,
                workspace = workspace,
                title = title,
                taskType = mappedType,
                categoryId = categoryId,
                urgency = urgency,
                customFillHex = obj.str("customFillHex"),
                isPinned = obj.bool("isPinned") ?: false,
                scheduledDate = scheduledDate,
                startDate = obj.str("startDate") ?: scheduledDate,
                endDate = obj.str("endDate"),
                timeWindow = obj.str("timeWindow") ?: "Anytime",
                startTime = obj.str("startTime"),
                endTime = obj.str("endTime"),
                deadlineTime = obj.str("deadlineTime") ?: obj.str("dueTime"),
                recurrenceCycleDays = cycleDays,
                isCompleted = obj.bool("isCompleted") ?: obj.bool("completed") ?: false,
                isRolledOver = obj.bool("isRolledOver") ?: false,
                originalDate = obj.str("originalDate") ?: scheduledDate,
                delayReason = obj.str("delayReason"),
                delayCount = obj.int("delayCount") ?: 0,
                sortOrder = obj.int("sortOrder") ?: idx,
                createdAtEpochMs = obj.long("createdAtEpochMs") ?: now,
                updatedAtEpochMs = obj.long("updatedAtEpochMs") ?: now,
                deletedFromDate = obj.str("deletedFromDate")
            )

            obj["subtasks"]?.asArrayOrNull()?.forEachIndexed { sIdx, subEl ->
                val subObj = subEl.asObjectOrNull() ?: return@forEachIndexed
                subtasks += SubtaskEntity(
                    id = subObj.str("id") ?: "sub_${UUID.randomUUID()}",
                    taskId = id,
                    title = subObj.str("title") ?: subObj.str("text") ?: "Subtask",
                    sortOrder = subObj.int("sortOrder") ?: sIdx,
                    isCompleted = subObj.bool("isCompleted") ?: subObj.bool("completed") ?: false
                )
            }
        }

        // Completions (2.0/3.0 boolean map or 4.x object map)
        root["completions"]?.asObjectOrNull()?.forEach { (key, value) ->
            val parts = key.split("::", "|")
            if (parts.size >= 2) {
                val taskId = parts[0]
                val date = parts[1]
                when (value) {
                    is JsonPrimitive -> {
                        completions += TaskCompletionEntity(
                            taskId = taskId,
                            date = date,
                            isCompleted = value.booleanOrNull ?: false,
                            subtaskStatesJson = null,
                            updatedAtEpochMs = now
                        )
                    }
                    is JsonObject -> {
                        completions += TaskCompletionEntity(
                            taskId = taskId,
                            date = date,
                            isCompleted = value.bool("completed") ?: value.bool("isCompleted") ?: false,
                            subtaskStatesJson = value["subtasks"]?.toString(),
                            updatedAtEpochMs = now
                        )
                    }
                    else -> Unit
                }
            }
        }

        // Task Notes
        root["taskNotes"]?.asObjectOrNull()?.forEach { (key, value) ->
            val parts = key.split("::", "|")
            if (parts.size >= 2) {
                val text = value.asPrimitiveContent() ?: ""
                if (text.isNotBlank()) {
                    taskDayNotes += TaskDayNoteEntity(
                        taskId = parts[0],
                        date = parts[1],
                        content = LocalKeystoreCrypto.encrypt(text),
                        updatedAtEpochMs = now
                    )
                }
            }
        }

        // Daily Logs -> Daily Notes
        root["dailyLogs"]?.asObjectOrNull()?.forEach { (key, value) ->
            val text = value.asPrimitiveContent() ?: ""
            if (text.isNotBlank()) {
                val (date, workspace) = when {
                    key.endsWith("::official", ignoreCase = true) ->
                        key.substringBefore("::") to "OFFICIAL"
                    key.endsWith("::personal", ignoreCase = true) ->
                        key.substringBefore("::") to "PERSONAL"
                    else -> key to "PERSONAL"
                }
                dailyNotes += DailyNoteEntity(
                    date = date,
                    workspace = workspace,
                    content = LocalKeystoreCrypto.encrypt(text),
                    updatedAtEpochMs = now
                )
            }
        }

        // Standalone Notes -> Personal Notes
        root["notes"]?.asArrayOrNull()?.forEach { el ->
            val obj = el.asObjectOrNull() ?: return@forEach
            val body = obj.str("body") ?: obj.str("content") ?: obj.str("text") ?: ""
            personalNotes += PersonalNoteEntity(
                id = obj.str("id") ?: "pnote_${UUID.randomUUID()}",
                title = obj.str("title") ?: "",
                body = LocalKeystoreCrypto.encrypt(body),
                checklistJson = obj["checklist"]?.toString() ?: "[]",
                labelsCsv = obj.str("labelsCsv") ?: obj.str("labels") ?: "",
                isPinned = obj.bool("isPinned") ?: obj.bool("pinned") ?: false,
                pinnedCalendarDate = obj.str("pinnedCalendarDate"),
                pinColorHex = obj.str("pinColorHex"),
                createdAtEpochMs = obj.long("createdAtEpochMs") ?: now,
                updatedAtEpochMs = obj.long("updatedAtEpochMs") ?: now
            )
        }

        // Goals
        root["goals"]?.asArrayOrNull()?.forEach { el ->
            val obj = el.asObjectOrNull() ?: return@forEach
            val targetDate = obj.str("targetDate") ?: LocalDate.now().plusDays(14).toString()
            val days = runCatching { ChronoUnit.DAYS.between(LocalDate.now(), LocalDate.parse(targetDate)).toInt() }.getOrDefault(14)
            val tier = obj.str("tier") ?: when {
                days < 7 -> "SHORT_TERM"
                days <= 30 -> "MID_TERM"
                else -> "LONG_TERM"
            }
            goals += GoalEntity(
                id = obj.str("id") ?: "goal_${UUID.randomUUID()}",
                title = obj.str("title") ?: "Untitled Goal",
                notes = obj.str("notes") ?: "",
                categoryId = obj.str("categoryId") ?: "cat_general",
                tier = tier,
                targetDate = targetDate,
                originalTargetDate = obj.str("originalTargetDate") ?: targetDate,
                isCompleted = obj.bool("isCompleted") ?: obj.bool("completed") ?: false,
                isRolledOver = obj.bool("isRolledOver") ?: false,
                delayReason = obj.str("delayReason"),
                delayCount = obj.int("delayCount") ?: 0,
                createdAtEpochMs = obj.long("createdAtEpochMs") ?: now,
                updatedAtEpochMs = obj.long("updatedAtEpochMs") ?: now
            )
        }

        // Addictions -> Detox Habits
        root["addictions"]?.asArrayOrNull()?.forEach { el ->
            val obj = el.asObjectOrNull() ?: return@forEach
            detoxHabits += DetoxHabitEntity(
                id = obj.str("id") ?: "detox_${UUID.randomUUID()}",
                name = obj.str("name") ?: obj.str("title") ?: "Detox Habit",
                regularRule = obj.str("regularRule") ?: "",
                leverageRuleText = obj.str("leverageRuleText") ?: obj.str("leverageRule") ?: "",
                leverageTimeLimitMinutes = obj.int("leverageTimeLimitMinutes"),
                leverageWeekdaysCsv = obj.str("leverageWeekdaysCsv") ?: "",
                leverageDatesCsv = obj.str("leverageDatesCsv") ?: "",
                replacementAction = obj.str("replacementAction") ?: "",
                streakAnchorEpochMs = obj.long("streakAnchorEpochMs") ?: now,
                createdAtEpochMs = obj.long("createdAtEpochMs") ?: now
            )
        }

        // Daily Anchors
        root["dailyAnchors"]?.asArrayOrNull()?.forEachIndexed { idx, el ->
            val obj = el.asObjectOrNull() ?: return@forEachIndexed
            dailyAnchors += DailyAnchorEntity(
                id = obj.str("id") ?: "anchor_${UUID.randomUUID()}",
                logicalDate = obj.str("logicalDate") ?: obj.str("date") ?: LocalDate.now().toString(),
                label = obj.str("label") ?: "Anchor",
                timeText = obj.str("timeText") ?: obj.str("time") ?: "08:00 AM",
                sortOrder = obj.int("sortOrder") ?: idx
            )
        }

        // Unknown top-level keys preservation
        val unknownMap = root.filterKeys { it !in knownTopKeys }
        val unknownJson = if (unknownMap.isEmpty()) "{}" else JsonObject(unknownMap).toString()

        return ImportedBundle(
            schemaVersion = schemaVersion,
            categories = categories,
            tasks = tasks,
            subtasks = subtasks,
            taskCompletions = completions,
            taskDayNotes = taskDayNotes,
            taskHistory = emptyList(),
            dailyNotes = dailyNotes,
            personalNotes = personalNotes,
            goals = goals,
            goalMilestones = emptyList(),
            detoxHabits = detoxHabits,
            detoxLogs = emptyList(),
            dailyAnchors = dailyAnchors,
            legacyMetadata = LegacyMetadataEntity(
                sourceSchemaVersion = schemaVersion,
                rawUnknownFieldsJson = unknownJson,
                importedAtEpochMs = now
            )
        )
    }

    private fun JsonElement.asObjectOrNull(): JsonObject? = this as? JsonObject
    private fun JsonElement.asArrayOrNull(): JsonArray? = this as? JsonArray
    private fun JsonElement.asPrimitiveContent(): String? = (this as? JsonPrimitive)?.contentOrNull
    private fun JsonObject.str(key: String): String? = (this[key] as? JsonPrimitive)?.contentOrNull
    private fun JsonObject.bool(key: String): Boolean? = (this[key] as? JsonPrimitive)?.booleanOrNull
    private fun JsonObject.int(key: String): Int? = (this[key] as? JsonPrimitive)?.intOrNull
    private fun JsonObject.long(key: String): Long? = (this[key] as? JsonPrimitive)?.longOrNull
}
