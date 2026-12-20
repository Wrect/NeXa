package com.nexa.app

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nexa.app.domain.LogicalDayEngine
import com.nexa.app.notifications.NotificationHelper
import com.nexa.app.ui.screens.NexaRootShell
import com.nexa.app.ui.theme.NexaTheme
import com.nexa.app.ui.viewmodel.NexaViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: NexaViewModel by viewModels()

    private val openJsonLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importFromUri(uri)
        }
    }

    private val createJsonLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            viewModel.exportToUri(uri)
        }
    }

    private var pendingTestNotification = false

    private val notifPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted && pendingTestNotification) {
            viewModel.triggerTestNotification()
        } else if (!granted && pendingTestNotification) {
            viewModel.showBanner("Notification permission denied — enable it in Android App Settings.")
        }
        pendingTestNotification = false
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleIncomingIntent(intent)

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            NexaTheme(darkTheme = uiState.settings.isDarkTheme) {
                NexaRootShell(
                    viewModel = viewModel,
                    onRequestImportJson = {
                        openJsonLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                    },
                    onRequestExportJson = {
                        val dateStr = LogicalDayEngine.currentLogicalDateStr()
                        createJsonLauncher.launch("nexa-backup-$dateStr.json")
                    },
                    onRequestTestNotification = {
                        if (NotificationHelper.hasNotificationPermission(this)) {
                            viewModel.triggerTestNotification()
                        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            pendingTestNotification = true
                            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            viewModel.triggerTestNotification()
                        }
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(NotificationHelper.EXTRA_OPEN_REVIEW_POPUP, false) == true) {
            viewModel.openReviewPopup()
        }
    }
}
