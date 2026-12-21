package com.project.finapp.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.project.finapp.data.model.Loan
import com.project.finapp.domain.isClosed
import com.project.finapp.domain.label
import com.project.finapp.domain.nextDueMonth
import com.project.finapp.domain.outstanding
import com.project.finapp.domain.progress
import com.project.finapp.ui.common.DetailHeader
import com.project.finapp.ui.common.SectionTitle
import com.project.finapp.ui.common.money
import com.project.finapp.ui.components.RowActionsMenu
import com.project.finapp.ui.dialogs.LoanDialog
import com.project.finapp.ui.theme.RED
import com.project.finapp.viewmodel.FinanceViewModel
import java.time.YearMonth
import androidx.compose.runtime.saveable.rememberSaveable
import com.project.finapp.ui.components.SortToggle

@Composable
fun LoansScreen(vm: FinanceViewModel, onBack: () -> Unit) {
    val state by vm.appState.collectAsState()

    var showAdd by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Loan?>(null) }
    var pendingPay by remember { mutableStateOf<Loan?>(null) }
    var pendingDelete by remember { mutableStateOf<Loan?>(null) }

    // false = next EMI soonest first (default), true = latest first
    var descending by rememberSaveable { mutableStateOf(false) }
    val active = remember(state.loans, descending) {
        state.loans.filter { !it.isClosed() }
            .sortedBy { it.nextDueMonth() }
            .let { if (descending) it.reversed() else it }
    }
    val closed = remember(state.loans) { state.loans.filter { it.isClosed() } }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAdd = true },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Add loan") }
            )
        }
    ) { pad ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(pad),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                DetailHeader(
                    "Loans & EMIs",
                    onBack,
                    trailing = {
                        SortToggle(descending = descending, onToggle = { descending = !descending })
                    }
                )
            }

            item {
                LoanSummary(
                    monthlyEmi = active.sumOf { it.emiAmount },
                    outstanding = active.sumOf { it.outstanding() },
                    count = active.size
                )
            }

            if (state.loans.isEmpty()) {
                item {
                    Text(
                        "No loans yet. Tap Add loan to track an EMI.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            items(active, key = { it.id }) { loan ->
                LoanItemCard(
                    loan = loan,
                    onPay = { pendingPay = loan },
                    onEdit = { editing = loan },
                    onDelete = { pendingDelete = loan }
                )
            }

            if (closed.isNotEmpty()) {
                item { SectionTitle("Closed") }
                items(closed, key = { it.id }) { loan ->
                    LoanItemCard(
                        loan = loan,
                        onPay = {},
                        onEdit = { editing = loan },
                        onDelete = { pendingDelete = loan }
                    )
                }
            }
        }
    }

    if (showAdd) {
        LoanDialog(
            onDismiss = { showAdd = false },
            accounts = state.accounts,
            cards = state.cards,
            onSave = {
                vm.addLoan(it)
                showAdd = false
            }
        )
    }

    editing?.let { loan ->
        LoanDialog(
            initial = loan,
            accounts = state.accounts,
            cards = state.cards,
            onDismiss = { editing = null },
            onSave = {
                vm.updateLoan(it)
                editing = null
            }
        )
    }

    pendingPay?.let { loan ->
        AlertDialog(
            onDismissRequest = { pendingPay = null },
            title = { Text("Mark EMI paid?", fontWeight = FontWeight.Bold) },
            text = {
                "${money(loan.emiAmount)} for ${loan.name} (${loan.nextDueMonth().label()}) will be added to Transactions. It's dated on the EMI date, or today if that date is still ahead."
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.markEmiPaid(loan)
                    pendingPay = null
                }) { Text("Mark paid", fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = { TextButton(onClick = { pendingPay = null }) { Text("Cancel") } }
        )
    }

    pendingDelete?.let { loan ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete loan?", fontWeight = FontWeight.Bold) },
            text = {
                "\"${loan.name}\" will be removed. Future EMIs stop. EMIs already paid stay in Transactions."
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.deleteLoan(loan.id)
                    pendingDelete = null
                }) {
                    Text(
                        "Delete",
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun LoanSummary(monthlyEmi: Double, outstanding: Double, count: Int) {
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
        Row(Modifier.fillMaxWidth().padding(16.dp)) {
            MiniStat("Monthly EMI", money(monthlyEmi), Modifier.weight(1f))
            MiniStat("Outstanding (est.)", money(outstanding), Modifier.weight(1f))
            MiniStat("Active loans", count.toString(), Modifier.weight(1f))
        }
    }
}

@Composable
private fun LoanItemCard(
    loan: Loan,
    onPay: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val closed = loan.isClosed()
    val due: YearMonth = loan.nextDueMonth()
    val overdue = !closed && due.isBefore(YearMonth.now())

    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        loan.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        "EMI ${money(loan.emiAmount)} · ${loan.annualRatePercent}% a year · ${loan.tenureMonths} EMIs",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                RowActionsMenu(onEdit = onEdit, onDelete = onDelete)
            }

            LinearProgressIndicator(
                progress = { loan.progress() },
                modifier = Modifier.fillMaxWidth().height(6.dp),
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )

            Row(Modifier.fillMaxWidth()) {
                MiniStat("Outstanding (est.)", money(loan.outstanding()), Modifier.weight(1f))
                MiniStat("EMIs paid", "${loan.paidCount} of ${loan.tenureMonths}", Modifier.weight(1f))
            }

            if (loan.missedMonths.isNotEmpty() || loan.advances.isNotEmpty()) {
                Text(
                    "Missed EMIs: ${loan.missedMonths.size} · Advance payments: ${loan.advances.size}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (closed) {
                Text(
                    "Closed",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (overdue) "Overdue · was due ${due.label()}"
                        else "Next EMI ${due.label()}",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (overdue) RED else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    Button(onClick = onPay) { Text("Mark EMI paid") }
                }
            }
        }
    }
}

@Composable
private fun MiniStat(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}