package com.nexa.app.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.nexa.app.data.db.NexaDatabase
import com.nexa.app.data.prefs.SettingsDataStore
import com.nexa.app.data.repository.NexaRepository

class DailyMaintenanceWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        return try {
            val settingsStore = SettingsDataStore(applicationContext)
            val repo = NexaRepository(NexaDatabase.getInstance(applicationContext), settingsStore)
            repo.runRolloverCatchUp()
            UncheckedAlarmScheduler.syncScheduleFromSettings(applicationContext)
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }
}
