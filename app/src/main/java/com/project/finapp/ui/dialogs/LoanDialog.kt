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
import com.project.finapp.data.model.CreditCard
import com.project.finapp.data.model.Loan
import com.project.finapp.data.model.LoanAdvance
import com.project.finapp.domain.MAX_TENURE_MONTHS
import com.project.finapp.domain.label
import com.project.finapp.domain.ledger
import com.project.finapp.domain.monthlyInterest
import com.project.finapp.domain.nextDue
import com.project.finapp.domain.paidTillLastMonth
import com.project.finapp.domain.parseMonth
import com.project.finapp.domain.resolveEmiTerms
import com.project.finapp.ui.common.money
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.UUID

private data class AdvanceRow(
    val month: YearMonth?,
    val amount: String,
    val txId: Long? = null,
    val epochDay: Long? = null
)

private enum class PaidMode { COUNT, TILL_LAST_MONTH }

private val DATE_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE, d MMM yyyy")

private fun Double.plainText(): String =
    if (this % 1.0 == 0.0) toLong().toString() else toString()

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun LoanDialog(
    initial: Loan? = null,
    accounts: List<BankAccount> = emptyList(),
    cards: List<CreditCard> = emptyList(),
    onDismiss: () -> Unit,
    onSave: (Loan) -> Unit
) {
    val today = LocalDate.now()
    val currentMonth = YearMonth.from(today)
    val initialSanction = parseMonth(initial?.sanctionMonth)
    val initialStart = parseMonth(initial?.repaymentStartMonth)

    // Source of payment
    var sourceAccountId by remember { mutableStateOf(initial?.accountId) }
    var sourceCardId by remember { mutableStateOf(initial?.cardId) }

    // Basic details
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var principal by remember { mutableStateOf(initial?.principal?.plainText() ?: "") }
    var rate by remember { mutableStateOf(initial?.annualRatePercent?.plainText() ?: "") }
    var emi by remember { mutableStateOf(initial?.emiAmount?.plainText() ?: "") }
    var tenure by remember { mutableStateOf(initial?.tenureMonths?.toString() ?: "") }
    var emiDay by remember { mutableStateOf(initial?.emiDay?.toString() ?: "1") }
    var sanction by remember { mutableStateOf(initialSanction) }

    // Advanced options
    var advancedOpen by remember { mutableStateOf(false) }
    var repayStart by remember {
        mutableStateOf<YearMonth?>(initialStart ?: currentMonth.plusMonths(1))
    }
    var sameAsSanction by remember {
        mutableStateOf(initialSanction != null && initialSanction == initialStart)
    }
    var paidMode by remember { mutableStateOf(PaidMode.COUNT) }
    var paidInput by remember { mutableStateOf(initial?.paidCount?.toString() ?: "0") }
    var countPast by remember { mutableStateOf(initial?.countPastEmisInBalance ?: false) }
    var missedEnabled by remember { mutableStateOf(initial?.missedMonths?.isNotEmpty() == true) }
    val missed = remember {
        mutableStateListOf<YearMonth>().apply {
            addAll(initial?.missedMonths?.mapNotNull { parseMonth(it) } ?: emptyList())
        }
    }
    val advances = remember {
        mutableStateListOf<AdvanceRow>().apply {
            addAll(
                initial?.advances?.map {
                    AdvanceRow(parseMonth(it.month), it.amount.plainText(), it.txId, it.epochDay)
                } ?: emptyList()
            )
        }
    }

    // Parsed values
    val pVal = principal.toDoubleOrNull()?.takeIf { it > 0 }
    val rVal = rate.toDoubleOrNull()?.takeIf { it >= 0 }
    val eVal = emi.toDoubleOrNull()?.takeIf { it > 0 }
    val tVal = tenure.toIntOrNull()?.takeIf { it > 0 }
    val terms = if (pVal != null && rVal != null) resolveEmiTerms(pVal, rVal, eVal, tVal) else null

    val sanctionVal = sanction
    val effectiveStart: YearMonth =
        if (sameAsSanction && sanctionVal != null) sanctionVal
        else repayStart ?: currentMonth.plusMonths(1)
    val predated = effectiveStart.isBefore(currentMonth)
    val missedNow: List<YearMonth> = if (missedEnabled) missed.toList() else emptyList()
    val tillCount = terms?.let {
        paidTillLastMonth(effectiveStart, it.tenure, missedNow.toSet(), today)
    } ?: 0

    val hint: String? = when {
        eVal == null && tVal == null ->
            "Enter the monthly EMI or the number of EMIs. At least one is needed."
        pVal == null || rVal == null -> "Enter the loan amount and interest rate."
        terms != null -> null
        eVal != null && pVal != null && rVal != null ->
            "EMI must be more than the monthly interest of ${money(monthlyInterest(pVal, rVal))}."
        else -> "Check the number of EMIs (1 to $MAX_TENURE_MONTHS)."
    }

    fun buildLoan(id: String): Loan? {
        val p = pVal ?: return null
        val r = rVal ?: return null
        val tm = terms ?: return null
        val day = emiDay.toIntOrNull()?.takeIf { it in 1..28 } ?: return null
        if (name.isBlank()) return null
        if (sanctionVal != null && sanctionVal.isAfter(effectiveStart)) return null
        if (missedNow.any { it.isBefore(effectiveStart) }) return null

        val paid = when {
            !effectiveStart.isBefore(currentMonth) -> 0
            paidMode == PaidMode.TILL_LAST_MONTH ->
                paidTillLastMonth(effectiveStart, tm.tenure, missedNow.toSet(), today)
            else -> paidInput.toIntOrNull() ?: return null
        }
        if (paid < 0 || paid > tm.tenure) return null

        val adv = advances.map { row ->
            val month = row.month ?: return null
            val amount = row.amount.toDoubleOrNull()?.takeIf { it > 0 } ?: return null
            LoanAdvance(month.toString(), amount, row.txId, row.epochDay)
        }

        return Loan(
            id = id,
            name = name.trim(),
            principal = p,
            annualRatePercent = r,
            emiAmount = tm.emi,
            tenureMonths = tm.tenure,
            sanctionMonth = sanctionVal?.toString(),
            repaymentStartMonth = effectiveStart.toString(),
            emiDay = day,
            paidCount = paid,
            missedMonths = missedNow.sorted().map { it.toString() },
            advances = adv,
            countPastEmisInBalance = countPast,
            seriesTxId = initial?.seriesTxId,
            paidTxIds = initial?.paidTxIds ?: emptyList(),
            accountId = sourceAccountId,
            cardId = sourceCardId
        )
    }

    val draft = buildLoan(initial?.id ?: "preview")
    val status = draft?.ledger(today)
    val gapSet = sanctionVal != null && sanctionVal.isBefore(effectiveStart)

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        title = {
            Text(if (initial == null) "New loan" else "Edit loan", fontWeight = FontWeight.Bold)
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                // ----- Paid from -----
                Text(
                    "Paid from",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = sourceAccountId == null && sourceCardId == null,
                        onClick = {
                            sourceAccountId = null
                            sourceCardId = null
                        },
                        label = { Text("Cash / other") }
                    )
                    accounts.forEach { a ->
                        FilterChip(
                            selected = sourceAccountId == a.id,
                            onClick = {
                                sourceAccountId = a.id
                                sourceCardId = null
                            },
                            label = { Text(a.name) }
                        )
                    }
                    cards.forEach { c ->
                        FilterChip(
                            selected = sourceCardId == c.id,
                            onClick = {
                                sourceCardId = c.id
                                sourceAccountId = null
                            },
                            label = { Text(c.name) }
                        )
                    }
                }
                Text(
                    "Each EMI is paid from this source. A card-paid EMI adds to that card's outstanding.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // ----- Loan details -----
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Loan name (e.g. Home loan, Car loan)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = principal,
                    onValueChange = { principal = it },
                    label = { Text("Loan amount") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = rate,
                    onValueChange = { rate = it },
                    label = { Text("Interest rate (% a year)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = emi,
                    onValueChange = { emi = it },
                    label = { Text("Monthly EMI (optional)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = tenure,
                    onValueChange = { tenure = it.filter(Char::isDigit).take(3) },
                    label = { Text("Number of EMIs (optional)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    "Enter the EMI or the number of EMIs. If you enter only one, the other is calculated from the amount and rate. If you enter both, they're used as entered.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (hint != null) {
                    Text(
                        hint,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                if (terms != null) {
                    Text(
                        "Monthly EMI: ${money(terms.emi)}${if (terms.emiCalculated) " (calculated)" else ""}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        "Number of EMIs: ${terms.tenure}${if (terms.tenureCalculated) " (calculated)" else ""}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                OutlinedTextField(
                    value = emiDay,
                    onValueChange = { emiDay = it.filter(Char::isDigit).take(2) },
                    label = { Text("EMI date (day of month, 1 to 28)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                MonthField(
                    label = "Sanction month (optional)",
                    value = sanctionVal,
                    onValueChange = { picked ->
                        sanction = picked
                        sameAsSanction = picked != null
                    },
                    allowClear = true
                )
                Text(
                    "If you pick a sanction month, repayment starts in that month. Change this in Advanced options if repayment starts later.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (draft != null) {
                    Text(
                        "Repayment starts: ${effectiveStart.label()} · Next EMI: ${draft.nextDue().format(DATE_FMT)}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                if (status != null) {
                    Text(
                        "Estimated outstanding today: ${money(status.outstanding)}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (status.interestBeforeRepayment > 0) {
                        Text(
                            "Interest before repayment (added to balance): ${money(status.interestBeforeRepayment)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                TextButton(onClick = { advancedOpen = !advancedOpen }) {
                    Text(if (advancedOpen) "Hide advanced options ▴" else "Advanced options ▾")
                }

                if (advancedOpen) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        // Repayment start
                        Text(
                            "Repayment",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (sanctionVal != null) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = sameAsSanction,
                                    onCheckedChange = { sameAsSanction = it }
                                )
                                Text(
                                    "Repayment starts in the sanction month",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                        MonthField(
                            label = "Repayment start month",
                            value = effectiveStart,
                            onValueChange = { picked -> if (picked != null) repayStart = picked },
                            enabled = !(sameAsSanction && sanctionVal != null)
                        )
                        if (gapSet) {
                            Text(
                                "Interest accrues from the sanction month until repayment starts.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        // EMIs already paid (only for loans that started before this month)
                        if (predated) {
                            Text(
                                "EMIs already paid",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = paidMode == PaidMode.COUNT,
                                    onClick = { paidMode = PaidMode.COUNT },
                                    label = { Text("Enter count") }
                                )
                                FilterChip(
                                    selected = paidMode == PaidMode.TILL_LAST_MONTH,
                                    onClick = { paidMode = PaidMode.TILL_LAST_MONTH },
                                    label = { Text("Paid till last month") }
                                )
                            }
                            if (paidMode == PaidMode.COUNT) {
                                OutlinedTextField(
                                    value = paidInput,
                                    onValueChange = { paidInput = it.filter(Char::isDigit) },
                                    label = { Text("Number of EMIs paid") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            } else {
                                Text(
                                    "Counts $tillCount EMIs up to last month, skipping missed EMIs. Each one is added to Transactions on its EMI date.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "Count EMIs paid before tracking in balance",
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                Switch(checked = countPast, onCheckedChange = { countPast = it })
                            }
                            Text(
                                "Off: these EMIs stay as history and don't reduce your balance. On: they're deducted from the balance too.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        // Missed EMIs
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "Any EMIs missed?",
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.weight(1f)
                            )
                            Switch(
                                checked = missedEnabled,
                                onCheckedChange = { missedEnabled = it }
                            )
                        }
                        if (missedEnabled) {
                            Text(
                                "Missed EMIs: ${missed.size}",
                                style = MaterialTheme.typography.labelLarge
                            )
                            missed.indices.forEach { i ->
                                MonthField(
                                    label = "Missed EMI ${i + 1}",
                                    value = missed[i],
                                    onValueChange = { picked ->
                                        if (picked == null) {
                                            missed.removeAt(i)
                                        } else if (!missed.contains(picked)) {
                                            missed[i] = picked
                                        }
                                    },
                                    allowClear = true
                                )
                            }
                            MonthField(
                                label = "Add missed EMI",
                                value = null,
                                onValueChange = { picked ->
                                    if (picked != null && !missed.contains(picked)) {
                                        missed.add(picked)
                                    }
                                }
                            )
                        }

                        // Advance payments
                        Text(
                            "Advance payments",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        advances.indices.forEach { i ->
                            val row = advances[i]
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                MonthField(
                                    label = "Paid in",
                                    value = row.month,
                                    onValueChange = { advances[i] = row.copy(month = it, epochDay = null) },
                                    allowClear = true
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    OutlinedTextField(
                                        value = row.amount,
                                        onValueChange = { advances[i] = row.copy(amount = it) },
                                        label = { Text("Amount paid") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(onClick = { advances.removeAt(i) }) { Text("Remove") }
                                }
                            }
                        }
                        TextButton(onClick = { advances.add(AdvanceRow(null, "")) }) {
                            Text("+ Add advance payment")
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = draft != null,
                onClick = {
                    buildLoan(initial?.id ?: UUID.randomUUID().toString())?.let(onSave)
                }
            ) {
                Text("Save", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}