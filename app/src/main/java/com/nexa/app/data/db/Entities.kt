package com.nexa.app.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey val id: String,
    val name: String,
    val colorHex: String,
    val isSystem: Boolean = false
)

@Entity(
    tableName = "tasks",
    indices = [
        Index(value = ["workspace"]),
        Index(value = ["scheduledDate"]),
        Index(value = ["taskType"])
    ]
)
data class TaskEntity(
    @PrimaryKey val id: String,
    val workspace: String, // PERSONAL | OFFICIAL
    val title: String,
    val taskType: String, // NORMAL | DAILY | FREQUENT | OFFICIAL | MULTI_DAY | MILESTONE | UNSCHEDULED
    val categoryId: String,
    val urgency: String, // LOW | MEDIUM | HIGH | CRITICAL
    val customFillHex: String? = null,
    val isPinned: Boolean = false,
    val scheduledDate: String? = null, // YYYY-MM-DD (null for UNSCHEDULED)
    val startDate: String? = null,     // YYYY-MM-DD (MULTI_DAY or recurrence anchor)
    val endDate: String? = null,       // YYYY-MM-DD (MULTI_DAY end)
    val timeWindow: String = "Anytime", // Anytime | Morning | Afternoon | Evening
    val startTime: String? = null,     // HH:mm (optional Official / timed)
    val endTime: String? = null,
    val deadlineTime: String? = null,
    val recurrenceCycleDays: Int = 0,  // 1=Daily, 2..6=Frequent, 0=none
    val isCompleted: Boolean = false,  // Single shared checkbox for MULTI_DAY, NORMAL, OFFICIAL, UNSCHEDULED
    val isRolledOver: Boolean = false,
    val originalDate: String? = null,
    val delayReason: String? = null,
    val delayCount: Int = 0,
    val sortOrder: Int = 0,
    val createdAtEpochMs: Long = System.currentTimeMillis(),
    val updatedAtEpochMs: Long = System.currentTimeMillis(),
    val deletedFromDate: String? = null
)

@Entity(
    tableName = "subtasks",
    indices = [Index(value = ["taskId"])]
)
data class SubtaskEntity(
    @PrimaryKey val id: String,
    val taskId: String,
    val title: String,
    val sortOrder: Int = 0,
    val isCompleted: Boolean = false
)

@Entity(
    tableName = "task_completions",
    primaryKeys = ["taskId", "date"]
)
data class TaskCompletionEntity(
    val taskId: String,
    val date: String, // YYYY-MM-DD
    val isCompleted: Boolean = false,
    val subtaskStatesJson: String = "{}",
    val updatedAtEpochMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "task_day_notes",
    primaryKeys = ["taskId", "date"]
)
data class TaskDayNoteEntity(
    val taskId: String,
    val date: String, // YYYY-MM-DD (stored strictly for that day only)
    val content: String,
    val updatedAtEpochMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "task_history",
    indices = [Index(value = ["taskId"])]
)
data class TaskHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val taskId: String,
    val timestampEpochMs: Long = System.currentTimeMillis(),
    val fieldChanged: String,
    val oldValue: String,
    val newValue: String
)

@Entity(
    tableName = "daily_notes",
    primaryKeys = ["date", "workspace"]
)
data class DailyNoteEntity(
    val date: String, // YYYY-MM-DD
    val workspace: String, // PERSONAL | OFFICIAL
    val content: String,
    val updatedAtEpochMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "personal_notes",
    indices = [Index(value = ["pinnedCalendarDate"])]
)
data class PersonalNoteEntity(
    @PrimaryKey val id: String,
    val title: String = "",
    val body: String = "",
    val checklistJson: String = "[]",
    val labelsCsv: String = "",
    val isPinned: Boolean = false,
    val pinnedCalendarDate: String? = null,
    val pinColorHex: String? = null,
    val createdAtEpochMs: Long = System.currentTimeMillis(),
    val updatedAtEpochMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "goals")
data class GoalEntity(
    @PrimaryKey val id: String,
    val title: String,
    val notes: String = "",
    val categoryId: String = "cat_general",
    val tier: String = "LONG_TERM", // SHORT_TERM | MID_TERM | LONG_TERM
    val targetDate: String, // YYYY-MM-DD
    val originalTargetDate: String,
    val isCompleted: Boolean = false,
    val isRolledOver: Boolean = false,
    val delayReason: String? = null,
    val delayCount: Int = 0,
    val createdAtEpochMs: Long = System.currentTimeMillis(),
    val updatedAtEpochMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "goal_milestones",
    indices = [Index(value = ["goalId"])]
)
data class GoalMilestoneEntity(
    @PrimaryKey val id: String,
    val goalId: String,
    val title: String,
    val targetDate: String,
    val isCompleted: Boolean = false,
    val sortOrder: Int = 0,
    val delayReason: String? = null
)

@Entity(tableName = "detox_habits")
data class DetoxHabitEntity(
    @PrimaryKey val id: String,
    val name: String,
    val regularRule: String = "Abstinence on regular days",
    val leverageRuleText: String = "",
    val leverageTimeLimitMinutes: Int? = null, // Optional & removable
    val leverageWeekdaysCsv: String = "", // ISO 1..7 comma-separated
    val leverageDatesCsv: String = "",    // YYYY-MM-DD comma-separated
    val replacementAction: String = "",
    val streakAnchorEpochMs: Long = System.currentTimeMillis(),
    val createdAtEpochMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "detox_logs",
    indices = [Index(value = ["habitId"]), Index(value = ["logicalDate"])]
)
data class DetoxLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val habitId: String,
    val logicalDate: String,
    val eventType: String, // CLEAN | LEVERAGE_OK | SKIP | SLIP | LEVERAGE_BREACH
    val note: String = "",
    val minutesUsed: Int? = null,
    val badgeAwarded: String? = null,
    val timestampEpochMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "daily_anchors",
    indices = [Index(value = ["logicalDate"])]
)
data class DailyAnchorEntity(
    @PrimaryKey val id: String,
    val logicalDate: String,
    val label: String,
    val timeText: String,
    val sortOrder: Int = 0
)

@Entity(tableName = "legacy_metadata")
data class LegacyMetadataEntity(
    @PrimaryKey val id: String = "singleton",
    val sourceSchemaVersion: String = "3.0.0-native",
    val rawUnknownFieldsJson: String = "{}",
    val importedAtEpochMs: Long = System.currentTimeMillis()
)
