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

class BootAndTimeChangeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val appContext = context.applicationContext
                val settingsStore = SettingsDataStore(appContext)
                val repo = NexaRepository(NexaDatabase.getInstance(appContext), settingsStore)
                repo.runRolloverCatchUp()
                UncheckedAlarmScheduler.syncScheduleFromSettings(appContext)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
