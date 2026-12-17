package com.project.finapp.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.project.finapp.data.model.Direction
import com.project.finapp.data.model.Transaction
import com.project.finapp.data.model.TransactionType
import com.project.finapp.domain.forecast
import com.project.finapp.domain.summarize
import com.project.finapp.ui.common.EmptyState
import com.project.finapp.ui.common.SectionTitle
import com.project.finapp.ui.common.accent
import com.project.finapp.ui.common.money
import com.project.finapp.ui.components.BalanceHeader
import com.project.finapp.ui.components.FilterRow
import com.project.finapp.ui.components.ForecastCard
import com.project.finapp.ui.components.TransactionRow
import com.project.finapp.ui.components.UpcomingRow
import com.project.finapp.ui.dialogs.AddTransactionDialog
import com.project.finapp.viewmodel.FinanceViewModel

@Composable
fun FinanceScreen(vm: FinanceViewModel) {
    val txs by vm.txs.collectAsState()
    val state by vm.appState.collectAsState()

    var showAdd by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Transaction?>(null) }
    var pendingDelete by remember { mutableStateOf<Transaction?>(null) }
    var selectedType by remember { mutableStateOf<String?>(null) }

    val typesById = remember(state.types) { state.types.associateBy { it.id } }
    val summary = remember(txs, state.types) { summarize(txs, state.types) }
    val fc = remember(txs, state.types, state.forecastDays, summary.available) {
        forecast(txs, state.types, state.forecastDays, summary.available)
    }
    val visible = remember(txs, selectedType) {
        if (selectedType == null) txs else txs.filter { it.type == selectedType }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAdd = true },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Add entry") }
            )
        }
    ) { pad ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(pad),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item { BalanceHeader(summary, state.types) }
            item { ForecastCard(fc, summary.available) }

            if (fc.upcoming.isNotEmpty()) {
                item { SectionTitle("Coming up") }
                items(fc.upcoming.take(5)) { u ->
                    UpcomingRow(u, typesById[u.typeId]?.accent() ?: MaterialTheme.colorScheme.primary)
                }
            }

            item { SectionTitle("Transactions") }
            item {
                FilterRow(
                    types = state.types,
                    selected = selectedType,
                    onSelect = { selectedType = it }
                )
            }

            if (visible.isEmpty()) {
                item { EmptyState(all = selectedType == null) }
            } else {
                items(visible, key = { it.id }) { t ->
                    TransactionRow(
                        t = t,
                        type = typesById[t.type] ?: fallbackType(t.type),
                        onEdit = { editing = t },
                        onDelete = { pendingDelete = t }
                    )
                }
            }
        }
    }

    if (showAdd || editing != null) {
        AddTransactionDialog(
            initial = editing,
            types = state.types,
            categories = state.categories,
            onDismiss = {
                showAdd = false
                editing = null
            },
            onSave = { entry ->
                if (editing != null) vm.updateTransaction(entry) else vm.addTransaction(entry)
                showAdd = false
                editing = null
            }
        )
    }

    pendingDelete?.let { t ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            shape = RoundedCornerShape(28.dp),
            title = { Text("Delete entry?", fontWeight = FontWeight.Bold) },
            text = {
                Text("\"${t.category}\" (${money(t.amount)}) will be removed. This can't be undone.")
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.deleteTransaction(t)
                    pendingDelete = null
                }) {
                    Text(
                        "Delete",
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Cancel") }
            }
        )
    }
}

// Used only if an entry refers to a type that no longer exists
private fun fallbackType(id: String) = TransactionType(id, id, Direction.OUT, 0xFF757575L)