package com.nexa.app.domain

import androidx.compose.runtime.Immutable
import com.nexa.app.data.db.CategoryEntity
import com.nexa.app.data.db.DailyAnchorEntity
import com.nexa.app.data.db.DetoxHabitEntity
import com.nexa.app.data.db.DetoxLogEntity
import com.nexa.app.data.db.GoalEntity
import com.nexa.app.data.db.GoalMilestoneEntity
import com.nexa.app.data.db.PersonalNoteEntity
import com.nexa.app.data.db.SubtaskEntity
import com.nexa.app.data.db.TaskEntity
import java.time.LocalDate
import kotlinx.serialization.Serializable

enum class Workspace(val label: String) {
    PERSONAL("Personal"),
    OFFICIAL("Official")
}

enum class TaskType(val label: String) {
    NORMAL("Normal"),
    DAILY("Daily"),
    FREQUENT("Frequent"),
    OFFICIAL("Official"),
    MULTI_DAY("Multi-Day"),
    MILESTONE("Milestone"),
    UNSCHEDULED("Unscheduled")
}

enum class Urgency(val label: String, val rank: Int) {
    LOW("Low", 1),
    MEDIUM("Medium", 2),
    HIGH("High", 3),
    CRITICAL("Critical", 4)
}

enum class GoalTier(val label: String) {
    SHORT_TERM("Short-Term (<7d)"),
    MID_TERM("Mid-Term (7-30d)"),
    LONG_TERM("Long-Term (>30d)")
}

enum class GoalUrgencyStage {
    COMPLETED,
    GREEN,
    YELLOW,
    ORANGE,
    RED
}

enum class MainTab(val label: String) {
    TASKS("Tasks"),
    GOALS("Goals"),
    DETOX("Detox"),
    RECORDS("Records"),
    SETTINGS("Settings"),
    PERSONAL_NOTES("Personal Notes")
}

@Serializable
data class PersonalNoteChecklistItem(
    val id: String,
    val text: String,
    val isChecked: Boolean = false
)

@Immutable
data class TaskUiModel(
    val entity: TaskEntity,
    val category: CategoryEntity?,
    val subtasks: List<SubtaskEntity>,
    val isCompletedOnDate: Boolean,
    val isPartiallyCompleted: Boolean,
    val completedSubtasksCount: Int,
    val dayNote: String,
    val multiDayIndex: Int? = null,
    val multiDayTotal: Int? = null
)

@Immutable
data class GoalUiModel(
    val entity: GoalEntity,
    val category: CategoryEntity?,
    val milestones: List<GoalMilestoneEntity>,
    val tier: GoalTier,
    val urgencyStage: GoalUrgencyStage,
    val daysRemaining: Long
)

@Immutable
data class DetoxBadgeInfo(
    val key: String,
    val title: String,
    val drawableName: String,
    val isPositive: Boolean,
    val milestoneDays: Int? = null
)

@Immutable
data class DetoxHabitUiModel(
    val entity: DetoxHabitEntity,
    val logs: List<DetoxLogEntity>,
    val cleanDays: Long,
    val cleanHoursRemainder: Long,
    val totalClean: Int,
    val totalSkips: Int,
    val totalSlips: Int,
    val totalBreaches: Int,
    val earnedPositiveBadges: List<DetoxBadgeInfo>,
    val negativeBadges: List<DetoxBadgeInfo>,
    val isLeverageDayToday: Boolean
)

@Immutable
data class PersonalNoteUiModel(
    val entity: PersonalNoteEntity,
    val decryptedBody: String,
    val checklist: List<PersonalNoteChecklistItem>,
    val labels: List<String>
)

@Immutable
data class CalendarDayVisuals(
    val date: LocalDate,
    val pinnedNotesCount: Int = 0,
    val pinnedNoteColorHex: String? = null,
    val hasRolledOver: Boolean = false,
    val hasDelayed: Boolean = false,
    val highestGoalUrgency: GoalUrgencyStage? = null,
    val isLeverageDay: Boolean = false,
    val hasFrequentUnder7Days: Boolean = false,
    val taskDotColorsHex: List<String> = emptyList(),
    val customTaskTintHex: String? = null
)

data class TaskFilterState(
    val statusFilter: String = "ALL", // ALL | PENDING | DONE | ROLLED | PINNED
    val bothWorkspaces: Boolean = false,
    val allDates: Boolean = false,
    val typeFilter: String? = null,
    val urgencyFilter: String? = null,
    val categoryIdFilter: String? = null
) {
    val isActive: Boolean
        get() = statusFilter != "ALL" || bothWorkspaces || allDates ||
            typeFilter != null || urgencyFilter != null || categoryIdFilter != null
}

data class GoalFilterState(
    val tierFilter: GoalTier? = null,
    val statusFilter: String = "ALL", // ALL | ACTIVE | DONE | ROLLED
    val categoryIdFilter: String? = null
) {
    val isActive: Boolean
        get() = tierFilter != null || statusFilter != "ALL" || categoryIdFilter != null
}

data class PersonalNotesFilterState(
    val period: String = "ALL", // ALL | TODAY | WEEK | MONTH | CUSTOM
    val customStartDate: String? = null,
    val customEndDate: String? = null,
    val calendarPinnedOnly: Boolean = false,
    val labelFilter: String? = null,
    val searchQuery: String = ""
) {
    val isActive: Boolean
        get() = period != "ALL" || calendarPinnedOnly || labelFilter != null || searchQuery.isNotBlank()
}
