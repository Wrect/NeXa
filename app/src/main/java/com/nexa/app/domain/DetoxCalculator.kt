package com.nexa.app.domain

import com.nexa.app.data.db.DetoxHabitEntity
import com.nexa.app.data.db.DetoxLogEntity
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

object DetoxCalculator {

    val positiveMilestones: List<DetoxBadgeInfo> = listOf(
        DetoxBadgeInfo("pos_01d", "1 Day Clean", "badge_pos_01d", true, 1),
        DetoxBadgeInfo("pos_03d", "3 Days Clean", "badge_pos_03d", true, 3),
        DetoxBadgeInfo("pos_05d", "5 Days Clean", "badge_pos_05d", true, 5),
        DetoxBadgeInfo("pos_07d", "7 Days Clean", "badge_pos_07d", true, 7),
        DetoxBadgeInfo("pos_10d", "10 Days Clean", "badge_pos_10d", true, 10),
        DetoxBadgeInfo("pos_12d", "12 Days Clean", "badge_pos_12d", true, 12),
        DetoxBadgeInfo("pos_15d", "15 Days Clean", "badge_pos_15d", true, 15),
        DetoxBadgeInfo("pos_20d", "20 Days Clean", "badge_pos_20d", true, 20),
        DetoxBadgeInfo("pos_30d", "30 Days Clean", "badge_pos_30d", true, 30),
        DetoxBadgeInfo("pos_45d", "45 Days Clean", "badge_pos_45d", true, 45),
        DetoxBadgeInfo("pos_60d", "60 Days Clean", "badge_pos_60d", true, 60),
        DetoxBadgeInfo("pos_75d", "75 Days Clean", "badge_pos_75d", true, 75),
        DetoxBadgeInfo("pos_90d", "90 Days Clean", "badge_pos_90d", true, 90)
    )

    val negativeSkip = DetoxBadgeInfo("neg_skip", "Skip a Day", "badge_neg_skip", false)
    val negativeSlip = DetoxBadgeInfo("neg_slip", "Slip", "badge_neg_slip", false)
    val negativeBreach = DetoxBadgeInfo("neg_breach", "Leverage Breach", "badge_neg_breach", false)

    fun isLeverageDay(habit: DetoxHabitEntity, date: LocalDate): Boolean {
        val weekday = date.dayOfWeek.value.toString()
        val weekdays = habit.leverageWeekdaysCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        if (weekday in weekdays) return true
        val dates = habit.leverageDatesCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        return date.toString() in dates
    }

    fun computeUiModel(
        habit: DetoxHabitEntity,
        allLogs: List<DetoxLogEntity>,
        activeLogicalDate: LocalDate = LogicalDayEngine.currentLogicalDate(),
        nowEpochMs: Long = System.currentTimeMillis()
    ): DetoxHabitUiModel {
        val habitLogs = allLogs.filter { it.habitId == habit.id }.sortedByDescending { it.timestampEpochMs }
        val anchorEpoch = habit.streakAnchorEpochMs.coerceAtMost(nowEpochMs)
        val anchorLogicalDate = Instant.ofEpochMilli(anchorEpoch)
            .atZone(ZoneId.systemDefault())
            .toLocalDateTime()
            .let { LogicalDayEngine.currentLogicalDate(it) }

        val elapsedHours = ((nowEpochMs - anchorEpoch).coerceAtLeast(0L)) / (1000L * 60L * 60L)
        val logicalDays = ChronoUnit.DAYS.between(anchorLogicalDate, activeLogicalDate).coerceAtLeast(0L)
        val cleanDays = maxOf(logicalDays, elapsedHours / 24L)
        val cleanHoursRemainder = elapsedHours % 24L

        val earnedPositive = positiveMilestones.filter { (it.milestoneDays ?: Int.MAX_VALUE) <= cleanDays }

        // Negative badges earned since or including resets
        val negBadges = habitLogs.mapNotNull { log ->
            when (log.eventType) {
                "SKIP" -> negativeSkip
                "SLIP" -> negativeSlip
                "LEVERAGE_BREACH" -> negativeBreach
                else -> null
            }
        }.distinctBy { it.key }

        return DetoxHabitUiModel(
            entity = habit,
            logs = habitLogs,
            cleanDays = cleanDays,
            cleanHoursRemainder = cleanHoursRemainder,
            totalClean = habitLogs.count { it.eventType == "CLEAN" || it.eventType == "LEVERAGE_OK" },
            totalSkips = habitLogs.count { it.eventType == "SKIP" },
            totalSlips = habitLogs.count { it.eventType == "SLIP" },
            totalBreaches = habitLogs.count { it.eventType == "LEVERAGE_BREACH" },
            earnedPositiveBadges = earnedPositive,
            negativeBadges = negBadges,
            isLeverageDayToday = isLeverageDay(habit, activeLogicalDate)
        )
    }
}
