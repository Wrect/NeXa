package com.nexa.app.ui.screens

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nexa.app.data.db.LegacyMetadataEntity
import com.nexa.app.data.prefs.NexaSettings
import com.nexa.app.domain.LogicalDayEngine
import com.nexa.app.security.BiometricLockHelper
import com.nexa.app.ui.components.ColorPickerDialog
import com.nexa.app.ui.components.NexaTimePickerField
import com.nexa.app.ui.components.nexaGlassPanel
import com.nexa.app.ui.theme.LocalNexaGlass
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.ui.graphics.Color
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: NexaSettings,
    legacyMetadata: LegacyMetadataEntity?,
    onSetFlagSecure: (Boolean) -> Unit,
    onSetAppLock: (Boolean) -> Unit,
    onSetUncheckedAlertEnabled: (Boolean) -> Unit,
    onSetUncheckedAlertTime: (Int, Int) -> Unit,
    onTestNotification: () -> Unit,
    onSetRolloverEnabled: (Boolean) -> Unit,
    onSetRolloverColor: (String) -> Unit,
    onSetRolloverIntensity: (Float) -> Unit,
    onSetUnscheduledColor: (String) -> Unit,
    onSetUnscheduledOpacity: (Float) -> Unit,
    onSetDarkTheme: (Boolean) -> Unit,
    onSetCompactDensity: (Boolean) -> Unit,
    onSetThemePreset: (String) -> Unit = {},
    onSetCustomAccentHex: (String) -> Unit = {},
    onSetGlassOpacity: (Float) -> Unit = {},
    onSetAuroraIntensity: (Float) -> Unit = {},
    onSetSpecularRimEnabled: (Boolean) -> Unit = {},
    onImportJson: () -> Unit,
    onExportJson: () -> Unit
) {
    val context = LocalContext.current
    val canBiometric = remember(context) { BiometricLockHelper.canAuthenticate(context) }
    val activeLogicalDate = remember { LogicalDayEngine.currentLogicalDate() }

    var showRolloverColorPicker by remember { mutableStateOf(false) }
    var showUnschedColorPicker by remember { mutableStateOf(false) }
    var showCustomAccentPicker by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(10.dp, 6.dp, 10.dp, 24.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        item(key = "sec_privacy") {
            SettingsCard("Security & Privacy") {
                ToggleRow(
                    title = "Screen & Recents Protection (FLAG_SECURE)",
                    subtitle = "Blocks screenshots, screen recording, and recent-apps preview",
                    checked = settings.flagSecureEnabled,
                    onCheckedChange = onSetFlagSecure
                )
                ToggleRow(
                    title = "Biometric / Device PIN App Lock",
                    subtitle = if (canBiometric) "Locks Nexa on cold start and background" else "Configure a device PIN/biometric in Android Settings first",
                    checked = settings.appLockEnabled,
                    enabled = canBiometric,
                    onCheckedChange = onSetAppLock
                )
                Text(
                    text = "Active Defenses: Zero INTERNET permission · allowBackup=false · Android Keystore AES-256-GCM note encryption",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        item(key = "unchecked_alert") {
            SettingsCard("Unchecked Items Alert Notification") {
                ToggleRow(
                    title = "Enable Daily Reminder",
                    subtitle = "Reminds you of unchecked scheduled tasks & goals (excludes Unscheduled)",
                    checked = settings.uncheckedAlertEnabled,
                    onCheckedChange = onSetUncheckedAlertEnabled
                )
                val formattedTime = String.format("%02d:%02d", settings.uncheckedAlertHour, settings.uncheckedAlertMinute)
                NexaTimePickerField(
                    label = "Trigger Time (Default 00:00)",
                    selectedTime = formattedTime,
                    onTimeSelected = { timeStr ->
                        val parts = timeStr.split(":")
                        if (parts.size == 2) {
                            onSetUncheckedAlertTime(parts[0].toIntOrNull() ?: 0, parts[1].toIntOrNull() ?: 0)
                        }
                    }
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(onClick = onTestNotification, modifier = Modifier.weight(1f)) {
                        Text("Test Notification")
                    }
                    OutlinedButton(
                        onClick = {
                            val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                            }
                            runCatching { context.startActivity(intent) }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Alarm / Battery")
                    }
                }
            }
        }

        item(key = "rollover_appearance") {
            SettingsCard("Rollover Appearance") {
                ToggleRow(
                    title = "Auto-Rollover (08:00 AM Cutoff)",
                    subtitle = "Rolls over Official, Frequent & Goals; Daily & Normal stay anchored",
                    checked = settings.rolloverEnabled,
                    onCheckedChange = onSetRolloverEnabled
                )
                OutlinedButton(onClick = { showRolloverColorPicker = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("Rollover Accent Color: ${settings.rolloverColorHex}")
                }
                Text("Tint Intensity (${(settings.rolloverIntensity * 100).toInt()}%)", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = settings.rolloverIntensity,
                    onValueChange = onSetRolloverIntensity,
                    valueRange = 0.08f..0.55f
                )
            }
        }

        item(key = "unscheduled_panel") {
            SettingsCard("Unscheduled Panel") {
                OutlinedButton(onClick = { showUnschedColorPicker = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("Unscheduled Accent: ${settings.unscheduledColorHex}")
                }
                Text("Panel Opacity (${(settings.unscheduledOpacity * 100).toInt()}%)", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = settings.unscheduledOpacity,
                    onValueChange = onSetUnscheduledOpacity,
                    valueRange = 0.05f..0.45f
                )
            }
        }

        item(key = "logical_day") {
            SettingsCard("Logical Day Engine") {
                Text(
                    text = "Active Logical Date: $activeLogicalDate",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Cutoff Rule: 08:00 AM local time. Tasks before $activeLogicalDate are read-only; Daily Notes remain editable.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item(key = "appearance") {
            val activePreset = com.nexa.app.ui.theme.NexaThemePreset.fromKey(settings.themePreset)
            SettingsCard("Themes, Custom Color & Effects") {
                ToggleRow(
                    title = "Dark Theme",
                    subtitle = "Deep obsidian glass vs crisp alabaster light",
                    checked = settings.isDarkTheme,
                    onCheckedChange = onSetDarkTheme
                )
                ToggleRow(
                    title = "Compact Card Density",
                    subtitle = "Tighter vertical padding on task lists",
                    checked = settings.isCompactDensity,
                    onCheckedChange = onSetCompactDensity
                )
                Text(
                    "Color Theme Preset",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                androidx.compose.foundation.layout.FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    com.nexa.app.ui.theme.NexaThemePreset.entries.forEach { preset ->
                        val selected = activePreset == preset
                        val swatch = if (preset == com.nexa.app.ui.theme.NexaThemePreset.CUSTOM) {
                            com.nexa.app.ui.theme.ColorUtils.parseHex(settings.customAccentHex, Color(0xFF34D399))
                        } else {
                            com.nexa.app.ui.theme.ColorUtils.parseHex(preset.primaryHex, Color(0xFF34D399))
                        }
                        androidx.compose.material3.FilterChip(
                            selected = selected,
                            onClick = {
                                onSetThemePreset(preset.name)
                                if (preset == com.nexa.app.ui.theme.NexaThemePreset.CUSTOM) {
                                    showCustomAccentPicker = true
                                }
                            },
                            leadingIcon = {
                                Surface(
                                    color = swatch,
                                    shape = androidx.compose.foundation.shape.CircleShape,
                                    modifier = Modifier.width(10.dp)
                                ) {
                                    Spacer(Modifier.padding(5.dp))
                                }
                            },
                            label = { Text(preset.label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                OutlinedButton(
                    onClick = { showCustomAccentPicker = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Custom Theme Accent: ${settings.customAccentHex}")
                }
                Text(
                    "Glass Frost Opacity (${(settings.glassOpacity * 100).toInt()}%)",
                    style = MaterialTheme.typography.labelMedium
                )
                Slider(
                    value = settings.glassOpacity,
                    onValueChange = onSetGlassOpacity,
                    valueRange = 0.30f..0.85f
                )
                Text(
                    "Ambient Aurora Glow (${(settings.auroraIntensity * 100).toInt()}%)",
                    style = MaterialTheme.typography.labelMedium
                )
                Slider(
                    value = settings.auroraIntensity,
                    onValueChange = onSetAuroraIntensity,
                    valueRange = 0f..1.5f
                )
                ToggleRow(
                    title = "Specular Rim Highlights",
                    subtitle = "Crisp light-catching top edges on glass cards",
                    checked = settings.specularRimEnabled,
                    onCheckedChange = onSetSpecularRimEnabled
                )
            }
        }

        item(key = "data_backup") {
            SettingsCard("Data & Backup") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onImportJson, modifier = Modifier.weight(1f)) {
                        Text("Import JSON")
                    }
                    Button(onClick = onExportJson, modifier = Modifier.weight(1f)) {
                        Text("Export JSON")
                    }
                }
                val lastImport = legacyMetadata?.let { meta ->
                    val ts = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
                        .withZone(ZoneId.systemDefault())
                        .format(Instant.ofEpochMilli(meta.importedAtEpochMs))
                    "Last Import: ${meta.sourceSchemaVersion} at $ts"
                } ?: "No legacy import recorded"
                Text(
                    text = "Room Schema v1 · App v1.2.0 · $lastImport",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    if (showRolloverColorPicker) {
        ColorPickerDialog(
            title = "Rollover Accent Color",
            initialHex = settings.rolloverColorHex,
            allowClear = false,
            onDismiss = { showRolloverColorPicker = false },
            onSelect = { hex ->
                if (hex != null) onSetRolloverColor(hex)
                showRolloverColorPicker = false
            }
        )
    }

    if (showUnschedColorPicker) {
        ColorPickerDialog(
            title = "Unscheduled Panel Accent",
            initialHex = settings.unscheduledColorHex,
            allowClear = false,
            onDismiss = { showUnschedColorPicker = false },
            onSelect = { hex ->
                if (hex != null) onSetUnscheduledColor(hex)
                showUnschedColorPicker = false
            }
        )
    }

    if (showCustomAccentPicker) {
        ColorPickerDialog(
            title = "Custom Theme Accent Color",
            initialHex = settings.customAccentHex,
            allowClear = false,
            onDismiss = { showCustomAccentPicker = false },
            onSelect = { hex ->
                if (hex != null) {
                    onSetCustomAccentHex(hex)
                    onSetThemePreset(com.nexa.app.ui.theme.NexaThemePreset.CUSTOM.name)
                }
                showCustomAccentPicker = false
            }
        )
    }
}

@Composable
private fun SettingsCard(title: String, content: @Composable () -> Unit) {
    val g = LocalNexaGlass.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .nexaGlassPanel(shape = RoundedCornerShape(14.dp)),
        color = Color.Transparent
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = g.neonCyan)
            content()
        }
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange, enabled = enabled)
    }
}
