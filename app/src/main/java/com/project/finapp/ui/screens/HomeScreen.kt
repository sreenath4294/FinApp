package com.project.finapp.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.project.finapp.config.HomeSection
import com.project.finapp.data.model.Direction
import com.project.finapp.data.model.TransactionType
import com.project.finapp.domain.ForecastPeriod
import com.project.finapp.domain.Occurrence
import com.project.finapp.domain.forecast
import com.project.finapp.domain.netWorth
import com.project.finapp.domain.occurrenceFor
import com.project.finapp.domain.occurrencesBetween
import com.project.finapp.domain.scheduledUpcoming
import com.project.finapp.domain.summarize
import com.project.finapp.ui.common.DAY_MONTH
import com.project.finapp.ui.common.accent
import com.project.finapp.ui.common.money
import com.project.finapp.ui.components.BalanceHeader
import com.project.finapp.ui.components.ForecastCard
import com.project.finapp.ui.components.LoansCard
import com.project.finapp.ui.components.NetWorthCard
import com.project.finapp.ui.components.RowActionsMenu
import com.project.finapp.ui.components.SortToggle
import com.project.finapp.ui.components.SwipeToDeleteRow
import com.project.finapp.ui.components.UpcomingRow
import com.project.finapp.ui.components.AccountsCard
import com.project.finapp.ui.dialogs.AddTransactionDialog
import com.project.finapp.ui.dialogs.DeleteOccurrenceDialog
import com.project.finapp.ui.dialogs.EditEntryRouter
import com.project.finapp.viewmodel.FinanceViewModel
import java.time.LocalDate
import com.project.finapp.ui.components.CreditCardsCard

@Composable
fun HomeScreen(
    vm: FinanceViewModel,
    onOpenBalance: () -> Unit,
    onOpenNetWorth: () -> Unit,
    onOpenForecast: () -> Unit,
    onOpenTransactions: () -> Unit,
    onOpenScheduled: () -> Unit,
    onOpenLoans: () -> Unit,
    onOpenCards: () -> Unit,
    onOpenAccounts: () -> Unit
) {
    val txs by vm.txs.collectAsState()
    val state by vm.appState.collectAsState()

    var showAdd by remember { mutableStateOf(false) }
    var editingId by remember { mutableStateOf<Long?>(null) }
    var pendingDelete by remember { mutableStateOf<Occurrence?>(null) }
    // true = newest first (default), false = oldest first. Applies to Recent transactions.
    var recentDescending by rememberSaveable { mutableStateOf(true) }

    val typesById = remember(state.types) { state.types.associateBy { it.id } }
    val summary = remember(txs, state.types) { summarize(txs, state.types) }
    val nw = remember(summary, state.types) { netWorth(summary, state.types) }
    val period = ForecastPeriod.fromKey(state.forecastPeriodKey)
    val fc = remember(txs, state.types, state.forecastPeriodKey, summary.available) {
        forecast(txs, state.types, period, summary.available)
    }
    val recent = remember(txs, recentDescending) {
        val latest = occurrencesBetween(txs, LocalDate.MIN, LocalDate.now())
            .sortedWith(compareByDescending<Occurrence> { it.date }.thenByDescending { it.source.id })
            .take(5)
        if (recentDescending) latest else latest.reversed()
    }
    val scheduled = remember(txs, state.types) { scheduledUpcoming(txs, state.types) }
    val firstName = state.profile.name.trim().substringBefore(' ')
    val shown = state.homeSections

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
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(
                    if (firstName.isNotBlank()) "Hi, $firstName" else "Hi there",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            // Always shown
            item { BalanceHeader(summary, state.types, onClick = onOpenBalance) }

            if (HomeSection.NET_WORTH in shown) {
                item { NetWorthCard(total = nw.total, onClick = onOpenNetWorth) }
            }
            if (HomeSection.FORECAST in shown) {
                item { ForecastCard(fc, summary.available, onClick = onOpenForecast) }
            }
            if (HomeSection.LOANS in shown) {
                item { LoansCard(loans = state.loans, onClick = onOpenLoans) }
            }
            if (HomeSection.CARDS in shown) {
                item { CreditCardsCard(cards = state.cards, txs = txs, onClick = onOpenCards) }
            }
            if (HomeSection.ACCOUNTS in shown) {
                item {
                    AccountsCard(
                        accounts = state.accounts,
                        txs = txs,
                        types = state.types,
                        onClick = onOpenAccounts
                    )
                }
            }

            item { SectionHeader("Coming up", onClick = onOpenForecast) }
            if (fc.upcoming.isEmpty()) {
                item { HintText("Nothing scheduled for ${fc.title}.") }
            } else {
                items(fc.upcoming.take(3)) { u ->
                    UpcomingRow(
                        u = u,
                        color = typesById[u.typeId]?.accent() ?: MaterialTheme.colorScheme.primary,
                        onEdit = { editingId = u.sourceId },
                        onDelete = { txs.occurrenceFor(u.sourceId, u.date)?.let { pendingDelete = it } }
                    )
                }
            }

            // Always shown
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) {
                        SectionHeader("Recent transactions", onClick = onOpenTransactions)
                    }
                    SortToggle(
                        descending = recentDescending,
                        onToggle = { recentDescending = !recentDescending }
                    )
                }
            }
            if (recent.isEmpty()) {
                item { HintText("No past entries yet. Tap Add entry to log your first one.") }
            } else {
                items(recent, key = { "${it.source.id}_${it.date.toEpochDay()}" }) { occ ->
                    RecentRow(
                        occ = occ,
                        type = typesById[occ.source.type] ?: fallbackType(occ.source.type),
                        onEdit = { editingId = occ.source.id },
                        onDelete = { pendingDelete = occ }
                    )
                }
            }

            item { SectionHeader("Scheduled", onClick = onOpenScheduled) }
            if (scheduled.isEmpty()) {
                item { HintText("Nothing scheduled in the next 12 months.") }
            } else {
                items(
                    scheduled.take(3),
                    key = { "sched_${it.sourceId}_${it.date.toEpochDay()}" }
                ) { u ->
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

@Composable
private fun SectionHeader(title: String, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f)
        )
        Text(
            "See all ›",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun HintText(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun RecentRow(
    occ: Occurrence,
    type: TransactionType,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val t = occ.source
    val color = type.accent()
    val sign = if (type.direction == Direction.IN) "+" else "-"
    val date = occ.date.format(DAY_MONTH)

    SwipeToDeleteRow(onDelete = onDelete) {
        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
            Row(
                Modifier.padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        t.category,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        "${type.name} · $date",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    "$sign${money(t.amount)}",
                    color = color,
                    fontWeight = FontWeight.SemiBold
                )
                RowActionsMenu(onEdit = onEdit, onDelete = onDelete)
            }
        }
    }
}

private fun fallbackType(id: String) = TransactionType(id, id, Direction.OUT, 0xFF757575L)