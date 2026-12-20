package com.nexa.app.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.nexa.app.data.db.NexaDatabase
import com.nexa.app.data.prefs.SettingsDataStore
import com.nexa.app.data.repository.NexaRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class UncheckedAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val appContext = context.applicationContext
                val settingsStore = SettingsDataStore(appContext)
                val settings = settingsStore.getCurrent()
                val repo = NexaRepository(NexaDatabase.getInstance(appContext), settingsStore)

                if (settings.notificationEnabled) {
                    val summary = repo.computeUncheckedForCurrentLogicalDay()
                    // Notification is review reminder ONLY — NEVER resets streaks or badges
                    if (summary.totalCount > 0) {
                        NotificationHelper.showUncheckedReviewNotification(
                            context = appContext,
                            taskCount = summary.uncheckedTasks.size,
                            goalCount = summary.uncheckedGoals.size,
                            logicalDate = summary.logicalDate,
                            isTest = false
                        )
                    }
                    // Reschedule for next day at user-configured trigger time
                    UncheckedAlarmScheduler.scheduleNextAlarm(
                        appContext,
                        settings.notificationHour,
                        settings.notificationMinute
                    )
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
