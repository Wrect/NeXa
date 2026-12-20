package com.nexa.app.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.nexa.app.NexaApplication

class DailyMaintenanceWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext as? NexaApplication ?: return Result.success()
        app.repository.runRolloverCatchUp()
        val settings = app.settingsDataStore.getSnapshot()
        if (settings.uncheckedAlertEnabled) {
            UncheckedAlarmScheduler.scheduleNext(
                applicationContext,
                settings.uncheckedAlertHour,
                settings.uncheckedAlertMinute
            )
        }
        return Result.success()
    }
}
