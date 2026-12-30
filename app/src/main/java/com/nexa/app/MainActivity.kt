package com.nexa.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.nexa.app.domain.MainTab
import com.nexa.app.notifications.NotificationHelper
import com.nexa.app.security.BiometricLockHelper
import com.nexa.app.ui.components.AppLockScreen
import com.nexa.app.ui.components.DecryptImportPassphraseDialog
import com.nexa.app.ui.components.ExportBackupOptionsDialog
import com.nexa.app.ui.components.ReviewPopupDialog
import com.nexa.app.ui.screens.MainShell
import com.nexa.app.ui.screens.OnboardingScreen
import com.nexa.app.ui.theme.NexaTheme
import com.nexa.app.ui.viewmodel.NexaViewModel
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : FragmentActivity() {
    private val viewModel: NexaViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        handleIntent(intent)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 101)
            }
        }

        setContent {
            val settings by viewModel.settings.collectAsState()
            val isLocked by viewModel.isLocked.collectAsState()
            val showReviewPopup by viewModel.showReviewPopup.collectAsState()
            val reviewTasks by viewModel.reviewTasks.collectAsState()
            val reviewGoals by viewModel.reviewGoals.collectAsState()
            val pendingEncryptedImport by viewModel.pendingEncryptedImportJson.collectAsState()

            val scope = rememberCoroutineScope()
            var showExportOptions by remember { mutableStateOf(false) }
            var pendingExportPayload by remember { mutableStateOf<String?>(null) }

            LaunchedEffect(settings.flagSecureEnabled) {
                if (settings.flagSecureEnabled) {
                    window.setFlags(
                        WindowManager.LayoutParams.FLAG_SECURE,
                        WindowManager.LayoutParams.FLAG_SECURE
                    )
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }

            val importLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenDocument()
            ) { uri ->
                viewModel.isLaunchingSystemPicker = false
                if (uri != null) {
                    scope.launch {
                        val content = withContext(Dispatchers.IO) {
                            contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                        }
                        if (!content.isNullOrBlank()) {
                            viewModel.importRawJson(content)
                        } else {
                            viewModel.postStatus("Selected file was empty.")
                        }
                    }
                }
            }

            val exportLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.CreateDocument("application/json")
            ) { uri ->
                viewModel.isLaunchingSystemPicker = false
                val payload = pendingExportPayload
                pendingExportPayload = null
                if (uri != null && payload != null) {
                    scope.launch {
                        withContext(Dispatchers.IO) {
                            contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(payload) }
                        }
                        viewModel.postStatus("Backup exported successfully.")
                    }
                }
            }

            fun launchImportPicker() {
                viewModel.isLaunchingSystemPicker = true
                importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
            }

            NexaTheme(
                darkTheme = settings.isDarkTheme,
                preset = com.nexa.app.ui.theme.NexaThemePreset.fromKey(settings.themePreset),
                customAccentHex = settings.customAccentHex,
                effects = com.nexa.app.ui.theme.NexaVisualEffects(
                    glassOpacity = settings.glassOpacity,
                    auroraIntensity = settings.auroraIntensity,
                    specularRimEnabled = settings.specularRimEnabled
                )
            ) {
                if (isLocked && settings.appLockEnabled) {
                    LaunchedEffect(Unit) {
                        BiometricLockHelper.authenticate(
                            activity = this@MainActivity,
                            onSuccess = { viewModel.setLocked(false) },
                            onError = { /* user can tap Unlock button */ }
                        )
                    }
                    AppLockScreen(
                        onUnlockClick = {
                            BiometricLockHelper.authenticate(
                                activity = this@MainActivity,
                                onSuccess = { viewModel.setLocked(false) },
                                onError = { msg -> viewModel.postStatus(msg) }
                            )
                        }
                    )
                } else if (!settings.hasCompletedOnboarding) {
                    OnboardingScreen(
                        onImportJsonClick = { launchImportPicker() },
                        onStartFreshClick = { viewModel.completeOnboardingFresh() }
                    )
                } else {
                    MainShell(
                        viewModel = viewModel,
                        onImportJson = { launchImportPicker() },
                        onExportJson = { showExportOptions = true }
                    )
                }

                if (showExportOptions) {
                    ExportBackupOptionsDialog(
                        onDismiss = { showExportOptions = false },
                        onConfirmExport = { encrypt, passphrase ->
                            showExportOptions = false
                            scope.launch {
                                val payload = viewModel.buildExportPayload(encrypt, passphrase)
                                pendingExportPayload = payload
                                val suffix = if (encrypt) "encrypted" else "plain"
                                viewModel.isLaunchingSystemPicker = true
                                exportLauncher.launch("nexa-backup-${LocalDate.now()}-$suffix.json")
                            }
                        }
                    )
                }

                if (pendingEncryptedImport != null) {
                    DecryptImportPassphraseDialog(
                        onDismiss = { viewModel.cancelEncryptedImport() },
                        onDecrypt = { passphrase -> viewModel.decryptAndImport(passphrase) }
                    )
                }

                if (showReviewPopup) {
                    val todayStr = com.nexa.app.domain.LogicalDayEngine.currentLogicalDate().toString()
                    val allTasks by viewModel.tasks.collectAsState()
                    val allCompletions by viewModel.completions.collectAsState()
                    val allGoals by viewModel.goalUiModels.collectAsState()
                    val allDetox by viewModel.detoxUiModels.collectAsState()
                    val completedTodayIds = remember(allCompletions, todayStr) {
                        allCompletions.filter { it.date == todayStr && it.isCompleted }.map { it.taskId }.toSet()
                    }
                    com.nexa.app.ui.components.DailyCheckInDialog(
                        logicalDate = todayStr,
                        tasks = allTasks,
                        completedTaskIds = completedTodayIds,
                        goals = allGoals,
                        detoxHabits = allDetox,
                        onToggleTask = { task, checked ->
                            viewModel.toggleTaskCompletion(task, todayStr, checked)
                        },
                        onToggleGoal = { goal -> viewModel.toggleGoalComplete(goal) },
                        onLogDetox = { habit, eventType ->
                            viewModel.logDetoxEvent(habit, eventType, note = "Logged from Daily Check-In")
                        },
                        onDismiss = { viewModel.dismissReviewPopup() },
                        onGoToToday = {
                            viewModel.dismissReviewPopup()
                            viewModel.setActiveTab(MainTab.TASKS)
                        }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    override fun onStop() {
        super.onStop()
        viewModel.onAppBackgrounded()
    }

    private fun handleIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(NotificationHelper.EXTRA_OPEN_REVIEW_POPUP, false) == true) {
            viewModel.openReviewPopup()
        }
    }
}
