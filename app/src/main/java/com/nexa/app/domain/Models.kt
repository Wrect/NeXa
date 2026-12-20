package com.nexa.app.domain

import kotlinx.serialization.Serializable

enum class WorkspaceType(val label: String) {
    PERSONAL("Personal"),
    OFFICIAL("Official");

    companion object {
        fun fromString(raw: String?): WorkspaceType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PERSONAL
    }
}

enum class TaskType(val label: String) {
    NORMAL("Normal"),
    DAILY("Daily"),
    FREQUENT("Frequent"),
    OFFICIAL("Official"),
    MULTI_DAY("Multi-Day"),
    MILESTONE("Milestone"),
    UNSCHEDULED("Unscheduled");

    companion object {
        fun fromString(raw: String?): TaskType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: NORMAL
    }
}

enum class UrgencyLevel(val label: String, val sortWeight: Int) {
    LOW("Low", 1),
    MEDIUM("Medium", 2),
    HIGH("High", 3),
    CRITICAL("Critical", 4);

    companion object {
        fun fromString(raw: String?): UrgencyLevel =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: MEDIUM
    }
}

enum class GoalTier(val label: String, val subtitle: String) {
    SHORT_TERM("Short-Term", "< 7 days"),
    MID_TERM("Mid-Term", "7–30 days"),
    LONG_TERM("Long-Term", "> 30 days");

    companion object {
        fun fromString(raw: String?): GoalTier =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: LONG_TERM
    }
}

enum class GoalUrgencyStage(val label: String) {
    COMPLETED("On Track"),
    GREEN("Comfortable"),
    YELLOW("Approaching"),
    ORANGE("Imminent"),
    RED("Critical")
}

enum class DetoxEventType(val label: String) {
    CLEAN("Clean Day"),
    LEVERAGE_OK("Leverage Within Limit"),
    SKIP("Skipped Day"),
    SLIP("Slip"),
    LEVERAGE_BREACH("Leverage Limit Breach");

    companion object {
        fun fromString(raw: String?): DetoxEventType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: CLEAN
    }
}

@Serializable
data class PersonalNoteChecklistItem(
    val id: String,
    val text: String,
    val checked: Boolean = false
)

enum class NoteTimeFilter(val label: String) {
    ALL("All"),
    TODAY("Today"),
    THIS_WEEK("This Week"),
    THIS_MONTH("This Month"),
    CUSTOM("Custom Range")
}

enum class MainNavTab(val label: String) {
    TASKS("Tasks"),
    GOALS("Goals"),
    DETOX("Detox"),
    RECORDS("Records"),
    SETTINGS("Settings")
}
