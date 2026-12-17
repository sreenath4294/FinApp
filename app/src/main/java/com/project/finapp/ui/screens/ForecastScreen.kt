package com.project.finapp.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.project.finapp.data.model.Transaction
import com.project.finapp.domain.forecast
import com.project.finapp.domain.summarize
import com.project.finapp.ui.common.DetailHeader
import com.project.finapp.ui.common.SectionTitle
import com.project.finapp.ui.common.accent
import com.project.finapp.ui.components.ForecastCard
import com.project.finapp.ui.components.UpcomingRow
import com.project.finapp.ui.dialogs.AddTransactionDialog
import com.project.finapp.ui.dialogs.DeleteEntryDialog
import com.project.finapp.viewmodel.FinanceViewModel

@Composable
fun ForecastScreen(vm: FinanceViewModel, onBack: () -> Unit) {
    val txs by vm.txs.collectAsState()
    val state by vm.appState.collectAsState()

    var editingId by remember { mutableStateOf<Long?>(null) }
    var pendingDelete by remember { mutableStateOf<Transaction?>(null) }
    val editing = editingId?.let { id -> txs.firstOrNull { it.id == id } }

    val summary = remember(txs, state.types) { summarize(txs, state.types) }
    val fc = remember(txs, state.types, state.forecastDays, summary.available) {
        forecast(txs, state.types, state.forecastDays, summary.available)
    }
    val typesById = remember(state.types) { state.types.associateBy { it.id } }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { DetailHeader("Forecast", onBack) }

        item {
            ForecastCard(
                f = fc,
                available = summary.available,
                infoContent = {
                    Text(
                        "Looking ${state.forecastDays} days ahead. Change the window in Settings.\n\n" +
                                "Projected balance = available balance + expected income − scheduled payments − estimated everyday spending.\n\n" +
                                "Everyday spending is your average one-time expense per day over the last 90 days, applied across the window.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            )
        }

        item { SectionTitle("Everything coming up") }
        if (fc.upcoming.isEmpty()) {
            item {
                Text(
                    "Nothing scheduled in this window.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(fc.upcoming) { u ->
                UpcomingRow(
                    u = u,
                    color = typesById[u.typeId]?.accent() ?: MaterialTheme.colorScheme.primary,
                    onEdit = { editingId = u.sourceId },
                    onDelete = { pendingDelete = txs.firstOrNull { it.id == u.sourceId } }
                )
            }
        }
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

    pendingDelete?.let { t ->
        DeleteEntryDialog(
            t = t,
            onConfirm = {
                vm.deleteTransaction(t)
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null }
        )
    }
}