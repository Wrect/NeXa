package com.nexa.app.domain

import com.nexa.app.data.db.TaskEntity
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

object LogicalDayEngine {

    fun currentLogicalDate(now: LocalDateTime = LocalDateTime.now()): LocalDate =
        now.minusHours(8).toLocalDate()

    fun isPastReadOnly(date: LocalDate, activeLogicalDate: LocalDate = currentLogicalDate()): Boolean =
        date.isBefore(activeLogicalDate)

    fun parseDateOrNull(raw: String?): LocalDate? =
        if (raw.isNullOrBlank()) null else runCatching { LocalDate.parse(raw) }.getOrNull()

    fun shouldTaskAppearOnDate(task: TaskEntity, date: LocalDate): Boolean {
        val deletedFrom = parseDateOrNull(task.deletedFromDate)
        if (deletedFrom != null && !date.isBefore(deletedFrom)) {
            return false
        }

        return when (task.taskType) {
            "UNSCHEDULED" -> false
            "MULTI_DAY" -> {
                val start = parseDateOrNull(task.startDate) ?: parseDateOrNull(task.scheduledDate) ?: return false
                val end = parseDateOrNull(task.endDate) ?: start
                !date.isBefore(start) && !date.isAfter(end)
            }
            "DAILY" -> {
                val start = parseDateOrNull(task.scheduledDate) ?: parseDateOrNull(task.startDate)
                start == null || !date.isBefore(start)
            }
            "FREQUENT" -> {
                val scheduled = parseDateOrNull(task.scheduledDate)
                if (task.isRolledOver && scheduled == date) return true
                val anchor = parseDateOrNull(task.originalDate) ?: scheduled ?: parseDateOrNull(task.startDate) ?: return false
                val cycle = (task.recurrenceCycleDays ?: 2).coerceAtLeast(1)
                if (date.isBefore(anchor)) return false
                val diff = ChronoUnit.DAYS.between(anchor, date)
                diff % cycle == 0L
            }
            else -> {
                parseDateOrNull(task.scheduledDate) == date
            }
        }
    }

    fun multiDayProgress(task: TaskEntity, date: LocalDate): Pair<Int, Int>? {
        if (task.taskType != "MULTI_DAY") return null
        val start = parseDateOrNull(task.startDate) ?: parseDateOrNull(task.scheduledDate) ?: return null
        val end = parseDateOrNull(task.endDate) ?: start
        if (date.isBefore(start) || date.isAfter(end)) return null
        val total = (ChronoUnit.DAYS.between(start, end).toInt() + 1).coerceAtLeast(1)
        val current = (ChronoUnit.DAYS.between(start, date).toInt() + 1).coerceIn(1, total)
        return current to total
    }

    fun goalTierFor(targetDate: LocalDate, today: LocalDate = currentLogicalDate()): GoalTier {
        val days = ChronoUnit.DAYS.between(today, targetDate)
        return when {
            days < 7 -> GoalTier.SHORT_TERM
            days <= 30 -> GoalTier.MID_TERM
            else -> GoalTier.LONG_TERM
        }
    }

    fun goalUrgencyStage(
        targetDate: LocalDate,
        isCompleted: Boolean,
        today: LocalDate = currentLogicalDate()
    ): GoalUrgencyStage {
        if (isCompleted) return GoalUrgencyStage.COMPLETED
        val days = ChronoUnit.DAYS.between(today, targetDate)
        return when {
            days <= 0 -> GoalUrgencyStage.RED
            days in 1..3 -> GoalUrgencyStage.ORANGE
            days in 4..7 -> GoalUrgencyStage.YELLOW
            else -> GoalUrgencyStage.GREEN
        }
    }
}
