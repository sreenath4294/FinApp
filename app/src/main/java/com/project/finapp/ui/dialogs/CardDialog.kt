package com.project.finapp.ui.dialogs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.project.finapp.data.model.CreditCard
import com.project.finapp.ui.common.LocalCurrency
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.UUID

private val DATE_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM yyyy")

private fun Double.plainText(): String =
    if (this % 1.0 == 0.0) toLong().toString() else toString()

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CardDialog(
    initial: CreditCard? = null,
    onDismiss: () -> Unit,
    onSave: (CreditCard) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var bank by remember { mutableStateOf(initial?.bank ?: "") }
    var last4 by remember { mutableStateOf(initial?.last4 ?: "") }
    var limit by remember { mutableStateOf(initial?.creditLimit?.plainText() ?: "") }
    var statement by remember { mutableStateOf(initial?.statementDay?.toString() ?: "") }
    var due by remember { mutableStateOf(initial?.dueDay?.toString() ?: "") }
    var outstanding by remember { mutableStateOf(initial?.outstandingAmount?.plainText() ?: "0") }
    var asOf by remember {
        mutableStateOf(initial?.outstandingAsOfEpochDay ?: LocalDate.now().toEpochDay())
    }
    var showPicker by remember { mutableStateOf(false) }

    val limitVal = limit.toDoubleOrNull()?.takeIf { it > 0 }
    val statementVal = statement.toIntOrNull()?.takeIf { it in 1..28 }
    val dueVal = due.toIntOrNull()?.takeIf { it in 1..28 }
    val outVal = outstanding.toDoubleOrNull()?.takeIf { it >= 0 }
    val last4Ok = last4.isEmpty() || last4.length == 4
    val valid = name.isNotBlank() && limitVal != null && statementVal != null &&
            dueVal != null && outVal != null && last4Ok

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        title = {
            Text(
                if (initial == null) "New credit card" else "Edit credit card",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Card name (e.g. Regalia, Amazon Pay)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = bank,
                    onValueChange = { bank = it },
                    label = { Text("Bank (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = last4,
                    onValueChange = { last4 = it.filter(Char::isDigit).take(4) },
                    label = { Text("Last 4 digits (optional)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    isError = !last4Ok,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = limit,
                    onValueChange = { limit = it },
                    label = { Text("Credit limit") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = statement,
                    onValueChange = { statement = it.filter(Char::isDigit).take(2) },
                    label = { Text("Statement date (day of month, 1 to 28)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = due,
                    onValueChange = { due = it.filter(Char::isDigit).take(2) },
                    label = { Text("Payment due date (day of month, 1 to 28)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    "Payment is due on the due day of the month after each statement.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = outstanding,
                    onValueChange = { outstanding = it },
                    label = { Text("Outstanding balance now (optional)") },
                    prefix = { Text(LocalCurrency.current) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    "Outstanding as of",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(
                    onClick = { showPicker = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(LocalDate.ofEpochDay(asOf).format(DATE_FMT))
                }
                Text(
                    "After you pay the bill, edit the card and enter the remaining outstanding and today's date.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = valid,
                onClick = {
                    val lim = limitVal ?: return@TextButton
                    val st = statementVal ?: return@TextButton
                    val du = dueVal ?: return@TextButton
                    val out = outVal ?: return@TextButton
                    onSave(
                        CreditCard(
                            id = initial?.id ?: UUID.randomUUID().toString(),
                            name = name.trim(),
                            bank = bank.trim(),
                            last4 = last4,
                            creditLimit = lim,
                            statementDay = st,
                            dueDay = du,
                            outstandingAmount = out,
                            outstandingAsOfEpochDay = asOf
                        )
                    )
                }
            ) {
                Text("Save", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )

    if (showPicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = LocalDate.ofEpochDay(asOf)
                .atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { ms ->
                        asOf = Instant.ofEpochMilli(ms)
                            .atZone(ZoneOffset.UTC).toLocalDate().toEpochDay()
                    }
                    showPicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}