package com.nexa.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexa.app.data.repository.UncheckedAlertSummary
import com.nexa.app.ui.theme.LocalNexaColors

@Composable
fun ReviewPopupDialog(
    summary: UncheckedAlertSummary,
    onReviewNow: () -> Unit,
    onDismiss: () -> Unit
) {
    val nexa = LocalNexaColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Unchecked Review · ${formatPrettyDate(summary.logicalDate)}") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "Review reminder only (streaks & badges are never affected). Empty/Unscheduled tasks are excluded.",
                    fontSize = 12.sp,
                    color = nexa.textMuted
                )
                if (summary.totalCount == 0) {
                    Text("All scheduled tasks and goals for ${summary.logicalDate} are complete!", fontWeight = FontWeight.SemiBold)
                } else {
                    if (summary.uncheckedTasks.isNotEmpty()) {
                        Text("Unchecked Tasks (${summary.uncheckedTasks.size})", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        summary.uncheckedTasks.forEach { t ->
                            Text("• [${t.workspace}] ${t.title}", fontSize = 12.5.sp)
                        }
                    }
                    if (summary.uncheckedGoals.isNotEmpty()) {
                        HorizontalDivider()
                        Text("Pending Goals (${summary.uncheckedGoals.size})", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        summary.uncheckedGoals.forEach { g ->
                            Text("• ${g.title} (Due ${formatPrettyDate(g.targetDate)})", fontSize = 12.5.sp)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onReviewNow) { Text("Review Now") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Dismiss") }
        }
    )
}
