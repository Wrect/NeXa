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
import com.nexa.app.domain.LogicalDayEngine
import com.nexa.app.domain.TaskType
import com.nexa.app.domain.UrgencyLevel
import com.nexa.app.domain.WorkspaceType
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import java.time.Instant
import java.util.UUID

data class ParsedImportBundle(
    val sourceSchemaVersion: String,
    val categories: List<CategoryEntity>,
    val tasks: List<TaskEntity>,
    val subtasks: List<SubtaskEntity>,
    val completions: List<TaskCompletionEntity>,
    val taskDayNotes: List<TaskDayNoteEntity>,
    val taskHistory: List<TaskHistoryEntity>,
    val dailyNotes: List<DailyNoteEntity>,
    val personalNotes: List<PersonalNoteEntity>,
    val goals: List<GoalEntity>,
    val milestones: List<GoalMilestoneEntity>,
    val detoxHabits: List<DetoxHabitEntity>,
    val detoxLogs: List<DetoxLogEntity>,
    val dailyAnchors: List<DailyAnchorEntity>,
    val legacyMetadata: LegacyMetadataEntity
)

@Serializable
data class NativeBackupDto(
    val schemaVersion: String = "5.0.0-nexa-native",
    val version: String = "5.0.0-nexa-native",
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
    val legacyRawUnknownFieldsJson: String = "{}"
)

@Serializable
data class CategoryDto(val id: String, val name: String, val colorHex: String, val isSystem: Boolean = false)

@Serializable
data class TaskDto(
    val id: String,
    val workspace: String,
    val title: String,
    val taskType: String,
    val categoryId: String,
    val urgency: String,
    val customFillHex: String? = null,
    val isPinned: Boolean = false,
    val scheduledDate: String? = null,
    val startDate: String? = null,
    val endDate: String? = null,
    val timeWindow: String = "Anytime",
    val startTime: String? = null,
    val endTime: String? = null,
    val deadlineTime: String? = null,
    val recurrenceCycleDays: Int = 0,
    val isCompleted: Boolean = false,
    val isRolledOver: Boolean = false,
    val originalDate: String? = null,
    val delayReason: String? = null,
    val delayCount: Int = 0,
    val sortOrder: Int = 0,
    val createdAtEpochMs: Long = 0L,
    val updatedAtEpochMs: Long = 0L,
    val deletedFromDate: String? = null
)

@Serializable
data class SubtaskDto(val id: String, val taskId: String, val title: String, val sortOrder: Int = 0, val isCompleted: Boolean = false)

@Serializable
data class TaskCompletionDto(val taskId: String, val date: String, val isCompleted: Boolean = false, val subtaskStatesJson: String = "{}", val updatedAtEpochMs: Long = 0L)

@Serializable
data class TaskDayNoteDto(val taskId: String, val date: String, val content: String, val updatedAtEpochMs: Long = 0L)

@Serializable
data class TaskHistoryDto(val taskId: String, val timestampEpochMs: Long, val fieldChanged: String, val oldValue: String, val newValue: String)

@Serializable
data class DailyNoteDto(val date: String, val workspace: String, val content: String, val updatedAtEpochMs: Long = 0L)

@Serializable
data class PersonalNoteDto(
    val id: String,
    val title: String = "",
    val body: String = "",
    val checklistJson: String = "[]",
    val labelsCsv: String = "",
    val isPinned: Boolean = false,
    val pinnedCalendarDate: String? = null,
    val pinColorHex: String? = null,
    val createdAtEpochMs: Long = 0L,
    val updatedAtEpochMs: Long = 0L
)

@Serializable
data class GoalDto(
    val id: String,
    val title: String,
    val notes: String = "",
    val categoryId: String = "cat_general",
    val tier: String = "LONG_TERM",
    val targetDate: String,
    val originalTargetDate: String,
    val isCompleted: Boolean = false,
    val isRolledOver: Boolean = false,
    val delayReason: String? = null,
    val delayCount: Int = 0,
    val createdAtEpochMs: Long = 0L,
    val updatedAtEpochMs: Long = 0L
)

@Serializable
data class GoalMilestoneDto(
    val id: String,
    val goalId: String,
    val title: String,
    val targetDate: String,
    val isCompleted: Boolean = false,
    val sortOrder: Int = 0,
    val delayReason: String? = null
)

