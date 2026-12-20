package com.nexa.app.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.nexa.app.NexaApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootAndTimeChangeReceiver : BroadcastReceiver() {

    companion object {
        private val ALLOWED_ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED
        )
    }

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action !in ALLOWED_ACTIONS) return

        val app = context.applicationContext as? NexaApplication ?: return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                app.repository.runRolloverCatchUp()
                val settings = app.settingsDataStore.getSnapshot()
                if (settings.uncheckedAlertEnabled) {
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
