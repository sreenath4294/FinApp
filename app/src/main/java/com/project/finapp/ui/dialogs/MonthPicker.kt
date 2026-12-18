package com.project.finapp.ui.dialogs

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.project.finapp.domain.label
import java.time.Month
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

// A button showing a month. Tapping it opens the month picker.
// With allowClear, the picker can return null to clear the value.
@Composable
fun MonthField(
    label: String,
    value: YearMonth?,
    onValueChange: (YearMonth?) -> Unit,
    enabled: Boolean = true,
    allowClear: Boolean = false
) {
    var open by remember { mutableStateOf(false) }

    OutlinedButton(
        onClick = { open = true },
        enabled = enabled,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(if (value == null) "$label: select" else "$label: ${value.label()}")
    }

    if (open) {
        MonthPickerDialog(
            title = label,
            selected = value,
            allowClear = allowClear,
            onDismiss = { open = false },
            onPick = {
                onValueChange(it)
                open = false
            }
        )
    }
}

@Composable
fun MonthPickerDialog(
    title: String,
    selected: YearMonth?,
    allowClear: Boolean,
    onDismiss: () -> Unit,
    onPick: (YearMonth?) -> Unit
) {
    var year by remember { mutableStateOf(selected?.year ?: YearMonth.now().year) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { year -= 1 }) { Text("‹ Prev") }
                    Text(
                        year.toString(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { year += 1 }) { Text("Next ›") }
                }
                (1..12).chunked(3).forEach { row ->
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        row.forEach { m ->
                            val ym = YearMonth.of(year, m)
                            val monthText = Month.of(m).getDisplayName(TextStyle.SHORT, Locale.getDefault())
                            if (ym == selected) {
                                Button(onClick = { onPick(ym) }, modifier = Modifier.weight(1f)) {
                                    Text(monthText)
                                }
                            } else {
                                OutlinedButton(onClick = { onPick(ym) }, modifier = Modifier.weight(1f)) {
                                    Text(monthText)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (allowClear) {
                TextButton(onClick = { onPick(null) }) { Text("Clear") }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}