@Serializable
data class DetoxHabitDto(
    val id: String,
    val name: String,
    val regularRule: String = "",
    val leverageRuleText: String = "",
    val leverageTimeLimitMinutes: Int? = null,
    val leverageWeekdaysCsv: String = "",
    val leverageDatesCsv: String = "",
    val replacementAction: String = "",
    val streakAnchorEpochMs: Long = 0L,
    val createdAtEpochMs: Long = 0L
)

@Serializable
data class DetoxLogDto(
    val habitId: String,
    val logicalDate: String,
    val eventType: String,
    val note: String = "",
    val minutesUsed: Int? = null,
    val badgeAwarded: String? = null,
    val timestampEpochMs: Long = 0L
)

@Serializable
data class DailyAnchorDto(val id: String, val logicalDate: String, val label: String, val timeText: String, val sortOrder: Int = 0)

object NexaJsonCodec {
    val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
        encodeDefaults = true
        isLenient = true
    }

    private val KNOWN_TOP_KEYS = setOf(
        "schemaVersion", "version", "exportedAtEpochMs", "categories", "tasks",
        "taskTemplates", "oneOffTasks", "subtasks", "taskCompletions", "completions",
        "taskDayNotes", "taskNotes", "taskHistory", "dailyNotes", "dailyLogs",
        "personalNotes", "notes", "goals", "goalMilestones", "detoxHabits",
        "addictions", "detoxLogs", "dailyAnchors", "legacyRawUnknownFieldsJson"
    )

    private val CATEGORY_COLOR_POOL = listOf(
        "#59A88C", "#6B96D6", "#818CF8", "#C7A05A", "#9B88C9", "#C96B73", "#5A9AA8"
    )

    fun parseImportJson(rawText: String): Result<ParsedImportBundle> = runCatching {
        val cleaned = rawText.removePrefix("\uFEFF").trim()
        if (cleaned.isEmpty()) error("Selected JSON file is empty.")
        val root = json.parseToJsonElement(cleaned).jsonObject

        val versionStr = root["schemaVersion"]?.jsonPrimitive?.contentOrNull
            ?: root["version"]?.jsonPrimitive?.contentOrNull
            ?: "unknown"

        // Preserve any unrecognized legacy top-level metadata safely (e.g., notifiedToday, webhookConfig, theme)
        val unknownMap = mutableMapOf<String, JsonElement>()
        root.forEach { (k, v) ->
            if (k !in KNOWN_TOP_KEYS) unknownMap[k] = v
        }
        val unknownJson = json.encodeToString(JsonObject.serializer(), JsonObject(unknownMap))

        if (versionStr.startsWith("5.") || root.containsKey("taskCompletions") || root.containsKey("personalNotes")) {
            parseNativeV5(root, versionStr, unknownJson)
        } else {
            parseLegacyV2ToV4(root, versionStr, unknownJson)
        }
    }

    private fun parseNativeV5(root: JsonObject, versionStr: String, unknownJson: String): ParsedImportBundle {
        val dto = json.decodeFromJsonElement(NativeBackupDto.serializer(), root)
        val cats = ensureSystemCategories(dto.categories.map {
            CategoryEntity(it.id, it.name, it.colorHex, it.isSystem)
        })
        return ParsedImportBundle(
            sourceSchemaVersion = versionStr,
            categories = cats,
            tasks = dto.tasks.map {
                TaskEntity(
                    id = it.id, workspace = it.workspace, title = it.title, taskType = it.taskType,
                    categoryId = it.categoryId, urgency = it.urgency, customFillHex = it.customFillHex,
                    isPinned = it.isPinned, scheduledDate = it.scheduledDate, startDate = it.startDate,
                    endDate = it.endDate, timeWindow = it.timeWindow, startTime = it.startTime,
                    endTime = it.endTime, deadlineTime = it.deadlineTime,
                    recurrenceCycleDays = it.recurrenceCycleDays, isCompleted = it.isCompleted,
                    isRolledOver = it.isRolledOver, originalDate = it.originalDate,
                    delayReason = it.delayReason, delayCount = it.delayCount, sortOrder = it.sortOrder,
                    createdAtEpochMs = it.createdAtEpochMs.takeIf { ts -> ts > 0 } ?: System.currentTimeMillis(),
                    updatedAtEpochMs = it.updatedAtEpochMs.takeIf { ts -> ts > 0 } ?: System.currentTimeMillis(),
                    deletedFromDate = it.deletedFromDate
                )
            },
            subtasks = dto.subtasks.map { SubtaskEntity(it.id, it.taskId, it.title, it.sortOrder, it.isCompleted) },
            completions = dto.taskCompletions.map {
                TaskCompletionEntity(it.taskId, it.date, it.isCompleted, it.subtaskStatesJson, it.updatedAtEpochMs)
            },
            taskDayNotes = dto.taskDayNotes.map { TaskDayNoteEntity(it.taskId, it.date, it.content, it.updatedAtEpochMs) },
            taskHistory = dto.taskHistory.map {
                TaskHistoryEntity(0L, it.taskId, it.timestampEpochMs, it.fieldChanged, it.oldValue, it.newValue)
            },
            dailyNotes = dto.dailyNotes.map { DailyNoteEntity(it.date, it.workspace, it.content, it.updatedAtEpochMs) },
            personalNotes = dto.personalNotes.map {
                PersonalNoteEntity(
                    it.id, it.title, it.body, it.checklistJson, it.labelsCsv, it.isPinned,
                    it.pinnedCalendarDate, it.pinColorHex, it.createdAtEpochMs, it.updatedAtEpochMs
                )
            },
            goals = dto.goals.map {
                GoalEntity(
                    it.id, it.title, it.notes, it.categoryId, it.tier, it.targetDate,
                    it.originalTargetDate, it.isCompleted, it.isRolledOver, it.delayReason,
                    it.delayCount, it.createdAtEpochMs, it.updatedAtEpochMs
                )
            },
            milestones = dto.goalMilestones.map {
                GoalMilestoneEntity(it.id, it.goalId, it.title, it.targetDate, it.isCompleted, it.sortOrder, it.delayReason)
            },
            detoxHabits = dto.detoxHabits.map {
                DetoxHabitEntity(
                    it.id, it.name, it.regularRule, it.leverageRuleText, it.leverageTimeLimitMinutes,
                    it.leverageWeekdaysCsv, it.leverageDatesCsv, it.replacementAction,
                    it.streakAnchorEpochMs, it.createdAtEpochMs
                )
            },
            detoxLogs = dto.detoxLogs.map {
                DetoxLogEntity(0L, it.habitId, it.logicalDate, it.eventType, it.note, it.minutesUsed, it.badgeAwarded, it.timestampEpochMs)
            },
            dailyAnchors = dto.dailyAnchors.map {
                DailyAnchorEntity(it.id, it.logicalDate, it.label, it.timeText, it.sortOrder)
            },
            legacyMetadata = LegacyMetadataEntity(
                id = "singleton",
                sourceSchemaVersion = versionStr,
                rawUnknownFieldsJson = if (dto.legacyRawUnknownFieldsJson != "{}") dto.legacyRawUnknownFieldsJson else unknownJson,
                importedAtEpochMs = System.currentTimeMillis()
            )
        )
    }

    private fun parseLegacyV2ToV4(root: JsonObject, versionStr: String, unknownJson: String): ParsedImportBundle {
        val todayStr = LogicalDayEngine.currentLogicalDateStr()
        val nowMs = System.currentTimeMillis()
        val categoryMap = linkedMapOf<String, CategoryEntity>()
        ensureSystemCategories(emptyList()).forEach { categoryMap[it.id] = it }

        fun getOrCreateCategoryId(nameRaw: String?): String {
            val clean = nameRaw?.trim().orEmpty()
            if (clean.isEmpty()) return "cat_general"
            val existing = categoryMap.values.firstOrNull { it.name.equals(clean, ignoreCase = true) }
            if (existing != null) return existing.id
            val id = "cat_" + clean.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')
            val color = CATEGORY_COLOR_POOL[categoryMap.size % CATEGORY_COLOR_POOL.size]
            categoryMap[id] = CategoryEntity(id = id, name = clean, colorHex = color, isSystem = false)
            return id
        }

        val tasks = mutableListOf<TaskEntity>()
        val subtasks = mutableListOf<SubtaskEntity>()
        val completions = mutableListOf<TaskCompletionEntity>()
        val taskDayNotes = mutableListOf<TaskDayNoteEntity>()
        val history = mutableListOf<TaskHistoryEntity>()
        val dailyNotes = mutableListOf<DailyNoteEntity>()
        val personalNotes = mutableListOf<PersonalNoteEntity>()
        val goals = mutableListOf<GoalEntity>()
        val milestones = mutableListOf<GoalMilestoneEntity>()
        val detoxHabits = mutableListOf<DetoxHabitEntity>()
        val detoxLogs = mutableListOf<DetoxLogEntity>()
        val anchors = mutableListOf<DailyAnchorEntity>()

        // 1A. Legacy 2.0.0-fresh / 3.0.0-nexa `tasks` array
        (root["tasks"] as? JsonArray)?.forEachIndexed { idx, el ->
            val obj = el as? JsonObject ?: return@forEachIndexed
            val title = obj["title"]?.jsonPrimitive?.contentOrNull?.trim() ?: return@forEachIndexed
            val id = obj["id"]?.jsonPrimitive?.contentOrNull ?: "imp_t_${idx}_${UUID.randomUUID()}"
            val catId = getOrCreateCategoryId(obj["category"]?.jsonPrimitive?.contentOrNull ?: obj["domain"]?.jsonPrimitive?.contentOrNull)
            val recurring = obj["recurring"]?.jsonPrimitive?.booleanOrNull ?: false
            val freq = obj["frequency"]?.jsonPrimitive?.contentOrNull ?: if (recurring) "daily" else "once"
            val interval = obj["intervalDays"]?.jsonPrimitive?.intOrNull ?: when (freq) {
                "daily" -> 1
                "every_2_days" -> 2
                "every_3_days" -> 3
                "weekly" -> 7
                "biweekly" -> 14
                else -> if (recurring) 1 else 0
            }
            val timeStr = obj["time"]?.jsonPrimitive?.contentOrNull
            val targetDate = obj["targetDate"]?.jsonPrimitive?.contentOrNull
                ?: obj["date"]?.jsonPrimitive?.contentOrNull
            val startDate = obj["startDate"]?.jsonPrimitive?.contentOrNull
                ?: obj["createdDate"]?.jsonPrimitive?.contentOrNull
                ?: targetDate
                ?: "2026-01-01"
            val ws = if (obj["workspace"]?.jsonPrimitive?.contentOrNull.equals("official", true)) {
                WorkspaceType.OFFICIAL.name
            } else WorkspaceType.PERSONAL.name

            val type = when {
                ws == WorkspaceType.OFFICIAL.name -> TaskType.OFFICIAL.name
                freq == "once" -> TaskType.NORMAL.name
                interval == 1 -> TaskType.DAILY.name
                else -> TaskType.FREQUENT.name
            }
            tasks.add(
                TaskEntity(
                    id = id,
                    workspace = ws,
                    title = title,
                    taskType = type,
                    categoryId = catId,
                    urgency = UrgencyLevel.MEDIUM.name,
                    scheduledDate = if (type == TaskType.NORMAL.name || type == TaskType.OFFICIAL.name) (targetDate ?: startDate) else null,
                    startDate = startDate,
                    timeWindow = timeToWindow(timeStr),
                    startTime = timeStr,
                    recurrenceCycleDays = interval,
                    sortOrder = idx,
                    createdAtEpochMs = nowMs,
                    updatedAtEpochMs = nowMs
                )
            )
        }

        // 1B. Legacy v4 `taskTemplates` + `oneOffTasks`
        (root["taskTemplates"] as? JsonArray)?.forEachIndexed { idx, el ->
            val obj = el as? JsonObject ?: return@forEachIndexed
            val id = obj["id"]?.jsonPrimitive?.contentOrNull ?: "imp_tpl_$idx"
            val versions = obj["versions"] as? JsonArray ?: return@forEachIndexed
            val latest = versions.lastOrNull() as? JsonObject ?: return@forEachIndexed
            val title = latest["title"]?.jsonPrimitive?.contentOrNull ?: return@forEachIndexed
            val freqType = latest["freqType"]?.jsonPrimitive?.contentOrNull ?: "daily"
            val cycle = latest["cycleDays"]?.jsonPrimitive?.intOrNull ?: 1
            val type = if (freqType == "daily" || cycle == 1) TaskType.DAILY.name else TaskType.FREQUENT.name
            val catId = getOrCreateCategoryId(latest["domain"]?.jsonPrimitive?.contentOrNull)
            tasks.add(
                TaskEntity(
                    id = id,
                    workspace = WorkspaceType.PERSONAL.name,
                    title = title,
                    taskType = type,
                    categoryId = catId,
                    urgency = UrgencyLevel.MEDIUM.name,
                    startDate = latest["effectiveFrom"]?.jsonPrimitive?.contentOrNull ?: "2026-01-01",
                    timeWindow = latest["timeWindow"]?.jsonPrimitive?.contentOrNull ?: "Anytime",
                    recurrenceCycleDays = if (type == TaskType.DAILY.name) 1 else cycle.coerceAtLeast(2),
                    deletedFromDate = obj["deletedFrom"]?.jsonPrimitive?.contentOrNull,
                    sortOrder = idx
                )
            )
            (latest["subtasks"] as? JsonArray)?.forEachIndexed { sIdx, sEl ->
                val sObj = sEl as? JsonObject ?: return@forEachIndexed
                subtasks.add(
                    SubtaskEntity(
                        id = sObj["id"]?.jsonPrimitive?.contentOrNull ?: "${id}_st_$sIdx",
                        taskId = id,
                        title = sObj["title"]?.jsonPrimitive?.contentOrNull ?: "Subtask",
                        sortOrder = sIdx
                    )
                )
            }
        }

        (root["oneOffTasks"] as? JsonArray)?.forEachIndexed { idx, el ->
            val obj = el as? JsonObject ?: return@forEachIndexed
            val id = obj["id"]?.jsonPrimitive?.contentOrNull ?: "imp_oo_$idx"
            val title = obj["title"]?.jsonPrimitive?.contentOrNull ?: return@forEachIndexed
            val ws = if (obj["workspace"]?.jsonPrimitive?.contentOrNull.equals("official", true)) {
                WorkspaceType.OFFICIAL.name
            } else WorkspaceType.PERSONAL.name
            val catId = getOrCreateCategoryId(obj["domain"]?.jsonPrimitive?.contentOrNull ?: obj["tag"]?.jsonPrimitive?.contentOrNull)
            val delayArr = obj["delayHistory"] as? JsonArray
            val latestDelay = delayArr?.lastOrNull() as? JsonObject
            tasks.add(
                TaskEntity(
                    id = id,
                    workspace = ws,
                    title = title,
                    taskType = if (ws == WorkspaceType.OFFICIAL.name) TaskType.OFFICIAL.name else TaskType.NORMAL.name,
                    categoryId = catId,
                    urgency = UrgencyLevel.MEDIUM.name,
                    scheduledDate = obj["date"]?.jsonPrimitive?.contentOrNull ?: todayStr,
                    timeWindow = obj["timeWindow"]?.jsonPrimitive?.contentOrNull ?: "Anytime",
                    startTime = obj["startTime"]?.jsonPrimitive?.contentOrNull,
                    endTime = obj["endTime"]?.jsonPrimitive?.contentOrNull,
                    deadlineTime = obj["deadline"]?.jsonPrimitive?.contentOrNull,
                    originalDate = latestDelay?.get("fromDate")?.jsonPrimitive?.contentOrNull,
                    delayReason = latestDelay?.get("reason")?.jsonPrimitive?.contentOrNull,
                    delayCount = delayArr?.size ?: 0,
                    sortOrder = idx
                )
            )
            (obj["subtasks"] as? JsonArray)?.forEachIndexed { sIdx, sEl ->
                val sObj = sEl as? JsonObject ?: return@forEachIndexed
                subtasks.add(
                    SubtaskEntity(
                        id = sObj["id"]?.jsonPrimitive?.contentOrNull ?: "${id}_st_$sIdx",
                        taskId = id,
                        title = sObj["title"]?.jsonPrimitive?.contentOrNull ?: "Subtask",
                        sortOrder = sIdx
                    )
                )
            }
        }

        // 2. Completions (both boolean map and v4 object map)
        (root["completions"] as? JsonObject)?.forEach { (dateStr, dayEl) ->
            val dayObj = dayEl as? JsonObject ?: return@forEach
            dayObj.forEach { (taskId, statusEl) ->
                when (statusEl) {
                    is JsonPrimitive -> {
                        val checked = statusEl.booleanOrNull ?: false
                        completions.add(TaskCompletionEntity(taskId, dateStr, checked, "{}", nowMs))
                    }
                    is JsonObject -> {
                        val checked = statusEl["checked"]?.jsonPrimitive?.booleanOrNull ?: false
                        val subMap = statusEl["subtasks"]?.toString() ?: "{}"
                        completions.add(TaskCompletionEntity(taskId, dateStr, checked, subMap, nowMs))
                    }
                    else -> {}
                }
            }
        }

        // 3. Daily Logs -> DailyNoteEntity (Strictly separate from Personal Notes!)
        (root["dailyLogs"] as? JsonObject)?.forEach { (rawKey, valEl) ->
            val text = valEl.jsonPrimitive.contentOrNull ?: return@forEach
            if (text.isBlank()) return@forEach
            val parts = rawKey.split("::")
            val dateStr = parts[0]
            val ws = if (parts.size > 1 && parts[1].equals("official", true)) WorkspaceType.OFFICIAL.name else WorkspaceType.PERSONAL.name
            dailyNotes.add(DailyNoteEntity(dateStr, ws, text, nowMs))
        }

        // 4. Task Day Notes
        (root["taskNotes"] as? JsonObject)?.forEach { (key, valEl) ->
            if (valEl is JsonObject && key.matches(Regex("^\\d{4}-\\d{2}-\\d{2}$"))) {
                valEl.forEach { (tId, noteEl) ->
                    val txt = noteEl.jsonPrimitive.contentOrNull ?: return@forEach
                    if (txt.isNotBlank()) taskDayNotes.add(TaskDayNoteEntity(tId, key, txt, nowMs))
                }
            } else if (valEl is JsonPrimitive) {
                val txt = valEl.contentOrNull ?: return@forEach
                if (txt.isNotBlank()) taskDayNotes.add(TaskDayNoteEntity(key, todayStr, txt, nowMs))
            }
        }

        // 5. Standalone Notes -> PersonalNoteEntity (Completely isolated from Daily Notes)
        (root["notes"] as? JsonArray)?.forEachIndexed { idx, el ->
            val obj = el as? JsonObject ?: return@forEachIndexed
            val id = obj["id"]?.jsonPrimitive?.contentOrNull ?: "imp_pn_$idx"
            val updatedIso = obj["updatedAt"]?.jsonPrimitive?.contentOrNull
            val ts = parseIsoEpoch(updatedIso) ?: nowMs
            personalNotes.add(
                PersonalNoteEntity(
                    id = id,
                    title = obj["title"]?.jsonPrimitive?.contentOrNull ?: "",
                    body = obj["body"]?.jsonPrimitive?.contentOrNull ?: "",
                    labelsCsv = obj["tag"]?.jsonPrimitive?.contentOrNull ?: "",
                    isPinned = obj["pinned"]?.jsonPrimitive?.booleanOrNull ?: false,
                    pinnedCalendarDate = obj["effectiveDate"]?.jsonPrimitive?.contentOrNull,
                    pinColorHex = if (obj["effectiveDate"] != null) "#6B96D6" else null,
                    createdAtEpochMs = ts,
                    updatedAtEpochMs = ts
                )
            )
        }

        // 6. Goals & Milestones
        (root["goals"] as? JsonArray)?.forEachIndexed { idx, el ->
            val obj = el as? JsonObject ?: return@forEachIndexed
            val id = obj["id"]?.jsonPrimitive?.contentOrNull ?: "imp_g_$idx"
            val title = obj["title"]?.jsonPrimitive?.contentOrNull ?: return@forEachIndexed
            val targetDate = obj["targetDate"]?.jsonPrimitive?.contentOrNull ?: todayStr
            val catId = getOrCreateCategoryId(obj["category"]?.jsonPrimitive?.contentOrNull)
            val tier = LogicalDayEngine.classifyGoalTier(targetDate).name
            val done = obj["completed"]?.jsonPrimitive?.booleanOrNull
                ?: ((obj["progress"]?.jsonPrimitive?.intOrNull ?: 0) >= 100)
            goals.add(
                GoalEntity(
                    id = id,
                    title = title,
                    notes = obj["notes"]?.jsonPrimitive?.contentOrNull ?: "",
                    categoryId = catId,
                    tier = tier,
                    targetDate = targetDate,
                    originalTargetDate = targetDate,
                    isCompleted = done,
                    createdAtEpochMs = nowMs,
                    updatedAtEpochMs = nowMs
                )
            )
            (obj["milestones"] as? JsonArray)?.forEachIndexed { mIdx, mEl ->
                val mObj = mEl as? JsonObject ?: return@forEachIndexed
                milestones.add(
                    GoalMilestoneEntity(
                        id = mObj["id"]?.jsonPrimitive?.contentOrNull ?: "${id}_ms_$mIdx",
                        goalId = id,
                        title = mObj["title"]?.jsonPrimitive?.contentOrNull ?: "Milestone",
                        targetDate = mObj["date"]?.jsonPrimitive?.contentOrNull ?: targetDate,
                        isCompleted = mObj["completed"]?.jsonPrimitive?.booleanOrNull ?: false,
                        sortOrder = mIdx
                    )
                )
            }
        }

        // 7. Detox / Addictions
        (root["addictions"] as? JsonArray)?.forEachIndexed { idx, el ->
            val obj = el as? JsonObject ?: return@forEachIndexed
            val id = obj["id"]?.jsonPrimitive?.contentOrNull ?: "imp_detox_$idx"
            val name = obj["name"]?.jsonPrimitive?.contentOrNull ?: return@forEachIndexed
            val startDateStr = obj["startDate"]?.jsonPrimitive?.contentOrNull
            val anchorMs = LogicalDayEngine.parseDate(startDateStr)
                ?.let { LogicalDayEngine.logicalDayStartEpochMs(it) } ?: nowMs
            val cap = obj["leverageCapMinutes"]?.jsonPrimitive?.intOrNull
            val datesCsv = (obj["leverageDates"] as? JsonArray)
                ?.mapNotNull { it.jsonPrimitive.contentOrNull }
                ?.joinToString(",") ?: ""
            val wdCsv = (obj["leverageWeekdays"] as? JsonArray)
                ?.mapNotNull { it.jsonPrimitive.intOrNull }
                ?.map { if (it == 0) 7 else it } // Convert JS Sun=0 to ISO Sun=7
                ?.joinToString(",") ?: ""
            detoxHabits.add(
                DetoxHabitEntity(
                    id = id,
                    name = name,
                    regularRule = obj["regularRule"]?.jsonPrimitive?.contentOrNull ?: "No indulgence on regular days",
                    leverageRuleText = if (cap != null) "Allowed up to $cap minutes on Leverage Days" else "Controlled allowance",
                    leverageTimeLimitMinutes = cap,
                    leverageWeekdaysCsv = wdCsv,
                    leverageDatesCsv = datesCsv,
                    replacementAction = obj["replacement"]?.jsonPrimitive?.contentOrNull ?: "",
                    streakAnchorEpochMs = anchorMs,
                    createdAtEpochMs = anchorMs
                )
            )
            (obj["logs"] as? JsonObject)?.forEach { (dStr, logEl) ->
                val statusStr = when (logEl) {
                    is JsonPrimitive -> logEl.contentOrNull
                    is JsonObject -> logEl["status"]?.jsonPrimitive?.contentOrNull
                    else -> null
                } ?: return@forEach
                val mins = (logEl as? JsonObject)?.get("minutesUsed")?.jsonPrimitive?.intOrNull
                val evType = when (statusStr.lowercase()) {
                    "clean" -> "CLEAN"
                    "leverage" -> "LEVERAGE_OK"
                    "skip" -> "SKIP"
                    "slip" -> "SLIP"
                    "breach" -> "LEVERAGE_BREACH"
                    else -> "CLEAN"
                }
                val ts = LogicalDayEngine.parseDate(dStr)?.let { LogicalDayEngine.logicalDayStartEpochMs(it) } ?: nowMs
                detoxLogs.add(DetoxLogEntity(0L, id, dStr, evType, "", mins, null, ts))
            }
        }

        // 8. Daily Anchors
        (root["dailyAnchors"] as? JsonObject)?.forEach { (dStr, arrEl) ->
            (arrEl as? JsonArray)?.forEachIndexed { idx, aEl ->
                val aObj = aEl as? JsonObject ?: return@forEachIndexed
                anchors.add(
                    DailyAnchorEntity(
                        id = "imp_anc_${dStr}_$idx",
                        logicalDate = dStr,
                        label = aObj["label"]?.jsonPrimitive?.contentOrNull ?: "Anchor",
                        timeText = aObj["time"]?.jsonPrimitive?.contentOrNull ?: "",
                        sortOrder = idx
                    )
                )
            }
        }

        return ParsedImportBundle(
            sourceSchemaVersion = versionStr,
            categories = categoryMap.values.toList(),
            tasks = tasks,
            subtasks = subtasks,
            completions = completions,
            taskDayNotes = taskDayNotes,
            taskHistory = history,
            dailyNotes = dailyNotes,
            personalNotes = personalNotes,
            goals = goals,
            milestones = milestones,
            detoxHabits = detoxHabits,
            detoxLogs = detoxLogs,
            dailyAnchors = anchors,
            legacyMetadata = LegacyMetadataEntity(
                id = "singleton",
                sourceSchemaVersion = versionStr,
                rawUnknownFieldsJson = unknownJson,
                importedAtEpochMs = nowMs
            )
        )
    }

    fun encodeNativeExport(
        categories: List<CategoryEntity>,
        tasks: List<TaskEntity>,
        subtasks: List<SubtaskEntity>,
        completions: List<TaskCompletionEntity>,
        taskDayNotes: List<TaskDayNoteEntity>,
        taskHistory: List<TaskHistoryEntity>,
        dailyNotes: List<DailyNoteEntity>,
        personalNotes: List<PersonalNoteEntity>,
        goals: List<GoalEntity>,
        milestones: List<GoalMilestoneEntity>,
        detoxHabits: List<DetoxHabitEntity>,
        detoxLogs: List<DetoxLogEntity>,
        dailyAnchors: List<DailyAnchorEntity>,
        legacyMeta: LegacyMetadataEntity?
    ): String {
        val dto = NativeBackupDto(
            schemaVersion = "5.0.0-nexa-native",
            version = "5.0.0-nexa-native",
            exportedAtEpochMs = System.currentTimeMillis(),
            categories = categories.map { CategoryDto(it.id, it.name, it.colorHex, it.isSystem) },
            tasks = tasks.map {
                TaskDto(
                    it.id, it.workspace, it.title, it.taskType, it.categoryId, it.urgency,
                    it.customFillHex, it.isPinned, it.scheduledDate, it.startDate, it.endDate,
                    it.timeWindow, it.startTime, it.endTime, it.deadlineTime,
                    it.recurrenceCycleDays, it.isCompleted, it.isRolledOver, it.originalDate,
                    it.delayReason, it.delayCount, it.sortOrder, it.createdAtEpochMs,
                    it.updatedAtEpochMs, it.deletedFromDate
                )
            },
            subtasks = subtasks.map { SubtaskDto(it.id, it.taskId, it.title, it.sortOrder, it.isCompleted) },
            taskCompletions = completions.map { TaskCompletionDto(it.taskId, it.date, it.isCompleted, it.subtaskStatesJson, it.updatedAtEpochMs) },
            taskDayNotes = taskDayNotes.map { TaskDayNoteDto(it.taskId, it.date, it.content, it.updatedAtEpochMs) },
            taskHistory = taskHistory.map { TaskHistoryDto(it.taskId, it.timestampEpochMs, it.fieldChanged, it.oldValue, it.newValue) },
            dailyNotes = dailyNotes.map { DailyNoteDto(it.date, it.workspace, it.content, it.updatedAtEpochMs) },
            personalNotes = personalNotes.map {
                PersonalNoteDto(
                    it.id, it.title, it.body, it.checklistJson, it.labelsCsv, it.isPinned,
                    it.pinnedCalendarDate, it.pinColorHex, it.createdAtEpochMs, it.updatedAtEpochMs
                )
            },
            goals = goals.map {
                GoalDto(
                    it.id, it.title, it.notes, it.categoryId, it.tier, it.targetDate,
                    it.originalTargetDate, it.isCompleted, it.isRolledOver, it.delayReason,
                    it.delayCount, it.createdAtEpochMs, it.updatedAtEpochMs
                )
            },
            goalMilestones = milestones.map { GoalMilestoneDto(it.id, it.goalId, it.title, it.targetDate, it.isCompleted, it.sortOrder, it.delayReason) },
            detoxHabits = detoxHabits.map {
                DetoxHabitDto(
                    it.id, it.name, it.regularRule, it.leverageRuleText, it.leverageTimeLimitMinutes,
                    it.leverageWeekdaysCsv, it.leverageDatesCsv, it.replacementAction,
                    it.streakAnchorEpochMs, it.createdAtEpochMs
                )
            },
            detoxLogs = detoxLogs.map {
                DetoxLogDto(it.habitId, it.logicalDate, it.eventType, it.note, it.minutesUsed, it.badgeAwarded, it.timestampEpochMs)
            },
            dailyAnchors = dailyAnchors.map { DailyAnchorDto(it.id, it.logicalDate, it.label, it.timeText, it.sortOrder) },
            legacyRawUnknownFieldsJson = legacyMeta?.rawUnknownFieldsJson ?: "{}"
        )
        return json.encodeToString(dto)
    }

    fun ensureSystemCategories(existing: List<CategoryEntity>): List<CategoryEntity> {
        val map = linkedMapOf<String, CategoryEntity>()
        map["cat_general"] = CategoryEntity("cat_general", "General", "#7A92EB", isSystem = true)
        map["cat_unscheduled"] = CategoryEntity("cat_unscheduled", "Unscheduled", "#8B95A9", isSystem = true)
        existing.forEach { map[it.id] = it }
        return map.values.toList()
    }

    private fun timeToWindow(timeStr: String?): String {
        val hr = timeStr?.split(":")?.firstOrNull()?.toIntOrNull() ?: return "Anytime"
        return when {
            hr < 12 -> "Morning"
            hr < 18 -> "Afternoon"
            else -> "Evening"
        }
    }

    private fun parseIsoEpoch(iso: String?): Long? = try {
        if (iso.isNullOrBlank()) null else Instant.parse(iso).toEpochMilli()
    } catch (_: Exception) {
        null
    }
}
