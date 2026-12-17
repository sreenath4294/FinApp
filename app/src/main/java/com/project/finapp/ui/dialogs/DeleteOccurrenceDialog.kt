package com.project.finapp.ui.dialogs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.project.finapp.data.model.Frequency
import com.project.finapp.domain.Occurrence
import com.project.finapp.ui.common.freqLabel
import com.project.finapp.ui.common.money
import java.time.format.DateTimeFormatter

private val DATE_FMT = DateTimeFormatter.ofPattern("d MMM yyyy")

// Recurring entries offer "only this date" or "all occurrences".
// One-time entries offer a single delete.
@Composable
fun DeleteOccurrenceDialog(
    occurrence: Occurrence,
    onDeleteThis: () -> Unit,
    onDeleteAll: () -> Unit,
    onDismiss: () -> Unit
) {
    val t = occurrence.source
    val recurring = t.frequency != Frequency.NONE

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        title = { Text("Delete entry?", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("\"${t.category}\" (${money(t.amount)})")
                if (recurring) {
                    Text(
                        "Repeats ${freqLabel(t.frequency).lowercase()}. Choose what to delete:",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    DeleteChoice("Only ${occurrence.date.format(DATE_FMT)}", onDeleteThis)
                    DeleteChoice("All occurrences, past and future", onDeleteAll)
                } else {
                    Text(
                        "This can't be undone.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    DeleteChoice("Delete entry", onDeleteAll)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun DeleteChoice(label: String, onClick: () -> Unit) {
    TextButton(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Text(
            label,
            color = MaterialTheme.colorScheme.error,
            fontWeight = FontWeight.SemiBold
        )
    }
}