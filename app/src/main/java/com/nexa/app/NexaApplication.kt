package com.nexa.app

import android.app.Application
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.nexa.app.data.db.NexaDatabase
import com.nexa.app.data.prefs.SettingsDataStore
import com.nexa.app.data.repository.NexaRepository
import com.nexa.app.notifications.DailyMaintenanceWorker
import com.nexa.app.notifications.NotificationHelper
import com.nexa.app.notifications.UncheckedAlarmScheduler
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class NexaApplication : Application() {
    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    lateinit var database: NexaDatabase
        private set
    lateinit var settingsDataStore: SettingsDataStore
        private set
    lateinit var repository: NexaRepository
        private set

    override fun onCreate() {
        super.onCreate()
        database = NexaDatabase.getInstance(this)
        settingsDataStore = SettingsDataStore(this)
        repository = NexaRepository(database, settingsDataStore)

        NotificationHelper.ensureChannel(this)

        val maintenanceWork = PeriodicWorkRequestBuilder<DailyMaintenanceWorker>(
            6, TimeUnit.HOURS
        ).build()
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "nexa_daily_maintenance",
            ExistingPeriodicWorkPolicy.KEEP,
            maintenanceWork
        )

        applicationScope.launch {
            repository.runRolloverCatchUp()
            val settings = settingsDataStore.getSnapshot()
            if (settings.uncheckedAlertEnabled) {
                UncheckedAlarmScheduler.scheduleNext(
                    this@NexaApplication,
                    settings.uncheckedAlertHour,
                    settings.uncheckedAlertMinute
                )
            }
        }
    }
}
