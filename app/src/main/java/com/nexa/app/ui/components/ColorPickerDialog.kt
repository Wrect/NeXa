package com.nexa.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.nexa.app.ui.theme.ColorUtils

val NEXA_CURATED_SWATCHES = listOf(
    "#2563EB", "#0284C7", "#0D9488", "#16A34A",
    "#65A30D", "#CA8A04", "#FF6B00", "#EA580C",
    "#DC2626", "#E11D48", "#9333EA", "#7C3AED",
    "#4F46E5", "#475569", "#1E293B", "#0F172A"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ColorPickerDialog(
    title: String,
    initialHex: String?,
    allowClear: Boolean = true,
    onDismiss: () -> Unit,
    onSelect: (String?) -> Unit
) {
    var hexText by remember { mutableStateOf(initialHex ?: "#2563EB") }
    val previewColor = ColorUtils.parseHexOrNull(hexText) ?: MaterialTheme.colorScheme.primary
    val previewContent = ColorUtils.contrastContentColor(previewColor)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(previewColor),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Readable Contrast Preview",
                        color = previewContent,
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    NEXA_CURATED_SWATCHES.forEach { swatch ->
                        val c = ColorUtils.parseHex(swatch, Color.Gray)
                        val selected = hexText.equals(swatch, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(c)
                                .border(
                                    width = if (selected) 3.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable { hexText = swatch }
                        )
                    }
                }

                OutlinedTextField(
                    value = hexText,
                    onValueChange = { hexText = it.take(9) },
                    label = { Text("Hex Color (#RRGGBB)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (allowClear) {
                    TextButton(onClick = { onSelect(null) }) {
                        Text("Clear Fill")
                    }
                }
                TextButton(onClick = {
                    val valid = ColorUtils.parseHexOrNull(hexText)
                    if (valid != null) {
                        val normalized = if (hexText.startsWith("#")) hexText else "#$hexText"
                        onSelect(normalized.uppercase())
                    }
                }) {
                    Text("Apply")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
