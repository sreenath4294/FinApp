package com.project.finapp.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.project.finapp.data.model.Direction
import com.project.finapp.data.model.Transaction
import com.project.finapp.data.model.TransactionType
import com.project.finapp.domain.toLocalDate
import com.project.finapp.ui.common.DetailHeader
import com.project.finapp.ui.common.EmptyState
import com.project.finapp.ui.common.money
import com.project.finapp.ui.components.FilterRow
import com.project.finapp.ui.components.TransactionRow
import com.project.finapp.ui.dialogs.AddTransactionDialog
import com.project.finapp.viewmodel.FinanceViewModel
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val DATE_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE, d MMM yyyy")

@Composable
fun TransactionsScreen(vm: FinanceViewModel, onBack: () -> Unit) {
    val txs by vm.txs.collectAsState()
    val state by vm.appState.collectAsState()

    var showAdd by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Transaction?>(null) }
    var pendingDelete by remember { mutableStateOf<Transaction?>(null) }
    var selectedType by remember { mutableStateOf<String?>(null) }

    val typesById = remember(state.types) { state.types.associateBy { it.id } }

    // Newest date first, grouped by day
    val groups = remember(txs, selectedType) {
        val filtered = if (selectedType == null) txs else txs.filter { it.type == selectedType }
        filtered
            .sortedByDescending { it.date }
            .groupBy { it.date.toLocalDate() }
            .toSortedMap(compareByDescending<LocalDate> { it })
            .toList()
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
        Column(
            Modifier
                .fillMaxSize()
                .padding(pad)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            DetailHeader("Transactions", onBack)

            FilterRow(
                types = state.types,
                selected = selectedType,
                onSelect = { selectedType = it }
            )

            if (groups.isEmpty()) {
                EmptyState(all = selectedType == null)
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 96.dp)
                ) {
                    groups.forEach { (day, list) ->
                        item(key = "day_$day") { DateHeader(day) }
                        items(list, key = { it.id }) { t ->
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

@Composable
private fun DateHeader(day: LocalDate) {
    val today = LocalDate.now()
    val label = when {
        day == today -> "Today"
        day == today.minusDays(1) -> "Yesterday"
        day.isAfter(today) -> "Upcoming · " + day.format(DATE_FMT)
        else -> day.format(DATE_FMT)
    }
    Text(
        label,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 4.dp)
    )
}

private fun fallbackType(id: String) = TransactionType(id, id, Direction.OUT, 0xFF757575L)