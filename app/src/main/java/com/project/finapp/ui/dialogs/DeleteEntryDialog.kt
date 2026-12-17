package com.project.finapp.ui.dialogs

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.project.finapp.data.model.Frequency
import com.project.finapp.data.model.Transaction
import com.project.finapp.ui.common.money

// Shared confirmation for deleting an entry. Recurring entries warn that every occurrence goes.
@Composable
fun DeleteEntryDialog(
    t: Transaction,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val recurring = t.frequency != Frequency.NONE

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        title = { Text("Delete entry?", fontWeight = FontWeight.Bold) },
        text = {
            Text(
                if (recurring) {
                    "\"${t.category}\" (${money(t.amount)}) repeats. Deleting it removes every occurrence, past and future. This can't be undone."
                } else {
                    "\"${t.category}\" (${money(t.amount)}) will be removed. This can't be undone."
                }
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    "Delete",
                    color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.SemiBold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}