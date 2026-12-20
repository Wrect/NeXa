package com.nexa.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexa.app.domain.LogicalDayEngine
import com.nexa.app.domain.WorkspaceType
import com.nexa.app.ui.components.SectionHeaderRow
import com.nexa.app.ui.components.formatPrettyDate
import com.nexa.app.ui.theme.LocalNexaColors
import com.nexa.app.ui.viewmodel.NexaUiState
import java.time.LocalDate

@Composable
fun RecordsScreen(
    uiState: NexaUiState,
    workspace: WorkspaceType,
    onInspectDate: (LocalDate) -> Unit,
    onExportJson: () -> Unit,
    onImportJson: () -> Unit
) {
    val nexa = LocalNexaColors.current
    val wsTasks = uiState.tasks.filter { it.workspace == workspace.name }
    val completedDirect = wsTasks.count { it.isCompleted }
    val completedPerDay = uiState.completions.count { it.isCompleted }
    val rolledCount = wsTasks.count { it.isRolledOver }
    val dailyNotes = uiState.dailyNotes.filter { it.workspace == workspace.name && it.content.isNotBlank() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "rec_header") {
            Text(
                text = if (workspace == WorkspaceType.OFFICIAL) "Official Performance & Records" else "Records & History",
                style = MaterialTheme.typography.titleMedium
            )
        }

        item(key = "stats_row") {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatCard("Tasks Tracked", "${wsTasks.size}", Modifier.weight(1f))
                StatCard("Check-Offs", "${completedDirect + completedPerDay}", Modifier.weight(1f))
            }
        }
        item(key = "stats_row2") {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatCard("Rolled Over", "$rolledCount", Modifier.weight(1f))
                StatCard("Audit Events", "${uiState.taskHistory.size}", Modifier.weight(1f))
            }
        }

        item(key = "backup_card") {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = nexa.cardBg,
                border = BorderStroke(1.dp, nexa.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Offline SQLite Backup", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "All data is stored privately on-device in Room SQLite with zero internet access.",
                        fontSize = 12.sp,
                        color = nexa.textMuted
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = onExportJson, modifier = Modifier.weight(1f)) { Text("Export JSON") }
                        OutlinedButton(onClick = onImportJson, modifier = Modifier.weight(1f)) { Text("Import JSON") }
                    }
                }
            }
        }

        item(key = "daily_notes_hist_hdr") {
            SectionHeaderRow(title = "Daily Notes History (${workspace.label})", countText = "${dailyNotes.size}")
        }

        if (dailyNotes.isEmpty()) {
            item(key = "empty_rec_notes") {
                Text("No Daily Notes logged yet for ${workspace.label}.", color = nexa.textMuted, fontSize = 13.sp)
            }
        } else {
            items(dailyNotes, key = { "${it.date}::${it.workspace}" }) { dn ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = nexa.cardBg,
                    border = BorderStroke(1.dp, nexa.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(formatPrettyDate(dn.date), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            TextButton(onClick = {
                                LogicalDayEngine.parseDate(dn.date)?.let(onInspectDate)
                            }) { Text("Open Day", fontSize = 11.5.sp) }
                        }
                        Text(dn.content, fontSize = 12.5.sp, color = nexa.textMuted)
                    }
                }
            }
        }

        item { Spacer(Modifier.height(78.dp)) }
    }
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    val nexa = LocalNexaColors.current
    Surface(
        shape = RoundedCornerShape(11.dp),
        color = nexa.cardBg,
        border = BorderStroke(1.dp, nexa.border),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(value, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text(label, fontSize = 11.5.sp, color = nexa.textMuted)
        }
    }
}
