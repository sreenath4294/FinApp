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
import com.project.finapp.data.model.Transaction
import com.project.finapp.data.model.TxType
import com.project.finapp.domain.forecast
import com.project.finapp.domain.summarize
import com.project.finapp.ui.common.EmptyState
import com.project.finapp.ui.common.SectionTitle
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
    val txs by vm.transactions.collectAsState()
    var showAdd by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Transaction?>(null) }
    var pendingDelete by remember { mutableStateOf<Transaction?>(null) }
    var selectedType by remember { mutableStateOf<TxType?>(null) }

    val summary = remember(txs) { summarize(txs) }
    val fc = remember(txs) { forecast(txs, 30, summary.available) }
    val visible = remember(txs, selectedType) {
        if (selectedType == null) txs else txs.filter { it.type == selectedType }
    }

    Scaffold(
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
            item { BalanceHeader(summary) }
            item { ForecastCard(fc, summary.available) }

            if (fc.upcoming.isNotEmpty()) {
                item { SectionTitle("Coming up") }
                items(fc.upcoming.take(5)) { UpcomingRow(it) }
            }

            item { SectionTitle("Transactions") }
            item { FilterRow(selectedType) { selectedType = it } }

            if (visible.isEmpty()) {
                item { EmptyState(all = selectedType == null) }
            } else {
                items(visible, key = { it.id }) { t ->
                    TransactionRow(
                        t = t,
                        onEdit = { editing = t },
                        onDelete = { pendingDelete = t }
                    )
                }
            }
        }
    }

    // Add or edit: the same dialog, pre-filled when editing
    if (showAdd || editing != null) {
        AddTransactionDialog(
            initial = editing,
            onDismiss = {
                showAdd = false
                editing = null
            },
            onSave = { entry ->
                if (editing != null) vm.update(entry) else vm.add(entry)
                showAdd = false
                editing = null
            }
        )
    }

    // Delete confirmation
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
                    vm.delete(t)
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