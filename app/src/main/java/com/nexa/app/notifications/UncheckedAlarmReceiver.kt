package com.nexa.app.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.nexa.app.NexaApplication
import com.nexa.app.domain.LogicalDayEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class UncheckedAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val app = context.applicationContext as? NexaApplication ?: return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val settings = app.settingsDataStore.getSnapshot()
                if (settings.uncheckedAlertEnabled) {
                    val activeLogicalDate = LogicalDayEngine.currentLogicalDate()
                    val (tasks, goals) = app.repository.getUncheckedSummaryForDate(activeLogicalDate)
                    if (tasks.isNotEmpty() || goals.isNotEmpty()) {
                        NotificationHelper.showUncheckedReminder(
                            context = context,
                            taskCount = tasks.size,
                            goalCount = goals.size,
                            isTest = false
                        )
                    }
                    UncheckedAlarmScheduler.scheduleNext(
                        context,
                        settings.uncheckedAlertHour,
                        settings.uncheckedAlertMinute
                    )
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
