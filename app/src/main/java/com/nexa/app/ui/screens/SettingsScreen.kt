package com.nexa.app.ui.screens

import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexa.app.data.db.NexaDatabase
import com.nexa.app.domain.LogicalDayEngine
import com.nexa.app.notifications.UncheckedAlarmScheduler
import com.nexa.app.ui.components.ColorPickerDialog
import com.nexa.app.ui.components.formatEpochTimestamp
import com.nexa.app.ui.theme.LocalNexaColors
import com.nexa.app.ui.theme.NexaColorUtils
import com.nexa.app.ui.viewmodel.NexaUiState
import com.nexa.app.ui.viewmodel.NexaViewModel

@Composable
fun SettingsScreen(
    uiState: NexaUiState,
    viewModel: NexaViewModel,
    onRequestImportJson: () -> Unit,
    onRequestExportJson: () -> Unit,
    onRequestTestNotification: () -> Unit
) {
    val context = LocalContext.current
    val nexa = LocalNexaColors.current
    val settings = uiState.settings

    var showRolloverColorPicker by remember { mutableStateOf(false) }
    var showUnschedAccentPicker by remember { mutableStateOf(false) }
    var showTimeDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "settings_title") {
            Column {
                Text("Settings → Customize", style = MaterialTheme.typography.titleMedium)
                Text("All notification, rollover, theme, and backup controls in one place.", fontSize = 12.sp, color = nexa.textMuted)
            }
        }

        // 1. Unchecked Alert Notification (Default 12:00 AM / 00:00)
        item(key = "notif_card") {
            SettingsCard("Unchecked Items Alert Notification") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Enable Daily Review Alert", fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                        Text(
                            "Fires even when closed. Excludes Unscheduled tasks. Never resets streaks/badges.",
                            fontSize = 11.5.sp,
                            color = nexa.textMuted
                        )
                    }
                    Switch(
                        checked = settings.notificationEnabled,
                        onCheckedChange = { enabled ->
                            viewModel.setNotificationConfig(enabled, settings.notificationHour, settings.notificationMinute)
                        }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Trigger Time: %02d:%02d (Default 00:00)".format(settings.notificationHour, settings.notificationMinute),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                    OutlinedButton(onClick = { showTimeDialog = true }) { Text("Change Time") }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = onRequestTestNotification, modifier = Modifier.weight(1f)) {
                        Text("Test Notification", fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = {
                            val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                            } else {
                                Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                            }
                            runCatching { context.startActivity(intent) }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Alarm / Battery", fontSize = 12.sp)
                    }
                }
                Text(
                    text = if (UncheckedAlarmScheduler.canScheduleExactAlarms(context)) {
                        "Exact Alarm permission granted."
                    } else {
                        "Exact Alarm restricted — using WorkManager fallback."
                    },
                    fontSize = 11.sp,
                    color = nexa.textDim
                )
            }
        }

        // 2. Rollover Appearance (Default Neon Orange #FF6B00)
        item(key = "rollover_card") {
            SettingsCard("Rollover Appearance (08:00 AM Auto-Rollover)") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Enable Tab-Isolated Rollover", fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                        Text("Rolls over Official, Frequent & Goals only (Daily & Normal stay anchored).", fontSize = 11.5.sp, color = nexa.textMuted)
                    }
                    Switch(
                        checked = settings.rolloverEnabled,
                        onCheckedChange = { viewModel.setRolloverConfig(it, settings.rolloverColorHex, settings.rolloverTintIntensity) }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Rollover Highlight (${settings.rolloverColorHex})", fontSize = 13.sp)
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(NexaColorUtils.parseHexColor(settings.rolloverColorHex))
                            .border(1.5.dp, MaterialTheme.colorScheme.outline, CircleShape)
                            .clickable { showRolloverColorPicker = true }
                    )
                }

                Text("Tint Intensity: ${(settings.rolloverTintIntensity * 100).toInt()}%", fontSize = 12.sp, color = nexa.textMuted)
                Slider(
                    value = settings.rolloverTintIntensity,
                    onValueChange = { viewModel.setRolloverConfig(settings.rolloverEnabled, settings.rolloverColorHex, it) },
                    valueRange = 0.08f..0.55f
                )
            }
        }

        // 3. Unscheduled Panel Style
        item(key = "unsched_card") {
            SettingsCard("Unscheduled / Empty Tasks Panel") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Highlight Accent (${settings.unscheduledAccentHex})", fontSize = 13.sp)
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(NexaColorUtils.parseHexColor(settings.unscheduledAccentHex))
                            .border(1.5.dp, MaterialTheme.colorScheme.outline, CircleShape)
                            .clickable { showUnschedAccentPicker = true }
                    )
                }
                Text("Panel Opacity: ${(settings.unscheduledOpacity * 100).toInt()}%", fontSize = 12.sp, color = nexa.textMuted)
                Slider(
                    value = settings.unscheduledOpacity,
                    onValueChange = { viewModel.setUnscheduledStyle(it, settings.unscheduledAccentHex) },
                    valueRange = 0.25f..1.0f
                )
            }
        }

        // 4. Logical Day Cutoff Info
        item(key = "cutoff_card") {
            SettingsCard("Logical Day Engine") {
                Text(
                    text = "Active Logical Date: ${LogicalDayEngine.currentLogicalDateStr()} (08:00 AM Lock & Rollover Cutoff)",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Each day remains active until 07:59 AM the next morning. At 08:00 AM, past tasks lock strictly read-only while past Daily Notes stay editable.",
                    fontSize = 12.sp,
                    color = nexa.textMuted
                )
            }
        }

        // 5. Appearance
        item(key = "appearance_card") {
            SettingsCard("Appearance") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Dark Mode", fontSize = 13.5.sp)
                    Switch(checked = settings.isDarkTheme, onCheckedChange = { viewModel.setDarkTheme(it) })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Compact Card Density", fontSize = 13.5.sp)
                    Switch(checked = settings.isCompactDensity, onCheckedChange = { viewModel.setCompactDensity(it) })
                }
            }
        }

        // 6. Data & Backup
        item(key = "data_card") {
            SettingsCard("Data & Backup (Room SQLite · Offline)") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = onRequestImportJson, modifier = Modifier.weight(1f)) {
                        Text("Import JSON", fontSize = 12.sp)
                    }
                    OutlinedButton(onClick = onRequestExportJson, modifier = Modifier.weight(1f)) {
                        Text("Export JSON", fontSize = 12.sp)
                    }
                }
                val meta = uiState.legacyMetadata
                Text(
                    text = "Room Schema v${NexaDatabase.CURRENT_SCHEMA_VERSION} (Safe Migrations Enabled)" +
                        (meta?.let { " · Last import: ${it.sourceSchemaVersion} (${formatEpochTimestamp(it.importedAtEpochMs)})" } ?: ""),
                    fontSize = 11.5.sp,
                    color = nexa.textDim
                )
            }
        }

        item { Spacer(Modifier.height(78.dp)) }
    }

    if (showRolloverColorPicker) {
        ColorPickerDialog(
            title = "Rollover Neon Accent",
            initialHex = settings.rolloverColorHex,
            allowClear = false,
            palette = NexaColorUtils.ROLLOVER_PRESETS + NexaColorUtils.CURATED_PALETTE,
            onDismiss = { showRolloverColorPicker = false },
            onSelect = { hex ->
                if (hex != null) viewModel.setRolloverConfig(settings.rolloverEnabled, hex, settings.rolloverTintIntensity)
                showRolloverColorPicker = false
            }
        )
    }

    if (showUnschedAccentPicker) {
        ColorPickerDialog(
            title = "Unscheduled Panel Accent",
            initialHex = settings.unscheduledAccentHex,
            allowClear = false,
            onDismiss = { showUnschedAccentPicker = false },
            onSelect = { hex ->
                if (hex != null) viewModel.setUnscheduledStyle(settings.unscheduledOpacity, hex)
                showUnschedAccentPicker = false
            }
        )
    }

    if (showTimeDialog) {
        var hourStr by remember { mutableStateOf(settings.notificationHour.toString().padStart(2, '0')) }
        var minStr by remember { mutableStateOf(settings.notificationMinute.toString().padStart(2, '0')) }
        AlertDialog(
            onDismissRequest = { showTimeDialog = false },
            title = { Text("Set Daily Review Notification Time") },
            text = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = hourStr,
                        onValueChange = { hourStr = it.filter { c -> c.isDigit() }.take(2) },
                        label = { Text("Hour (00-23)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = minStr,
                        onValueChange = { minStr = it.filter { c -> c.isDigit() }.take(2) },
                        label = { Text("Minute (00-59)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val h = (hourStr.toIntOrNull() ?: 0).coerceIn(0, 23)
                    val m = (minStr.toIntOrNull() ?: 0).coerceIn(0, 59)
                    viewModel.setNotificationConfig(settings.notificationEnabled, h, m)
                    showTimeDialog = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showTimeDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable () -> Unit
) {
    val nexa = LocalNexaColors.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = nexa.cardBg,
        border = BorderStroke(1.dp, nexa.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
            content()
        }
    }
}
