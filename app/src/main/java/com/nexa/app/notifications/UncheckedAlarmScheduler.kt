package com.nexa.app.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.nexa.app.data.prefs.SettingsDataStore
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.util.concurrent.TimeUnit

object UncheckedAlarmScheduler {
    private const val ALARM_REQUEST_CODE = 4401
    private const val WORK_FALLBACK_TAG = "nexa_unchecked_fallback_work"
    private const val WORK_DAILY_MAINTENANCE = "nexa_daily_rollover_maintenance"

    fun canScheduleExactAlarms(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            am.canScheduleExactAlarms()
        } else true
    }

    suspend fun syncScheduleFromSettings(context: Context) {
        val settings = SettingsDataStore(context).getCurrent()
        scheduleDailyMaintenanceWorker(context)
        if (!settings.notificationEnabled) {
            cancelAlarm(context)
            return
        }
        scheduleNextAlarm(context, settings.notificationHour, settings.notificationMinute)
    }

    fun scheduleNextAlarm(context: Context, hour: Int, minute: Int) {
        val now = LocalDateTime.now()
        var target = now.toLocalDate().atTime(LocalTime.of(hour.coerceIn(0, 23), minute.coerceIn(0, 59)))
        if (!target.isAfter(now)) {
            target = target.plusDays(1)
        }
        val triggerAtMs = target.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, UncheckedAlarmReceiver::class.java)
        val pi = PendingIntent.getBroadcast(
            context,
            ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (canScheduleExactAlarms(context)) {
            try {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMs, pi)
            } catch (_: SecurityException) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMs, pi)
            }
        } else {
            // Graceful fallback when exact alarm permission is denied
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMs, pi)
            val delayMs = Duration.between(now, target).toMillis().coerceAtLeast(60_000L)
            val fallbackReq = OneTimeWorkRequestBuilder<DailyMaintenanceWorker>()
                .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
                .addTag(WORK_FALLBACK_TAG)
                .build()
            WorkManager.getInstance(context).enqueue(fallbackReq)
        }
    }

    fun cancelAlarm(context: Context) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, UncheckedAlarmReceiver::class.java)
        val pi = PendingIntent.getBroadcast(
            context,
            ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        am.cancel(pi)
        WorkManager.getInstance(context).cancelAllWorkByTag(WORK_FALLBACK_TAG)
    }

    fun scheduleDailyMaintenanceWorker(context: Context) {
        val req = PeriodicWorkRequestBuilder<DailyMaintenanceWorker>(6, TimeUnit.HOURS).build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            WORK_DAILY_MAINTENANCE,
            ExistingPeriodicWorkPolicy.KEEP,
            req
        )
    }
}
