package com.nexa.app.domain

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

object LogicalDayEngine {
    const val CUTOFF_HOUR = 8
    val ISO_DATE: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    fun currentLogicalDate(now: LocalDateTime = LocalDateTime.now()): LocalDate =
        now.minusHours(CUTOFF_HOUR.toLong()).toLocalDate()

    fun currentLogicalDateStr(now: LocalDateTime = LocalDateTime.now()): String =
        currentLogicalDate(now).format(ISO_DATE)

    fun parseDate(dateStr: String?): LocalDate? = try {
        if (dateStr.isNullOrBlank()) null else LocalDate.parse(dateStr.trim(), ISO_DATE)
    } catch (_: Exception) {
        null
    }

    fun formatDate(date: LocalDate): String = date.format(ISO_DATE)

    fun isPastLogicalDay(date: LocalDate, now: LocalDateTime = LocalDateTime.now()): Boolean =
        date.isBefore(currentLogicalDate(now))

    fun isPastLogicalDay(dateStr: String, now: LocalDateTime = LocalDateTime.now()): Boolean {
        val parsed = parseDate(dateStr) ?: return false
        return isPastLogicalDay(parsed, now)
    }

    fun daysBetween(startDate: LocalDate, endDate: LocalDate): Long =
        ChronoUnit.DAYS.between(startDate, endDate)

    fun logicalDayStartEpochMs(date: LocalDate): Long =
        date.atTime(LocalTime.of(CUTOFF_HOUR, 0))
            .atZone(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()

    fun classifyGoalTier(targetDateStr: String, referenceDate: LocalDate = currentLogicalDate()): GoalTier {
        val target = parseDate(targetDateStr) ?: return GoalTier.LONG_TERM
        val days = daysBetween(referenceDate, target)
        return when {
            days < 7L -> GoalTier.SHORT_TERM
            days <= 30L -> GoalTier.MID_TERM
            else -> GoalTier.LONG_TERM
        }
    }
}
