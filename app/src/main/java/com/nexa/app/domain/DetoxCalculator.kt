package com.nexa.app.domain

import com.nexa.app.R
import com.nexa.app.data.db.DetoxHabitEntity
import com.nexa.app.data.db.DetoxLogEntity
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

data class BadgeSpec(
    val key: String,
    val label: String,
    val milestoneDays: Int?,
    val isPositive: Boolean,
    val drawableRes: Int
)

data class DetoxStats(
    val streakDays: Int,
    val streakExtraHours: Int,
    val totalCleanDays: Int,
    val skipCount: Int,
    val slipCount: Int,
    val breachCount: Int,
    val unlockedPositiveBadges: List<BadgeSpec>,
    val nextMilestoneDays: Int?,
    val negativeBadgeEvents: List<Pair<DetoxLogEntity, BadgeSpec>>
)

object DetoxCalculator {
    val POSITIVE_MILESTONES: List<BadgeSpec> = listOf(
        BadgeSpec("badge_pos_01d", "Day 1", 1, true, R.drawable.badge_pos_01d),
        BadgeSpec("badge_pos_03d", "Day 3", 3, true, R.drawable.badge_pos_03d),
        BadgeSpec("badge_pos_05d", "Day 5", 5, true, R.drawable.badge_pos_05d),
        BadgeSpec("badge_pos_07d", "Day 7", 7, true, R.drawable.badge_pos_07d),
        BadgeSpec("badge_pos_10d", "Day 10", 10, true, R.drawable.badge_pos_10d),
        BadgeSpec("badge_pos_12d", "Day 12", 12, true, R.drawable.badge_pos_12d),
        BadgeSpec("badge_pos_15d", "Day 15", 15, true, R.drawable.badge_pos_15d),
        BadgeSpec("badge_pos_20d", "Day 20", 20, true, R.drawable.badge_pos_20d),
        BadgeSpec("badge_pos_30d", "Day 30", 30, true, R.drawable.badge_pos_30d),
        BadgeSpec("badge_pos_45d", "Day 45", 45, true, R.drawable.badge_pos_45d),
        BadgeSpec("badge_pos_60d", "Day 60", 60, true, R.drawable.badge_pos_60d),
        BadgeSpec("badge_pos_75d", "Day 75", 75, true, R.drawable.badge_pos_75d),
        BadgeSpec("badge_pos_90d", "Day 90", 90, true, R.drawable.badge_pos_90d),
    )

    val BADGE_NEG_SKIP = BadgeSpec("badge_neg_skip", "Skipped Day", null, false, R.drawable.badge_neg_skip)
    val BADGE_NEG_SLIP = BadgeSpec("badge_neg_slip", "Slip", null, false, R.drawable.badge_neg_slip)
    val BADGE_NEG_BREACH = BadgeSpec("badge_neg_breach", "Leverage Breach", null, false, R.drawable.badge_neg_breach)

    fun negativeBadgeFor(eventType: DetoxEventType): BadgeSpec? = when (eventType) {
        DetoxEventType.SKIP -> BADGE_NEG_SKIP
        DetoxEventType.SLIP -> BADGE_NEG_SLIP
        DetoxEventType.LEVERAGE_BREACH -> BADGE_NEG_BREACH
        else -> null
    }

    fun isLeverageDay(habit: DetoxHabitEntity, date: LocalDate): Boolean {
        val dateStr = LogicalDayEngine.formatDate(date)
        val explicitDates = habit.leverageDatesCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        if (explicitDates.contains(dateStr)) return true
        val dowIso = date.dayOfWeek.value // 1=Mon..7=Sun
        val weekdays = habit.leverageWeekdaysCsv.split(",").mapNotNull { it.trim().toIntOrNull() }
        return weekdays.contains(dowIso)
    }

    fun calculateStats(
        habit: DetoxHabitEntity,
        logs: List<DetoxLogEntity>,
        now: LocalDateTime = LocalDateTime.now()
    ): DetoxStats {
        val nowInstant = now.atZone(ZoneId.systemDefault()).toInstant()
        val resetEvents = logs.filter {
            val type = DetoxEventType.fromString(it.eventType)
            type == DetoxEventType.SKIP || type == DetoxEventType.SLIP || type == DetoxEventType.LEVERAGE_BREACH
        }.sortedByDescending { it.timestampEpochMs }

        val effectiveAnchorMs = maxOf(
            habit.streakAnchorEpochMs,
            resetEvents.firstOrNull()?.timestampEpochMs ?: 0L
        )
        val elapsedHoursTotal = if (effectiveAnchorMs <= 0L) 0L else {
            val anchorInstant = Instant.ofEpochMilli(effectiveAnchorMs)
            Duration.between(anchorInstant, nowInstant).toHours().coerceAtLeast(0L)
        }
        val streakDays = (elapsedHoursTotal / 24L).toInt()
        val extraHours = (elapsedHoursTotal % 24L).toInt()

        val cleanDates = logs
            .filter {
                val t = DetoxEventType.fromString(it.eventType)
                t == DetoxEventType.CLEAN || t == DetoxEventType.LEVERAGE_OK
            }
            .map { it.logicalDate }
            .toSet()

        val skipCount = logs.count { DetoxEventType.fromString(it.eventType) == DetoxEventType.SKIP }
        val slipCount = logs.count { DetoxEventType.fromString(it.eventType) == DetoxEventType.SLIP }
        val breachCount = logs.count { DetoxEventType.fromString(it.eventType) == DetoxEventType.LEVERAGE_BREACH }

        // Active positive badges reset completely whenever streak resets (e.g., leverage breach/skip/slip)
        val unlocked = POSITIVE_MILESTONES.filter { (it.milestoneDays ?: Int.MAX_VALUE) <= streakDays }
        val nextMilestone = POSITIVE_MILESTONES.firstOrNull { (it.milestoneDays ?: 0) > streakDays }?.milestoneDays

        val negEvents = resetEvents.mapNotNull { log ->
            val spec = negativeBadgeFor(DetoxEventType.fromString(log.eventType))
            if (spec != null) log to spec else null
        }

        return DetoxStats(
            streakDays = streakDays,
            streakExtraHours = extraHours,
            totalCleanDays = maxOf(cleanDates.size, streakDays),
            skipCount = skipCount,
            slipCount = slipCount,
            breachCount = breachCount,
            unlockedPositiveBadges = unlocked,
            nextMilestoneDays = nextMilestone,
            negativeBadgeEvents = negEvents
        )
    }
}
