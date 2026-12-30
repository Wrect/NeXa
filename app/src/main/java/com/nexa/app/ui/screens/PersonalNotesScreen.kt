package com.nexa.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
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
import com.nexa.app.domain.LogicalDayEngine
import com.nexa.app.domain.PersonalNoteChecklistItem
import com.nexa.app.domain.PersonalNoteUiModel
import com.nexa.app.domain.PersonalNotesFilterState
import com.nexa.app.ui.components.ColorPickerDialog
import com.nexa.app.ui.components.NexaDatePickerField
import com.nexa.app.ui.components.nexaGlassPanel
import com.nexa.app.ui.theme.ColorUtils
import com.nexa.app.ui.theme.LocalNexaGlass
import androidx.compose.material3.Surface
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.UUID

@Composable
fun PersonalNotesScreen(
    notes: List<PersonalNoteUiModel>,
    filter: PersonalNotesFilterState,
    isGridMode: Boolean,
    onUpdateFilter: ((PersonalNotesFilterState) -> PersonalNotesFilterState) -> Unit,
    onToggleGridMode: (Boolean) -> Unit,
    onSaveNote: (
        id: String?,
        title: String,
        body: String,
        checklist: List<PersonalNoteChecklistItem>,
        labelsCsv: String,
        isPinned: Boolean,
        pinnedCalendarDate: String?,
        pinColorHex: String?
    ) -> Unit,
    onToggleChecklistItem: (PersonalNoteUiModel, String) -> Unit,
    onDeleteNote: (String) -> Unit,
    onBack: () -> Unit
) {
    var editingNote by remember { mutableStateOf<PersonalNoteUiModel?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    val expandedNotes = remember { mutableStateMapOf<String, Boolean>() }

    val allLabels = remember(notes) {
        notes.flatMap { it.labels }.distinct().sorted()
    }
    val today = remember { LogicalDayEngine.currentLogicalDate() }

    val filtered = remember(notes, filter, today) {
        notes.filter { note ->
            val q = filter.searchQuery.trim()
            val matchesQuery = q.isEmpty() ||
                note.entity.title.contains(q, ignoreCase = true) ||
                note.decryptedBody.contains(q, ignoreCase = true) ||
                note.labels.any { it.contains(q, ignoreCase = true) }

            val matchesPinned = !filter.calendarPinnedOnly || !note.entity.pinnedCalendarDate.isNullOrBlank()
            val matchesLabel = filter.labelFilter == null || filter.labelFilter in note.labels

            val noteDate = Instant.ofEpochMilli(note.entity.updatedAtEpochMs)
                .atZone(ZoneId.systemDefault())
                .toLocalDate()
            val matchesPeriod = when (filter.period) {
                "TODAY" -> noteDate == today
                "WEEK" -> !noteDate.isBefore(today.minusDays(7))
                "MONTH" -> !noteDate.isBefore(today.minusDays(30))
                "CUSTOM" -> {
                    val start = LogicalDayEngine.parseDateOrNull(filter.customStartDate)
                    val end = LogicalDayEngine.parseDateOrNull(filter.customEndDate)
                    (start == null || !noteDate.isBefore(start)) &&
                        (end == null || !noteDate.isAfter(end))
                }
                else -> true
            }
            matchesQuery && matchesPinned && matchesLabel && matchesPeriod
        }
    }

    val g = LocalNexaGlass.current
    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingNote = null
                    showEditor = true
                },
                containerColor = g.neonCyan,
                contentColor = if (g.isDark) Color(0xFF041320) else Color.White
            ) {
                Icon(Icons.Default.Add, contentDescription = "New Personal Note")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 12.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                    Text(
                        text = "Personal Notes (${filtered.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                IconButton(onClick = { onToggleGridMode(!isGridMode) }) {
                    Icon(
                        imageVector = if (isGridMode) Icons.Default.ViewAgenda else Icons.Default.GridView,
                        contentDescription = "Toggle Grid/List"
                    )
                }
            }

            OutlinedTextField(
                value = filter.searchQuery,
                onValueChange = { q -> onUpdateFilter { it.copy(searchQuery = q) } },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                placeholder = { Text("Search rants, ideas, labels...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(6.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (filter.isActive) {
                    FilterChip(
                        selected = false,
                        onClick = { onUpdateFilter { PersonalNotesFilterState() } },
                        label = { Text("Clear", style = MaterialTheme.typography.labelSmall) },
                        leadingIcon = { Icon(Icons.Default.Clear, contentDescription = null, modifier = Modifier.size(13.dp)) },
                        modifier = Modifier.height(30.dp)
                    )
                }
                listOf("ALL" to "All", "TODAY" to "Today", "WEEK" to "This Week", "MONTH" to "This Month", "CUSTOM" to "Custom Range").forEach { (key, label) ->
                    FilterChip(
                        selected = filter.period == key,
                        onClick = { onUpdateFilter { it.copy(period = key) } },
                        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.height(30.dp)
                    )
                }
                FilterChip(
                    selected = filter.calendarPinnedOnly,
                    onClick = { onUpdateFilter { it.copy(calendarPinnedOnly = !it.calendarPinnedOnly) } },
                    label = { Text("Calendar Pinned", style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier.height(30.dp)
                )
                allLabels.forEach { lbl ->
                    FilterChip(
                        selected = filter.labelFilter == lbl,
                        onClick = {
                            onUpdateFilter { it.copy(labelFilter = if (it.labelFilter == lbl) null else lbl) }
                        },
                        label = { Text("#$lbl", style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.height(30.dp)
                    )
                }
            }

            if (filter.period == "CUSTOM") {
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NexaDatePickerField(
                        label = "From",
                        selectedDate = filter.customStartDate,
                        onDateSelected = { d -> onUpdateFilter { it.copy(customStartDate = d) } },
                        allowClear = true,
                        onClear = { onUpdateFilter { it.copy(customStartDate = null) } },
                        modifier = Modifier.weight(1f)
                    )
                    NexaDatePickerField(
                        label = "To",
                        selectedDate = filter.customEndDate,
                        onDateSelected = { d -> onUpdateFilter { it.copy(customEndDate = d) } },
                        allowClear = true,
                        onClear = { onUpdateFilter { it.copy(customEndDate = null) } },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            if (filtered.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        "No personal notes yet. Tap + to capture ideas, rants, or checklists.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else if (isGridMode) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    contentPadding = PaddingValues(bottom = 112.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    items(filtered, key = { it.entity.id }) { note ->
                        PersonalNoteCard(
                            note = note,
                            isExpanded = expandedNotes[note.entity.id] == true,
                            onToggleExpand = {
                                expandedNotes[note.entity.id] = !(expandedNotes[note.entity.id] ?: false)
                            },
                            onEdit = {
                                editingNote = note
                                showEditor = true
                            },
                            onToggleChecklistItem = { itemId -> onToggleChecklistItem(note, itemId) },
                            onDelete = { onDeleteNote(note.entity.id) }
                        )
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 112.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    items(filtered, key = { it.entity.id }) { note ->
                        PersonalNoteCard(
                            note = note,
                            isExpanded = expandedNotes[note.entity.id] == true,
                            onToggleExpand = {
                                expandedNotes[note.entity.id] = !(expandedNotes[note.entity.id] ?: false)
                            },
                            onEdit = {
                                editingNote = note
                                showEditor = true
                            },
                            onToggleChecklistItem = { itemId -> onToggleChecklistItem(note, itemId) },
                            onDelete = { onDeleteNote(note.entity.id) }
                        )
                    }
                }
            }
        }
    }

    if (showEditor) {
        PersonalNoteEditorDialog(
            existing = editingNote,
            onDismiss = { showEditor = false },
            onSave = { title, body, checklist, labelsCsv, isPinned, pinnedDate, pinColor ->
                onSaveNote(
                    editingNote?.entity?.id,
                    title,
                    body,
                    checklist,
                    labelsCsv,
                    isPinned,
                    pinnedDate,
                    pinColor
                )
                showEditor = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PersonalNoteCard(
    note: PersonalNoteUiModel,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onEdit: () -> Unit,
    onToggleChecklistItem: (String) -> Unit,
    onDelete: () -> Unit
) {
    val formatter = remember {
        DateTimeFormatter.ofPattern("MMM d, HH:mm").withZone(ZoneId.systemDefault())
    }
    val pinColor = ColorUtils.parseHexOrNull(note.entity.pinColorHex)
    val doneChecklist = note.checklist.count { it.isChecked }

    val g = LocalNexaGlass.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(tween(180))
            .nexaGlassPanel(
                shape = RoundedCornerShape(14.dp),
                accentBorder = pinColor ?: if (note.entity.isPinned) g.neonCyan else null
            )
            .clickable(onClick = onToggleExpand),
        color = Color.Transparent
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = note.entity.title.ifBlank { "Untitled Note" },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (note.entity.isPinned) {
                        Icon(
                            Icons.Default.PushPin,
                            contentDescription = "Pinned",
                            tint = g.neonCyan,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Icon(
                        imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = if (isExpanded) "Collapse note" else "Expand note",
                        tint = g.subtleText,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (note.decryptedBody.isNotBlank()) {
                Text(
                    text = note.decryptedBody,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = if (isExpanded) Int.MAX_VALUE else 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (!isExpanded) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    if (note.checklist.isNotEmpty()) {
                        Surface(
                            color = g.neonCyan.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(5.dp),
                            modifier = Modifier.border(0.5.dp, g.neonCyan.copy(alpha = 0.30f), RoundedCornerShape(5.dp))
                        ) {
                            Text(
                                text = "Checklist $doneChecklist/${note.checklist.size}",
                                style = MaterialTheme.typography.labelSmall,
                                color = g.neonCyan,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                    if (!note.entity.pinnedCalendarDate.isNullOrBlank()) {
                        Text(
                            text = "Pinned ${note.entity.pinnedCalendarDate}",
                            style = MaterialTheme.typography.labelSmall,
                            color = pinColor ?: MaterialTheme.colorScheme.secondary
                        )
                    }
                    note.labels.take(3).forEach { lbl ->
                        Text(
                            text = "#$lbl",
                            style = MaterialTheme.typography.labelSmall,
                            color = g.neonCyan
                        )
                    }
                }
            }

            AnimatedVisibility(visible = isExpanded) {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    note.checklist.forEach { item ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onToggleChecklistItem(item.id) }
                        ) {
                            Checkbox(
                                checked = item.isChecked,
                                onCheckedChange = { onToggleChecklistItem(item.id) },
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = item.text,
                                style = MaterialTheme.typography.bodySmall,
                                textDecoration = if (item.isChecked) TextDecoration.LineThrough else TextDecoration.None
                            )
                        }
                    }

                    if (!note.entity.pinnedCalendarDate.isNullOrBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(pinColor ?: MaterialTheme.colorScheme.secondary)
                            )
                            Text(
                                text = "Pinned to ${note.entity.pinnedCalendarDate}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }

                    if (note.labels.isNotEmpty()) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            note.labels.forEach { lbl ->
                                Text(
                                    text = "#$lbl",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = g.neonCyan
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Edited ${formatter.format(Instant.ofEpochMilli(note.entity.updatedAtEpochMs))}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row {
                            IconButton(onClick = onEdit, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit Note", modifier = Modifier.size(16.dp))
                            }
                            IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete", modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PersonalNoteEditorDialog(
    existing: PersonalNoteUiModel?,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        body: String,
        checklist: List<PersonalNoteChecklistItem>,
        labelsCsv: String,
        isPinned: Boolean,
        pinnedCalendarDate: String?,
        pinColorHex: String?
    ) -> Unit
) {
    var title by remember { mutableStateOf(existing?.entity?.title ?: "") }
    var body by remember { mutableStateOf(existing?.decryptedBody ?: "") }
    var labelsCsv by remember { mutableStateOf(existing?.entity?.labelsCsv ?: "") }
    var isPinned by remember { mutableStateOf(existing?.entity?.isPinned ?: false) }
    var pinnedCalendarDate by remember { mutableStateOf(existing?.entity?.pinnedCalendarDate) }
    var pinColorHex by remember { mutableStateOf(existing?.entity?.pinColorHex ?: "#0284C7") }
    var showColorPicker by remember { mutableStateOf(false) }

    val checklist = remember {
        mutableStateListOf<PersonalNoteChecklistItem>().apply {
            addAll(existing?.checklist.orEmpty())
        }
    }
    var newCheckText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "New Personal Note" else "Edit Personal Note") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it },
                    label = { Text("Note / Rant / Idea") },
                    minLines = 3,
                    maxLines = 8,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = labelsCsv,
                    onValueChange = { labelsCsv = it },
                    label = { Text("Labels (comma separated)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Pin to top")
                    Checkbox(checked = isPinned, onCheckedChange = { isPinned = it })
                }
                NexaDatePickerField(
                    label = "Pin to Calendar Date",
                    selectedDate = pinnedCalendarDate,
                    onDateSelected = { pinnedCalendarDate = it },
                    allowClear = true,
                    onClear = { pinnedCalendarDate = null }
                )
                if (!pinnedCalendarDate.isNullOrBlank()) {
                    OutlinedButton(
                        onClick = { showColorPicker = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Calendar Pin Color: $pinColorHex")
                    }
                }
                Text("Checklist (${checklist.size})", style = MaterialTheme.typography.labelMedium)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = newCheckText,
                        onValueChange = { newCheckText = it },
                        label = { Text("Checklist item") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        enabled = newCheckText.isNotBlank(),
                        onClick = {
                            checklist += PersonalNoteChecklistItem(
                                id = UUID.randomUUID().toString(),
                                text = newCheckText.trim(),
                                isChecked = false
                            )
                            newCheckText = ""
                        }
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Add checklist item")
                    }
                }
                checklist.forEachIndexed { idx, item ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("• ${item.text}", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                        IconButton(onClick = { checklist.removeAt(idx) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete item")
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(
                    title,
                    body,
                    checklist.toList(),
                    labelsCsv,
                    isPinned,
                    pinnedCalendarDate,
                    if (pinnedCalendarDate.isNullOrBlank()) null else pinColorHex
                )
            }) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )

    if (showColorPicker) {
        ColorPickerDialog(
            title = "Calendar Pin Color",
            initialHex = pinColorHex,
            allowClear = false,
            onDismiss = { showColorPicker = false },
            onSelect = { hex ->
                if (hex != null) pinColorHex = hex
                showColorPicker = false
            }
        )
    }
}
