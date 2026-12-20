package com.nexa.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexa.app.data.db.PersonalNoteEntity
import com.nexa.app.domain.LogicalDayEngine
import com.nexa.app.domain.NoteTimeFilter
import com.nexa.app.domain.PersonalNoteChecklistItem
import com.nexa.app.ui.components.ColorPickerDialog
import com.nexa.app.ui.components.CompactBadge
import com.nexa.app.ui.components.formatEpochTimestamp
import com.nexa.app.ui.components.formatPrettyDate
import com.nexa.app.ui.theme.LocalNexaColors
import com.nexa.app.ui.theme.NexaColorUtils
import com.nexa.app.ui.viewmodel.NexaUiState
import com.nexa.app.ui.viewmodel.NexaViewModel
import com.nexa.app.ui.viewmodel.PersonalNotesFilterState
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

private val noteJson = Json { ignoreUnknownKeys = true }

private fun decodeChecklist(raw: String): List<PersonalNoteChecklistItem> = try {
    if (raw.isBlank() || raw == "[]") emptyList()
    else noteJson.decodeFromString<List<PersonalNoteChecklistItem>>(raw)
} catch (_: Exception) {
    emptyList()
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PersonalNotesScreen(
    uiState: NexaUiState,
    filter: PersonalNotesFilterState,
    viewModel: NexaViewModel,
    onClose: () -> Unit
) {
    val nexa = LocalNexaColors.current
    val isGrid = uiState.settings.personalNotesGridView
    var editingNote by remember { mutableStateOf<PersonalNoteEntity?>(null) }
    var showEditor by remember { mutableStateOf(false) }

    val allLabels = remember(uiState.personalNotes) {
        uiState.personalNotes
            .flatMap { it.labelsCsv.split(",") }
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .sorted()
    }

    val filteredNotes = remember(uiState.personalNotes, filter) {
        val today = LogicalDayEngine.currentLogicalDate()
        uiState.personalNotes.filter { note ->
            if (filter.onlyCalendarPinned && note.pinnedCalendarDate.isNullOrBlank()) return@filter false
            if (!filter.labelFilter.isNullOrBlank()) {
                val labels = note.labelsCsv.split(",").map { it.trim() }
                if (labels.none { it.equals(filter.labelFilter, ignoreCase = true) }) return@filter false
            }
            if (!filter.colorFilter.isNullOrBlank() && !note.pinColorHex.equals(filter.colorFilter, ignoreCase = true)) {
                return@filter false
            }
            if (filter.searchQuery.isNotBlank()) {
                val q = filter.searchQuery.trim().lowercase()
                val hay = "${note.title} ${note.body} ${note.labelsCsv} ${note.checklistJson} ${note.pinnedCalendarDate ?: ""}".lowercase()
                if (!hay.contains(q)) return@filter false
            }

            val noteDate = Instant.ofEpochMilli(note.updatedAtEpochMs)
                .atZone(ZoneId.systemDefault()).toLocalDate()
            when (filter.timeFilter) {
                NoteTimeFilter.ALL -> true
                NoteTimeFilter.TODAY -> noteDate == today
                NoteTimeFilter.THIS_WEEK -> !noteDate.isBefore(today.minusDays(6))
                NoteTimeFilter.THIS_MONTH -> noteDate.year == today.year && noteDate.month == today.month
                NoteTimeFilter.CUSTOM -> {
                    val s = LogicalDayEngine.parseDate(filter.customStartDate)
                    val e = LogicalDayEngine.parseDate(filter.customEndDate)
                    (s == null || !noteDate.isBefore(s)) && (e == null || !noteDate.isAfter(e))
                }
            }
        }
    }

    Scaffold(
        containerColor = nexa.pageBg,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Personal Notes", style = MaterialTheme.typography.titleMedium)
                        Text("Standalone · Isolated from Daily Notes", fontSize = 11.sp, color = nexa.textMuted)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onClose) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.togglePersonalNotesLayout() }) {
                        Icon(
                            if (isGrid) Icons.Default.ViewAgenda else Icons.Default.GridView,
                            contentDescription = "Toggle List / Grid"
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { editingNote = null; showEditor = true }) {
                Icon(Icons.Default.Add, contentDescription = "Quick Add Note")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Search bar
            OutlinedTextField(
                value = filter.searchQuery,
                onValueChange = { q -> viewModel.updateNotesFilter { it.copy(searchQuery = q) } },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                placeholder = { Text("Search rants, ideas, checklists, labels...", fontSize = 13.sp) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            // Unified Top Filter Tabs for Personal Notes
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (filter.hasActiveFilter) {
                    FilterChip(
                        selected = true,
                        onClick = { viewModel.clearNotesFilter() },
                        label = { Text("Clear", fontSize = 11.sp) },
                        leadingIcon = { Icon(Icons.Default.Clear, contentDescription = null, modifier = Modifier.size(14.dp)) }
                    )
                }
                NoteTimeFilter.entries.forEach { tf ->
                    FilterChip(
                        selected = filter.timeFilter == tf,
                        onClick = { viewModel.updateNotesFilter { it.copy(timeFilter = tf) } },
                        label = { Text(tf.label, fontSize = 11.sp) }
                    )
                }
                FilterChip(
                    selected = filter.onlyCalendarPinned,
                    onClick = { viewModel.updateNotesFilter { it.copy(onlyCalendarPinned = !it.onlyCalendarPinned) } },
                    label = { Text("Calendar Pinned", fontSize = 11.sp) }
                )
                allLabels.forEach { lbl ->
                    FilterChip(
                        selected = filter.labelFilter == lbl,
                        onClick = { viewModel.updateNotesFilter { it.copy(labelFilter = if (it.labelFilter == lbl) null else lbl) } },
                        label = { Text("#$lbl", fontSize = 11.sp) }
                    )
                }
            }

            if (filter.timeFilter == NoteTimeFilter.CUSTOM) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = filter.customStartDate,
                        onValueChange = { v -> viewModel.updateNotesFilter { it.copy(customStartDate = v) } },
                        label = { Text("From YYYY-MM-DD") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = filter.customEndDate,
                        onValueChange = { v -> viewModel.updateNotesFilter { it.copy(customEndDate = v) } },
                        label = { Text("To YYYY-MM-DD") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (filteredNotes.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = nexa.cardBg,
                    border = BorderStroke(1.dp, nexa.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("No Personal Notes yet", fontWeight = FontWeight.SemiBold, color = nexa.textMuted)
                        Text("Capture quick ideas, checklists, future plans, or pin notes to calendar dates.", fontSize = 12.sp, color = nexa.textDim)
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (isGrid) {
                        items(filteredNotes.chunked(2)) { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                pair.forEach { note ->
                                    Box(modifier = Modifier.weight(1f)) {
                                        PersonalNoteCard(
                                            note = note,
                                            onClick = { editingNote = note; showEditor = true },
                                            onToggleChecklistItem = { itemId ->
                                                val updated = decodeChecklist(note.checklistJson).map {
                                                    if (it.id == itemId) it.copy(checked = !it.checked) else it
                                                }
                                                viewModel.savePersonalNote(note.copy(checklistJson = noteJson.encodeToString(updated)))
                                            }
                                        )
                                    }
                                }
                                if (pair.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    } else {
                        items(filteredNotes, key = { it.id }) { note ->
                            PersonalNoteCard(
                                note = note,
                                onClick = { editingNote = note; showEditor = true },
                                onToggleChecklistItem = { itemId ->
                                    val updated = decodeChecklist(note.checklistJson).map {
                                        if (it.id == itemId) it.copy(checked = !it.checked) else it
                                    }
                                    viewModel.savePersonalNote(note.copy(checklistJson = noteJson.encodeToString(updated)))
                                }
                            )
                        }
                    }
                    item { Spacer(Modifier.height(78.dp)) }
                }
            }
        }
    }

    if (showEditor) {
        PersonalNoteEditorDialog(
            existing = editingNote,
            onDismiss = { showEditor = false; editingNote = null },
            onSave = { note ->
                viewModel.savePersonalNote(note)
                showEditor = false
                editingNote = null
            },
            onDelete = { id ->
                viewModel.deletePersonalNote(id)
                showEditor = false
                editingNote = null
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PersonalNoteCard(
    note: PersonalNoteEntity,
    onClick: () -> Unit,
    onToggleChecklistItem: (String) -> Unit
) {
    val nexa = LocalNexaColors.current
    val fill = note.pinColorHex?.let { NexaColorUtils.parseHexColor(it) }
    val bg = fill ?: nexa.cardBg
    val fg = if (fill != null) NexaColorUtils.readableForeground(fill) else MaterialTheme.colorScheme.onSurface
    val muted = if (fill != null) NexaColorUtils.readableMutedForeground(fill) else nexa.textMuted
    val checklist = remember(note.checklistJson) { decodeChecklist(note.checklistJson) }
    val labels = remember(note.labelsCsv) { note.labelsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() } }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = bg,
        border = BorderStroke(1.dp, if (note.isPinned) MaterialTheme.colorScheme.primary else nexa.border),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (note.title.isNotBlank()) {
                    Text(
                        text = note.title,
                        color = fg,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    Text("Quick Note", color = muted, fontSize = 11.5.sp, modifier = Modifier.weight(1f))
                }
                if (note.isPinned) {
                    Icon(Icons.Default.PushPin, contentDescription = "Pinned", tint = fg, modifier = Modifier.size(14.dp))
                }
            }

            if (note.body.isNotBlank()) {
                Text(
                    text = note.body,
                    color = fg.copy(alpha = 0.9f),
                    fontSize = 12.5.sp,
                    maxLines = 6,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (checklist.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    checklist.take(5).forEach { item ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.clickable { onToggleChecklistItem(item.id) }
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(if (item.checked) MaterialTheme.colorScheme.primary else Color.Transparent)
                                    .border(1.dp, fg.copy(alpha = 0.6f), RoundedCornerShape(3.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (item.checked) Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(10.dp))
                            }
                            Text(
                                text = item.text,
                                fontSize = 12.sp,
                                color = if (item.checked) muted else fg,
                                textDecoration = if (item.checked) TextDecoration.LineThrough else TextDecoration.None
                            )
                        }
                    }
                }
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (!note.pinnedCalendarDate.isNullOrBlank()) {
                    CompactBadge(
                        text = "Cal: ${formatPrettyDate(note.pinnedCalendarDate)}",
                        containerColor = Color.Black.copy(alpha = 0.22f),
                        contentColor = fg
                    )
                }
                labels.forEach { lbl ->
                    CompactBadge(
                        text = "#$lbl",
                        containerColor = Color.Black.copy(alpha = 0.16f),
                        contentColor = fg
                    )
                }
            }

            Text(
                text = "Edited ${formatEpochTimestamp(note.updatedAtEpochMs)}",
                fontSize = 10.sp,
                color = muted
            )
        }
    }
}

@Composable
private fun PersonalNoteEditorDialog(
    existing: PersonalNoteEntity?,
    onDismiss: () -> Unit,
    onSave: (PersonalNoteEntity) -> Unit,
    onDelete: (String) -> Unit
) {
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var body by remember { mutableStateOf(existing?.body ?: "") }
    var labelsCsv by remember { mutableStateOf(existing?.labelsCsv ?: "") }
    var isPinned by remember { mutableStateOf(existing?.isPinned ?: false) }
    var pinnedCalDate by remember { mutableStateOf(existing?.pinnedCalendarDate ?: "") }
    var pinColorHex by remember { mutableStateOf(existing?.pinColorHex) }
    val checklist = remember {
        mutableStateListOf<PersonalNoteChecklistItem>().apply {
            existing?.let { addAll(decodeChecklist(it.checklistJson)) }
        }
    }
    var newCheckItem by remember { mutableStateOf("") }
    var showColorPicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "New Personal Note" else "Edit Personal Note") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 470.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title (Optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Note Body / Rants / Future Ideas") }, minLines = 3, modifier = Modifier.fillMaxWidth())

                Text("Inline Checklist", style = MaterialTheme.typography.labelMedium)
                checklist.forEachIndexed { idx, item ->
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text("• ${item.text}", fontSize = 12.5.sp, modifier = Modifier.weight(1f))
                        IconButton(onClick = { checklist.removeAt(idx) }, modifier = Modifier.size(26.dp)) {
                            Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(15.dp))
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(value = newCheckItem, onValueChange = { newCheckItem = it }, label = { Text("Add checklist item") }, singleLine = true, modifier = Modifier.weight(1f))
                    IconButton(onClick = {
                        if (newCheckItem.isNotBlank()) {
                            checklist.add(PersonalNoteChecklistItem("ci_${UUID.randomUUID()}", newCheckItem.trim(), false))
                            newCheckItem = ""
                        }
                    }) { Icon(Icons.Default.Add, contentDescription = "Add") }
                }

                OutlinedTextField(value = labelsCsv, onValueChange = { labelsCsv = it }, label = { Text("Labels / Tags (comma-separated)") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Pin to top of Notes", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = isPinned, onCheckedChange = { isPinned = it })
                }

                OutlinedTextField(
                    value = pinnedCalDate,
                    onValueChange = { pinnedCalDate = it },
                    label = { Text("Pin to Calendar Date (Optional YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Card & Calendar Pin Color", style = MaterialTheme.typography.bodyMedium)
                    OutlinedButton(onClick = { showColorPicker = true }) {
                        Text(pinColorHex ?: "Default")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val nowMs = System.currentTimeMillis()
                    onSave(
                        PersonalNoteEntity(
                            id = existing?.id ?: "pn_${UUID.randomUUID()}",
                            title = title.trim(),
                            body = body,
                            checklistJson = noteJson.encodeToString(checklist.toList()),
                            labelsCsv = labelsCsv.trim(),
                            isPinned = isPinned,
                            pinnedCalendarDate = pinnedCalDate.trim().takeIf { LogicalDayEngine.parseDate(it) != null },
                            pinColorHex = pinColorHex,
                            createdAtEpochMs = existing?.createdAtEpochMs ?: nowMs,
                            updatedAtEpochMs = nowMs
                        )
                    )
                },
                enabled = title.isNotBlank() || body.isNotBlank() || checklist.isNotEmpty()
            ) { Text("Save") }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (existing != null) {
                    TextButton(onClick = { onDelete(existing.id) }) {
                        Text("Delete", color = LocalNexaColors.current.coral)
                    }
                }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        }
    )

    if (showColorPicker) {
        ColorPickerDialog(
            title = "Note & Calendar Pin Color",
            initialHex = pinColorHex,
            onDismiss = { showColorPicker = false },
            onSelect = {
                pinColorHex = it
                showColorPicker = false
            }
        )
    }
}
