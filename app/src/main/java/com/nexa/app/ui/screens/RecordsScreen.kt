package com.nexa.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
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
    val expandedNotes = remember { mutableStateMapOf<String, Boolean>() }
    val g = LocalNexaGlass.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(10.dp, 6.dp, 10.dp, 20.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        item(key = "header_stats") {
            Text(
                text = if (workspace == Workspace.OFFICIAL) "Official Performance" else "Personal Records",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StatCard("Tasks Tracked", wsTasks.size.toString(), Modifier.weight(1f))
                StatCard("Check-Offs", checkOffs.toString(), Modifier.weight(1f))
            }
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StatCard("Rolled Over", rolledOverCount.toString(), Modifier.weight(1f))
                StatCard("Audit Events", auditCount.toString(), Modifier.weight(1f))
            }
        }

        item(key = "backup_actions") {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .nexaGlassPanel(shape = RoundedCornerShape(14.dp)),
                color = Color.Transparent
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Offline SQLite Backup", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = onImportJson, modifier = Modifier.weight(1f).height(34.dp), contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)) {
                            Text("Import JSON", style = MaterialTheme.typography.labelSmall)
                        }
                        Button(onClick = onExportJson, modifier = Modifier.weight(1f).height(34.dp), contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)) {
                            Text("Export JSON", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }

        item(key = "daily_notes_header") {
            Text(
                text = "Daily Notes History (${wsDailyNotes.size})",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 4.dp)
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
                val noteKey = "${note.date}_${note.workspace}"
                val isExpanded = expandedNotes[noteKey] == true
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateContentSize(tween(180))
                        .nexaGlassPanel(shape = RoundedCornerShape(12.dp))
                        .clickable { expandedNotes[noteKey] = !isExpanded },
                    color = Color.Transparent
                ) {
                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(note.date, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                                if (!isExpanded) {
                                    Text(
                                        text = note.content,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TextButton(
                                    onClick = {
                                        val parsed = LogicalDayEngine.parseDateOrNull(note.date) ?: LocalDate.now()
                                        onOpenDay(parsed)
                                    },
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                    modifier = Modifier.height(26.dp)
                                ) {
                                    Text("Open Day", style = MaterialTheme.typography.labelSmall)
                                }
                                Icon(
                                    imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                    contentDescription = if (isExpanded) "Collapse note" else "Expand note",
                                    tint = g.subtleText,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        AnimatedVisibility(visible = isExpanded) {
                            Text(
                                text = note.content,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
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
        modifier = modifier.nexaGlassPanel(shape = RoundedCornerShape(14.dp), strong = true, accentBorder = g.neonCyan.copy(alpha = 0.45f)),
        color = Color.Transparent
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = g.neonCyan)
            Text(label, style = MaterialTheme.typography.labelSmall, color = g.subtleText)
        }
    }
}
