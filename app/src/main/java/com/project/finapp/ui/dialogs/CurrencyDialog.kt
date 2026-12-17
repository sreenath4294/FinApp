package com.project.finapp.ui.dialogs

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.project.finapp.config.CURRENCY_OPTIONS

private const val OTHER = "__other__"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CurrencyDialog(current: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    val isPreset = CURRENCY_OPTIONS.any { it.symbol == current }
    var selected by remember { mutableStateOf(if (isPreset) current else OTHER) }
    var custom by remember { mutableStateOf(if (isPreset) "" else current) }
    var expanded by remember { mutableStateOf(false) }

    val shownLabel = if (selected == OTHER) {
        "Other"
    } else {
        CURRENCY_OPTIONS.first { it.symbol == selected }.let { "${it.symbol}  ${it.label}" }
    }
    val result = if (selected == OTHER) custom.trim() else selected

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        title = { Text("Currency", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ExposedDropdownMenuBox(
                    expanded = expanded,
                    onExpandedChange = { expanded = it }
                ) {
                    OutlinedTextField(
                        value = shownLabel,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Currency") },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
                        },
                        modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false }
                    ) {
                        CURRENCY_OPTIONS.forEach { opt ->
                            DropdownMenuItem(
                                text = { Text("${opt.symbol}  ${opt.label}") },
                                onClick = {
                                    selected = opt.symbol
                                    expanded = false
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Other") },
                            onClick = {
                                selected = OTHER
                                expanded = false
                            }
                        )
                    }
                }

                if (selected == OTHER) {
                    OutlinedTextField(
                        value = custom,
                        onValueChange = { custom = it.take(4) },
                        label = { Text("Symbol (e.g. ₺, ₩)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            TextButton(enabled = result.isNotEmpty(), onClick = { onSave(result) }) {
                Text("Save", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}