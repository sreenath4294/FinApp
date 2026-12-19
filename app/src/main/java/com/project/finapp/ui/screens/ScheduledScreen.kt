package com.project.finapp.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.project.finapp.domain.Occurrence
import com.project.finapp.domain.SCHEDULE_MONTHS
import com.project.finapp.domain.occurrenceFor
import com.project.finapp.domain.scheduledUpcoming
import com.project.finapp.ui.common.DetailHeader
import com.project.finapp.ui.common.accent
import com.project.finapp.ui.components.FilterRow
import com.project.finapp.ui.components.SortToggle
import com.project.finapp.ui.components.UpcomingRow
import com.project.finapp.ui.dialogs.AddTransactionDialog
import com.project.finapp.ui.dialogs.DeleteOccurrenceDialog
import com.project.finapp.ui.dialogs.EditEntryRouter
import com.project.finapp.viewmodel.FinanceViewModel

@Composable
fun ScheduledScreen(vm: FinanceViewModel, onBack: () -> Unit) {
    val txs by vm.txs.collectAsState()
    val state by vm.appState.collectAsState()

    var showAdd by remember { mutableStateOf(false) }
    var editingId by remember { mutableStateOf<Long?>(null) }
    var pendingDelete by remember { mutableStateOf<Occurrence?>(null) }
    var selectedType by remember { mutableStateOf<String?>(null) }
    // false = soonest first (default), true = latest first
    var descending by rememberSaveable { mutableStateOf(false) }

    val typesById = remember(state.types) { state.types.associateBy { it.id } }
    val all = remember(txs, state.types) { scheduledUpcoming(txs, state.types) }
    val filtered = remember(all, selectedType, descending) {
        all.filter { selectedType == null || it.typeId == selectedType }
            .let { if (descending) it.sortedByDescending { u -> u.date } else it }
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
            DetailHeader(
                "Scheduled",
                onBack,
                trailing = {
                    SortToggle(descending = descending, onToggle = { descending = !descending })
                }
            )

            Text(
                "One entry per schedule, with its next date. Covers the next $SCHEDULE_MONTHS months.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            FilterRow(
                types = state.types,
                selected = selectedType,
                onSelect = { selectedType = it }
            )

            if (filtered.isEmpty()) {
                Text(
                    if (selectedType == null) {
                        "Nothing scheduled in the next $SCHEDULE_MONTHS months."
                    } else {
                        "Nothing scheduled in this category."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 96.dp)
                ) {
                    items(filtered, key = { it.sourceId }) { u ->
                        UpcomingRow(
                            u = u,
                            color = typesById[u.typeId]?.accent() ?: MaterialTheme.colorScheme.primary,
                            onEdit = { editingId = u.sourceId },
                            onDelete = { txs.occurrenceFor(u.sourceId, u.date)?.let { pendingDelete = it } }
                        )
                    }
                }
            }
        }
    }

    if (showAdd) {
        AddTransactionDialog(
            types = state.types,
            categories = state.categories,
            loans = state.loans,
            onAdvance = { loan, tx -> vm.addLoanAdvance(loan, tx) },
            onDismiss = { showAdd = false },
            onSave = { entry ->
                vm.addTransaction(entry)
                showAdd = false
            }
        )
    }

    editingId?.let { id ->
        EditEntryRouter(
            txId = id,
            txs = txs,
            loans = state.loans,
            types = state.types,
            categories = state.categories,
            cards = state.cards,
            accounts = state.accounts,
            vm = vm,
            onClose = { editingId = null }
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