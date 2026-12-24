package com.nexa.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nexa.app.data.db.DailyNoteEntity
import com.nexa.app.data.db.TaskCompletionEntity
import com.nexa.app.data.db.TaskEntity
import com.nexa.app.data.db.TaskHistoryEntity
import com.nexa.app.domain.LogicalDayEngine
import com.nexa.app.domain.Workspace
import com.nexa.app.ui.components.nexaGlassPanel
import com.nexa.app.ui.theme.LocalNexaGlass
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.ui.graphics.Color
import java.time.LocalDate

@Composable
fun RecordsScreen(
    workspace: Workspace,
    tasks: List<TaskEntity>,
    completions: List<TaskCompletionEntity>,
    taskHistory: List<TaskHistoryEntity>,
    dailyNotesList: List<DailyNoteEntity>,
    onImportJson: () -> Unit,
    onExportJson: () -> Unit,
    onOpenDay: (LocalDate) -> Unit
) {
    val wsTasks = remember(tasks, workspace) { tasks.filter { it.workspace == workspace.name } }
    val wsTaskIds = remember(wsTasks) { wsTasks.map { it.id }.toSet() }
    val checkOffs = remember(wsTasks, completions) {
        val oneOffDone = wsTasks.count { it.taskType != "DAILY" && it.taskType != "FREQUENT" && it.isCompleted }
        val recurringIds = wsTasks.filter { it.taskType == "DAILY" || it.taskType == "FREQUENT" }.map { it.id }.toSet()
        val recurringDone = completions.count { it.taskId in recurringIds && it.isCompleted }
        oneOffDone + recurringDone
    }
    val rolledOverCount = remember(wsTasks) { wsTasks.count { it.isRolledOver } }
    val auditCount = remember(taskHistory, wsTaskIds) { taskHistory.count { it.taskId in wsTaskIds } }
    val wsDailyNotes = remember(dailyNotesList, workspace) {
        dailyNotesList.filter { it.workspace == workspace.name && it.content.isNotBlank() }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp, 8.dp, 12.dp, 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "header_stats") {
            Text(
                text = if (workspace == Workspace.OFFICIAL) "Official Performance" else "Personal Records",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatCard("Tasks Tracked", wsTasks.size.toString(), Modifier.weight(1f))
                StatCard("Check-Offs", checkOffs.toString(), Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatCard("Rolled Over", rolledOverCount.toString(), Modifier.weight(1f))
                StatCard("Audit Events", auditCount.toString(), Modifier.weight(1f))
            }
        }

        item(key = "backup_actions") {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .nexaGlassPanel(shape = RoundedCornerShape(18.dp)),
                color = Color.Transparent
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Offline SQLite Backup", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = onImportJson, modifier = Modifier.weight(1f)) {
                            Text("Import JSON")
                        }
                        Button(onClick = onExportJson, modifier = Modifier.weight(1f)) {
                            Text("Export JSON")
                        }
                    }
                }
            }
        }

        item(key = "daily_notes_header") {
            Text(
                text = "Daily Notes History (${wsDailyNotes.size})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
        }

        if (wsDailyNotes.isEmpty()) {
            item(key = "no_daily_notes") {
                Text(
                    "No daily notes recorded for ${workspace.label} yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(wsDailyNotes, key = { "${it.date}_${it.workspace}" }) { note ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .nexaGlassPanel(shape = RoundedCornerShape(16.dp)),
                    color = Color.Transparent
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(note.date, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                            TextButton(onClick = {
                                val parsed = LogicalDayEngine.parseDateOrNull(note.date) ?: LocalDate.now()
                                onOpenDay(parsed)
                            }) {
                                Text("Open Day")
                            }
                        }
                        Text(
                            text = note.content,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    val g = LocalNexaGlass.current
    Surface(
        modifier = modifier.nexaGlassPanel(shape = RoundedCornerShape(18.dp), strong = true, accentBorder = g.neonCyan.copy(alpha = 0.5f)),
        color = Color.Transparent
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = g.neonCyan)
            Text(label, style = MaterialTheme.typography.labelSmall, color = g.subtleText)
        }
    }
}
