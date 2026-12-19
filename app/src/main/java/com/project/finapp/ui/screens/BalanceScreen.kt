package com.project.finapp.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.project.finapp.data.model.BankAccount
import com.project.finapp.data.model.Direction
import com.project.finapp.data.model.TransactionType
import com.project.finapp.domain.Summary
import com.project.finapp.domain.summarize
import com.project.finapp.domain.entriesBeforeAsOf
import com.project.finapp.ui.common.DetailHeader
import com.project.finapp.ui.common.InfoButton
import com.project.finapp.ui.common.LabeledRow
import com.project.finapp.ui.common.accent
import com.project.finapp.ui.common.money
import com.project.finapp.ui.components.RowActionsMenu
import com.project.finapp.ui.dialogs.AccountDialog
import com.project.finapp.ui.theme.GREEN
import com.project.finapp.ui.theme.RED
import com.project.finapp.viewmodel.FinanceViewModel
import kotlin.math.abs

@Composable
fun BalanceScreen(vm: FinanceViewModel, onBack: () -> Unit) {
    val txs by vm.txs.collectAsState()
    val state by vm.appState.collectAsState()

    val summary = remember(txs, state.types, state.accounts) {
        summarize(txs, state.types, state.accounts)
    }
    val inTypes = state.types.filter { it.direction == Direction.IN }
    val outTypes = state.types.filter {
        it.direction == Direction.OUT && it.id != TransactionType.CARD_PAYMENT
    }
    val totalIn = inTypes.sumOf { summary.totalsByType[it.id] ?: 0.0 }
    val totalOut = outTypes.sumOf { summary.totalsByType[it.id] ?: 0.0 }

    var showAdd by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<BankAccount?>(null) }
    var pendingDelete by remember { mutableStateOf<BankAccount?>(null) }

    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        DetailHeader("Available balance", onBack)

        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
            Row(
                Modifier.padding(start = 20.dp, end = 8.dp, top = 20.dp, bottom = 20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    money(summary.available),
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Bold,
                    color = if (summary.available >= 0) GREEN else RED,
                    modifier = Modifier.weight(1f)
                )
                InfoButton(title = "How it's counted") {
                    Text(
                        "Available balance = all accounts and cash, plus entries not linked to an account.\n\n" +
                                "• Card spending isn't deducted until you pay the bill. Card dues are shown on the Credit cards page.\n" +
                                "• A card payment moves money from an account to the card.\n" +
                                "• Future-dated entries aren't counted yet. See Forecast for what's coming.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Accounts & cash",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                if (state.accounts.isEmpty()) {
                    Text(
                        "No accounts yet. Add a bank account or cash in hand.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                state.accounts.forEach { acc ->
                    AccountRow(
                        acc = acc,
                        balance = summary.accountBalances[acc.id] ?: acc.openingBalance,
                        onEdit = { editing = acc },
                        onDelete = { pendingDelete = acc }
                    )
                }
                if (abs(summary.unassigned) > 0.005) {
                    LabeledRow(
                        "Not linked to an account",
                        money(summary.unassigned),
                        if (summary.unassigned >= 0) GREEN else RED
                    )
                }
                state.accounts.forEach { acc ->
                    val early = acc.entriesBeforeAsOf(txs).size
                    if (early > 0) {
                        Text(
                            "$early linked entr${if (early == 1) "y is" else "ies are"} dated before " +
                                    "\"${acc.name}\" balance date and not counted. " +
                                    "Edit the account and move its balance date earlier.",
                            style = MaterialTheme.typography.bodySmall,
                            color = RED
                        )
                    }
                }
                Button(onClick = { showAdd = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("Add account or cash")
                }
            }
        }

        TypeBreakdownCard("Money in", inTypes, summary, totalIn, GREEN)
        TypeBreakdownCard("Money out", outTypes, summary, totalOut, RED)
    }

    if (showAdd) {
        AccountDialog(
            onDismiss = { showAdd = false },
            onSave = {
                vm.addAccount(it)
                showAdd = false
            }
        )
    }

    editing?.let { acc ->
        AccountDialog(
            initial = acc,
            onDismiss = { editing = null },
            onSave = {
                vm.updateAccount(it)
                editing = null
            }
        )
    }

    pendingDelete?.let { acc ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete account?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "\"${acc.name}\" will be removed and its balance no longer counted. Its entries stay in Transactions, not linked to an account."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.deleteAccount(acc.id)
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
private fun AccountRow(
    acc: BankAccount,
    balance: Double,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(
                acc.name,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                acc.kind.label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            money(balance),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = if (balance < 0) RED else MaterialTheme.colorScheme.onSurface
        )
        RowActionsMenu(onEdit = onEdit, onDelete = onDelete)
    }
}

@Composable
private fun TypeBreakdownCard(
    title: String,
    types: List<TransactionType>,
    summary: Summary,
    total: Double,
    totalColor: Color
) {
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            types.forEach { t ->
                LabeledRow(t.name, money(summary.totalsByType[t.id] ?: 0.0), t.accent())
            }
            HorizontalDivider()
            LabeledRow("Total", money(total), totalColor)
        }
    }
}