package com.nexa.app.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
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
        Index("workspace"),
        Index("scheduledDate"),
        Index("categoryId"),
        Index("taskType")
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
    val scheduledDate: String? = null,
    val startDate: String? = null,
    val endDate: String? = null,
    val timeWindow: String = "Anytime", // Anytime | Morning | Afternoon | Evening
    val startTime: String? = null,
    val endTime: String? = null,
    val deadlineTime: String? = null,
    val recurrenceCycleDays: Int? = null,
    val isCompleted: Boolean = false,
    val isRolledOver: Boolean = false,
    val originalDate: String? = null,
    val delayReason: String? = null,
    val delayCount: Int = 0,
    val sortOrder: Int = 0,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long,
    val deletedFromDate: String? = null
)

@Entity(
    tableName = "subtasks",
    foreignKeys = [
        ForeignKey(
            entity = TaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("taskId")]
)
data class SubtaskEntity(
    @PrimaryKey val id: String,
    val taskId: String,
    val title: String,
    val sortOrder: Int,
    val isCompleted: Boolean = false
)

@Entity(
    tableName = "task_completions",
    primaryKeys = ["taskId", "date"],
    foreignKeys = [
        ForeignKey(
            entity = TaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class TaskCompletionEntity(
    val taskId: String,
    val date: String,
    val isCompleted: Boolean = false,
    val subtaskStatesJson: String? = null,
    val updatedAtEpochMs: Long
)

@Entity(
    tableName = "task_day_notes",
    primaryKeys = ["taskId", "date"],
    foreignKeys = [
        ForeignKey(
            entity = TaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class TaskDayNoteEntity(
    val taskId: String,
    val date: String,
    val content: String, // Keystore-encrypted
    val updatedAtEpochMs: Long
)

@Entity(
    tableName = "task_history",
    foreignKeys = [
        ForeignKey(
            entity = TaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("taskId"), Index("timestampEpochMs")]
)
data class TaskHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val taskId: String,
    val timestampEpochMs: Long,
    val fieldChanged: String,
    val oldValue: String?,
    val newValue: String?
)

@Entity(
    tableName = "daily_notes",
    primaryKeys = ["date", "workspace"]
)
data class DailyNoteEntity(
    val date: String,
    val workspace: String, // PERSONAL | OFFICIAL
    val content: String, // Keystore-encrypted
    val updatedAtEpochMs: Long
)

@Entity(
    tableName = "personal_notes",
    indices = [Index("isPinned"), Index("pinnedCalendarDate"), Index("updatedAtEpochMs")]
)
data class PersonalNoteEntity(
    @PrimaryKey val id: String,
    val title: String = "",
    val body: String = "", // Keystore-encrypted
    val checklistJson: String = "[]",
    val labelsCsv: String = "",
    val isPinned: Boolean = false,
    val pinnedCalendarDate: String? = null,
    val pinColorHex: String? = null,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long
)

@Entity(
    tableName = "goals",
    indices = [Index("tier"), Index("targetDate")]
)
data class GoalEntity(
    @PrimaryKey val id: String,
    val title: String,
    val notes: String = "",
    val categoryId: String = "cat_general",
    val tier: String, // SHORT_TERM | MID_TERM | LONG_TERM
    val targetDate: String,
    val originalTargetDate: String,
    val isCompleted: Boolean = false,
    val isRolledOver: Boolean = false,
    val delayReason: String? = null,
    val delayCount: Int = 0,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long
)

@Entity(
    tableName = "goal_milestones",
    foreignKeys = [
        ForeignKey(
            entity = GoalEntity::class,
            parentColumns = ["id"],
            childColumns = ["goalId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("goalId")]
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
    val regularRule: String = "",
    val leverageRuleText: String = "",
    val leverageTimeLimitMinutes: Int? = null,
    val leverageWeekdaysCsv: String = "",
    val leverageDatesCsv: String = "",
    val replacementAction: String = "",
    val streakAnchorEpochMs: Long,
    val createdAtEpochMs: Long
)

@Entity(
    tableName = "detox_logs",
    foreignKeys = [
        ForeignKey(
            entity = DetoxHabitEntity::class,
            parentColumns = ["id"],
            childColumns = ["habitId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("habitId"), Index("logicalDate")]
)
data class DetoxLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val habitId: String,
    val logicalDate: String,
    val eventType: String, // CLEAN | LEVERAGE_OK | SKIP | SLIP | LEVERAGE_BREACH
    val note: String = "",
    val minutesUsed: Int? = null,
    val badgeAwarded: String? = null,
    val timestampEpochMs: Long
)

@Entity(
    tableName = "daily_anchors",
    indices = [Index("logicalDate")]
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
    val sourceSchemaVersion: String,
    val rawUnknownFieldsJson: String,
    val importedAtEpochMs: Long
)
