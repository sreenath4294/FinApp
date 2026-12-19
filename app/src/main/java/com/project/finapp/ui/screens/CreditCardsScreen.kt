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
import com.project.finapp.data.model.CreditCard
import com.project.finapp.domain.CardSummary
import com.project.finapp.domain.cardSummary
import com.project.finapp.ui.common.DAY_MONTH
import com.project.finapp.ui.common.DetailHeader
import com.project.finapp.ui.common.money
import com.project.finapp.ui.components.RowActionsMenu
import com.project.finapp.ui.dialogs.CardDialog
import com.project.finapp.ui.theme.RED
import com.project.finapp.viewmodel.FinanceViewModel
import java.time.LocalDate

@Composable
fun CreditCardsScreen(vm: FinanceViewModel, onBack: () -> Unit) {
    val state by vm.appState.collectAsState()
    val txs by vm.txs.collectAsState()
    val today = LocalDate.now()

    var showAdd by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<CreditCard?>(null) }
    var pendingDelete by remember { mutableStateOf<CreditCard?>(null) }

    val summaries = remember(state.cards, txs) { state.cards.map { it.cardSummary(txs, today) } }
    val totalOutstanding = summaries.sumOf { it.outstanding }
    val totalLimit = state.cards.sumOf { it.creditLimit }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAdd = true },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Add card") }
            )
        }
    ) { pad ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(pad),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { DetailHeader("Credit cards", onBack) }

            item {
                Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
                    Row(Modifier.fillMaxWidth().padding(16.dp)) {
                        MiniStat("Outstanding", money(totalOutstanding), Modifier.weight(1f))
                        MiniStat("Total limit", money(totalLimit), Modifier.weight(1f))
                        MiniStat("Cards", state.cards.size.toString(), Modifier.weight(1f))
                    }
                }
            }

            if (state.cards.isEmpty()) {
                item {
                    Text(
                        "No cards yet. Tap Add card to track one.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            items(state.cards, key = { it.id }) { card ->
                CardItem(
                    card = card,
                    s = card.cardSummary(txs, today),
                    onEdit = { editing = card },
                    onDelete = { pendingDelete = card }
                )
            }
        }
    }

    if (showAdd) {
        CardDialog(
            onDismiss = { showAdd = false },
            onSave = {
                vm.addCard(it)
                showAdd = false
            }
        )
    }

    editing?.let { card ->
        CardDialog(
            initial = card,
            onDismiss = { editing = null },
            onSave = {
                vm.updateCard(it)
                editing = null
            }
        )
    }

    pendingDelete?.let { card ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete card?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "\"${card.name}\" will be removed. Expenses already tagged with it stay in Transactions, untagged."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.deleteCard(card.id)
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
private fun CardItem(
    card: CreditCard,
    s: CardSummary,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val high = s.utilization >= 0.8f
    val sub = listOfNotNull(
        card.bank.takeIf { it.isNotBlank() },
        card.last4.takeIf { it.isNotBlank() }?.let { "•••• $it" }
    ).joinToString(" · ")

    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        card.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (sub.isNotEmpty()) {
                        Text(
                            sub,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                RowActionsMenu(onEdit = onEdit, onDelete = onDelete)
            }

            Row(Modifier.fillMaxWidth()) {
                MiniStat("Outstanding", money(s.outstanding), Modifier.weight(1f))
                MiniStat("Limit", money(card.creditLimit), Modifier.weight(1f))
            }

            LinearProgressIndicator(
                progress = { s.utilization },
                modifier = Modifier.fillMaxWidth().height(6.dp),
                color = if (high) RED else MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )

            Row(Modifier.fillMaxWidth()) {
                MiniStat("Available", money(s.available), Modifier.weight(1f))
                MiniStat("Spent this cycle", money(s.spentThisCycle), Modifier.weight(1f))
            }
            Row(Modifier.fillMaxWidth()) {
                MiniStat("Next statement", s.nextStatement.format(DAY_MONTH), Modifier.weight(1f))
                MiniStat("Payment due", s.nextDue.format(DAY_MONTH), Modifier.weight(1f))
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