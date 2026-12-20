package com.nexa.app

import android.app.Application
import com.nexa.app.data.db.NexaDatabase
import com.nexa.app.data.prefs.SettingsDataStore
import com.nexa.app.data.repository.NexaRepository
import com.nexa.app.notifications.NotificationHelper
import com.nexa.app.notifications.UncheckedAlarmScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class NexaApplication : Application() {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    lateinit var database: NexaDatabase
        private set
    lateinit var settingsStore: SettingsDataStore
        private set
    lateinit var repository: NexaRepository
        private set

    override fun onCreate() {
        super.onCreate()
        database = NexaDatabase.getInstance(this)
        settingsStore = SettingsDataStore(this)
        repository = NexaRepository(database, settingsStore)

        NotificationHelper.ensureChannel(this)

        appScope.launch {
            repository.ensureSystemCategoriesOnly()
            repository.runRolloverCatchUp()
            UncheckedAlarmScheduler.syncScheduleFromSettings(this@NexaApplication)
        }
    }
}
