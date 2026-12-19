package com.project.finapp.ui.dialogs

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.project.finapp.data.model.BankAccount
import com.project.finapp.data.model.Category
import com.project.finapp.data.model.CreditCard
import com.project.finapp.data.model.Direction
import com.project.finapp.data.model.Frequency
import com.project.finapp.data.model.Loan
import com.project.finapp.data.model.Transaction
import com.project.finapp.data.model.TransactionType
import com.project.finapp.domain.LOAN_CATEGORY_PREFIX
import com.project.finapp.domain.toLocalDate
import com.project.finapp.domain.toStartOfDayMillis
import com.project.finapp.ui.common.LocalCurrency
import com.project.finapp.ui.common.freqLabel
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

private val DATE_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE, d MMM yyyy")

private fun Double.plainText(): String =
    if (this % 1.0 == 0.0) toLong().toString() else toString()

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun AddTransactionDialog(
    initial: Transaction? = null,
    types: List<TransactionType>,
    categories: List<Category>,
    loans: List<Loan> = emptyList(),
    cards: List<CreditCard> = emptyList(),
    accounts: List<BankAccount> = emptyList(),
    onAdvance: ((Loan, Transaction) -> Unit)? = null,
    onDismiss: () -> Unit,
    onSave: (Transaction) -> Unit
) {
    val editing = initial != null
    val canAdvance = !editing && onAdvance != null && loans.isNotEmpty()
    val defaultType = if (types.any { it.id == TransactionType.EXPENSE }) {
        TransactionType.EXPENSE
    } else {
        types.first().id
    }

    var type by remember { mutableStateOf(initial?.type ?: defaultType) }
    var freq by remember { mutableStateOf(initial?.frequency ?: Frequency.NONE) }
    var amount by remember { mutableStateOf(initial?.amount?.plainText() ?: "") }
    var category by remember { mutableStateOf(initial?.category ?: "") }
    var note by remember { mutableStateOf(initial?.note ?: "") }
    var date by remember { mutableStateOf(initial?.date ?: System.currentTimeMillis()) }
    var accountId by remember { mutableStateOf(initial?.accountId) }
    var cardId by remember { mutableStateOf(initial?.cardId) }
    var advanceOn by remember { mutableStateOf(false) }
    var advanceLoanId by remember { mutableStateOf<String?>(null) }

    val typeObj = types.firstOrNull { it.id == type }
    val isPayment = type == TransactionType.CARD_PAYMENT
    val isIn = typeObj?.direction == Direction.IN
    val canUseCard = type == TransactionType.EXPENSE
    val hasSources = accounts.isNotEmpty() || (canUseCard && cards.isNotEmpty())

    val parsed = amount.toDoubleOrNull()
    val selectedLoan = loans.firstOrNull { it.id == advanceLoanId }
    val paymentReady = !isPayment || (cardId != null && accountId != null)
    val valid = parsed != null && parsed > 0 &&
            (!advanceOn || selectedLoan != null) && paymentReady

    val suggestions = remember(type, categories) {
        categories.filter { it.typeId == type }.map { it.name }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        title = {
            Text(
                when {
                    advanceOn -> "Loan advance payment"
                    isPayment -> "Credit card payment"
                    editing -> "Edit entry"
                    else -> "New entry"
                },
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                if (canAdvance) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Loan advance payment", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                "Records a prepayment against a loan. It reduces the loan's outstanding and your balance on this date. A future date is scheduled.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = advanceOn,
                            onCheckedChange = {
                                advanceOn = it
                                if (it && advanceLoanId == null) advanceLoanId = loans.first().id
                            }
                        )
                    }
                    if (advanceOn) {
                        Text(
                            "Loan",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            loans.forEach { l ->
                                FilterChip(
                                    selected = advanceLoanId == l.id,
                                    onClick = { advanceLoanId = l.id },
                                    label = { Text(l.name) }
                                )
                            }
                        }
                    }
                }

                if (!advanceOn) {
                    Text(
                        "Type",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        types.forEach { t ->
                            FilterChip(
                                selected = type == t.id,
                                onClick = { type = t.id },
                                label = { Text(t.name) }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = { Text("Amount") },
                    prefix = { Text(LocalCurrency.current) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Card bill payment: choose the card being paid and the account paying it
                if (!advanceOn && isPayment) {
                    Text(
                        "Credit card to pay",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (cards.isEmpty()) {
                        Text(
                            "Add a credit card first in Home → Credit cards.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        cards.forEach { c ->
                            FilterChip(
                                selected = cardId == c.id,
                                onClick = { cardId = c.id },
                                label = { Text(c.name) }
                            )
                        }
                    }
                    Text(
                        "Paid from account",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (accounts.isEmpty()) {
                        Text(
                            "Add a bank account first in Home → Bank accounts.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        accounts.forEach { a ->
                            FilterChip(
                                selected = accountId == a.id,
                                onClick = { accountId = a.id },
                                label = { Text(a.name) }
                            )
                        }
                    }
                } else if (!advanceOn && hasSources) {
                    // Regular entry: cash, an account, or (for expenses) a card
                    Text(
                        if (isIn) "Received in" else "Paid from",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = accountId == null && cardId == null,
                            onClick = {
                                accountId = null
                                cardId = null
                            },
                            label = { Text("Cash / other") }
                        )
                        accounts.forEach { a ->
                            FilterChip(
                                selected = accountId == a.id,
                                onClick = {
                                    accountId = a.id
                                    cardId = null
                                },
                                label = { Text(a.name) }
                            )
                        }
                        if (canUseCard) {
                            cards.forEach { c ->
                                FilterChip(
                                    selected = cardId == c.id,
                                    onClick = {
                                        cardId = c.id
                                        accountId = null
                                    },
                                    label = { Text(c.name) }
                                )
                            }
                        }
                    }
                }

                if (!advanceOn && !isPayment) {
                    OutlinedTextField(
                        value = category,
                        onValueChange = { category = it },
                        label = { Text("Category") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (suggestions.isNotEmpty()) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            suggestions.forEach { s ->
                                FilterChip(
                                    selected = category == s,
                                    onClick = { category = s },
                                    label = { Text(s) }
                                )
                            }
                        }
                    } else {
                        val typeName = typeObj?.name ?: "this type"
                        Text(
                            "No categories saved for $typeName yet. Add them in Settings → Categories.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    if (advanceOn) "Advance date" else "Date",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                DatePickerField(dateMillis = date, onDateChange = { date = it })

                if (!advanceOn && !isPayment) {
                    Text(
                        if (freq == Frequency.NONE) "One-time entry, dated on the day you pick"
                        else "Repeats starting on the date you pick",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "Repeats",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Frequency.entries.forEach { f ->
                            FilterChip(
                                selected = freq == f,
                                onClick = { freq = f },
                                label = { Text(freqLabel(f)) }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = valid,
                onClick = {
                    val amt = parsed ?: return@TextButton
                    val loanSel = selectedLoan
                    when {
                        advanceOn && loanSel != null && onAdvance != null -> {
                            onAdvance(
                                loanSel,
                                Transaction(
                                    type = TransactionType.EXPENSE,
                                    amount = amt,
                                    category = LOAN_CATEGORY_PREFIX + loanSel.name,
                                    note = note.ifBlank { "Advance payment" },
                                    date = date
                                )
                            )
                        }
                        isPayment -> {
                            val card = cards.firstOrNull { it.id == cardId }
                            onSave(
                                Transaction(
                                    id = initial?.id ?: 0L,
                                    type = TransactionType.CARD_PAYMENT,
                                    amount = amt,
                                    category = "Card payment · " + (card?.name ?: ""),
                                    note = note,
                                    date = date,
                                    accountId = accountId,
                                    cardId = cardId
                                )
                            )
                        }
                        else -> {
                            onSave(
                                Transaction(
                                    id = initial?.id ?: 0L,
                                    type = type,
                                    amount = amt,
                                    category = category.ifBlank {
                                        typeObj?.name ?: type
                                    },
                                    note = note,
                                    date = date,
                                    frequency = freq,
                                    nextDue = if (freq == Frequency.NONE) null else date,
                                    skippedDates = initial?.skippedDates ?: "",
                                    accountId = accountId,
                                    cardId = if (canUseCard) cardId else null
                                )
                            )
                        }
                    }
                    onDismiss()
                }
            ) {
                Text(
                    when {
                        advanceOn -> "Save advance"
                        editing -> "Update"
                        else -> "Save"
                    },
                    fontWeight = FontWeight.SemiBold
                )
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DatePickerField(dateMillis: Long, onDateChange: (Long) -> Unit) {
    var showPicker by remember { mutableStateOf(false) }
    val label = dateMillis.toLocalDate().format(DATE_FMT)

    OutlinedButton(
        onClick = { showPicker = true },
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(label)
    }

    if (showPicker) {
        val initialUtc = dateMillis.toLocalDate()
            .atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val state = rememberDatePickerState(initialSelectedDateMillis = initialUtc)

        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { picked ->
                        val localDate = Instant.ofEpochMilli(picked)
                            .atZone(ZoneOffset.UTC).toLocalDate()
                        onDateChange(localDate.toStartOfDayMillis())
                    }
                    showPicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = state)
        }
    }
}