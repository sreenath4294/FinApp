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
import com.project.finapp.data.model.BankAccount
import com.project.finapp.domain.cardSummary
import com.project.finapp.domain.currentBalance
import com.project.finapp.ui.common.DAY_MONTH
import com.project.finapp.ui.common.DetailHeader
import com.project.finapp.ui.common.money
import com.project.finapp.ui.components.RowActionsMenu
import com.project.finapp.ui.dialogs.AccountDialog
import com.project.finapp.ui.theme.RED
import com.project.finapp.viewmodel.FinanceViewModel
import java.time.LocalDate

@Composable
fun AccountsScreen(vm: FinanceViewModel, onBack: () -> Unit) {
    val state by vm.appState.collectAsState()
    val txs by vm.txs.collectAsState()
    val today = LocalDate.now()

    var showAdd by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<BankAccount?>(null) }
    var pendingDelete by remember { mutableStateOf<BankAccount?>(null) }

    val balances = remember(state.accounts, txs, state.types) {
        state.accounts.associate { it.id to it.currentBalance(txs, state.types, today) }
    }
    val accountsTotal = balances.values.sum()
    val cardDues = state.cards.sumOf { it.cardSummary(txs, today).outstanding }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAdd = true },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Add account") }
            )
        }
    ) { pad ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(pad),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { DetailHeader("Bank accounts", onBack) }

            item {
                Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
                    Row(Modifier.fillMaxWidth().padding(16.dp)) {
                        MiniStat("Accounts total", money(accountsTotal), Modifier.weight(1f))
                        MiniStat("Card dues", money(cardDues), Modifier.weight(1f))
                        MiniStat("Net of card dues", money(accountsTotal - cardDues), Modifier.weight(1f))
                    }
                }
            }

            if (state.accounts.isEmpty()) {
                item {
                    Text(
                        "No accounts yet. Tap Add account to track one.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            items(state.accounts, key = { it.id }) { acc ->
                val bal = balances[acc.id] ?: acc.openingBalance
                Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                acc.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "Opening ${money(acc.openingBalance)} on ${LocalDate.ofEpochDay(acc.openingAsOfEpochDay).format(DAY_MONTH)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                money(bal),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (bal < 0) RED else MaterialTheme.colorScheme.onSurface
                            )
                        }
                        RowActionsMenu(
                            onEdit = { editing = acc },
                            onDelete = { pendingDelete = acc }
                        )
                    }
                }
            }
        }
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
                Text("\"${acc.name}\" will be removed. Its entries stay in Transactions, shown as Cash / other.")
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.deleteAccount(acc.id)
                    pendingDelete = null
                }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("Cancel") } }
        )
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