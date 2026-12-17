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
import com.project.finapp.data.model.TransactionType
import com.project.finapp.domain.Occurrence
import com.project.finapp.domain.occurrencesBetween
import com.project.finapp.ui.common.DetailHeader
import com.project.finapp.ui.common.EmptyState
import com.project.finapp.ui.components.FilterRow
import com.project.finapp.ui.components.TransactionRow
import com.project.finapp.ui.dialogs.AddTransactionDialog
import com.project.finapp.ui.dialogs.DeleteOccurrenceDialog
import com.project.finapp.viewmodel.FinanceViewModel
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import com.project.finapp.domain.ForecastPeriod

private val DATE_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE, d MMM yyyy")

@Composable
fun TransactionsScreen(vm: FinanceViewModel, onBack: () -> Unit) {
    val txs by vm.txs.collectAsState()
    val state by vm.appState.collectAsState()

    var showAdd by remember { mutableStateOf(false) }
    var editingId by remember { mutableStateOf<Long?>(null) }
    var pendingDelete by remember { mutableStateOf<Occurrence?>(null) }
    var selectedType by remember { mutableStateOf<String?>(null) }
    val editing = editingId?.let { id -> txs.firstOrNull { it.id == id } }

    val typesById = remember(state.types) { state.types.associateBy { it.id } }

    // Every occurrence from the start through the end of the forecast window, newest first
    val groups = remember(txs, selectedType, state.forecastPeriodKey) {
        val end = ForecastPeriod.fromKey(state.forecastPeriodKey).range(LocalDate.now()).end
        occurrencesBetween(txs, LocalDate.MIN, end)
            .filter { selectedType == null || it.source.type == selectedType }
            .sortedWith(compareByDescending<Occurrence> { it.date }.thenByDescending { it.source.id })
            .groupBy { it.date }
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
                        item(key = "day_${day.toEpochDay()}") { DateHeader(day) }
                        items(list, key = { "${it.source.id}_${it.date.toEpochDay()}" }) { occ ->
                            TransactionRow(
                                occ = occ,
                                type = typesById[occ.source.type] ?: fallbackType(occ.source.type),
                                onEdit = { editingId = occ.source.id },
                                onDelete = { pendingDelete = occ }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        AddTransactionDialog(
            types = state.types,
            categories = state.categories,
            onDismiss = { showAdd = false },
            onSave = { entry ->
                vm.addTransaction(entry)
                showAdd = false
            }
        )
    }

    editing?.let { t ->
        AddTransactionDialog(
            initial = t,
            types = state.types,
            categories = state.categories,
            onDismiss = { editingId = null },
            onSave = { entry ->
                vm.updateTransaction(entry)
                editingId = null
            }
        )
    }

    pendingDelete?.let { occ ->
        DeleteOccurrenceDialog(
            occurrence = occ,
            onDeleteThis = {
                vm.deleteOccurrence(occ.source, occ.date)
                pendingDelete = null
            },
            onDeleteAll = {
                vm.deleteTransaction(occ.source)
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null }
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