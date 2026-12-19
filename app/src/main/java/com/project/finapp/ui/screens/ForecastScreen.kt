package com.project.finapp.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.project.finapp.data.model.Direction
import com.project.finapp.domain.CategoryTotal
import com.project.finapp.domain.ForecastPeriod
import com.project.finapp.domain.Occurrence
import com.project.finapp.domain.UpcomingItem
import com.project.finapp.domain.forecast
import com.project.finapp.domain.occurrenceFor
import com.project.finapp.domain.summarize
import com.project.finapp.domain.totalOutstanding
import com.project.finapp.ui.common.DetailHeader
import com.project.finapp.ui.common.SectionTitle
import com.project.finapp.ui.common.money
import com.project.finapp.ui.components.ForecastCard
import com.project.finapp.ui.components.UpcomingRow
import com.project.finapp.ui.dialogs.AddTransactionDialog
import com.project.finapp.ui.dialogs.DeleteOccurrenceDialog
import com.project.finapp.ui.theme.GREEN
import com.project.finapp.ui.theme.RED
import com.project.finapp.viewmodel.FinanceViewModel
import androidx.compose.foundation.clickable
import androidx.compose.runtime.saveable.rememberSaveable
import com.project.finapp.ui.components.SortToggle
import com.project.finapp.ui.dialogs.EditEntryRouter

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ForecastScreen(vm: FinanceViewModel, onBack: () -> Unit) {
    val txs by vm.txs.collectAsState()
    val state by vm.appState.collectAsState()

    var editingId by remember { mutableStateOf<Long?>(null) }
    var pendingDelete by remember { mutableStateOf<Occurrence?>(null) }
    // false = soonest first (default), true = latest first
    var descending by rememberSaveable { mutableStateOf(false) }

    val period = ForecastPeriod.fromKey(state.forecastPeriodKey)
    val summary = remember(txs, state.types, state.accounts) {
        summarize(txs, state.types, state.accounts)
    }
    val cardDues = remember(txs, state.cards) { state.cards.totalOutstanding(txs) }
    val fc = remember(txs, state.types, state.forecastPeriodKey, summary.available, cardDues) {
        forecast(txs, state.types, period, summary.available, cardDues)
    }
    val incomeItems = remember(fc, descending) {
        fc.upcoming.filter { it.direction == Direction.IN }.let { if (descending) it.reversed() else it }
    }
    val fixedItems = remember(fc, descending) {
        fc.upcoming.filter { it.direction == Direction.OUT }.let { if (descending) it.reversed() else it }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            DetailHeader(
                "Forecast",
                onBack,
                trailing = {
                    SortToggle(descending = descending, onToggle = { descending = !descending })
                }
            )
        }

        item {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ForecastPeriod.entries.forEach { p ->
                    FilterChip(
                        selected = period == p,
                        onClick = { vm.setForecastPeriod(p) },
                        label = { Text(p.label) }
                    )
                }
            }
        }

        item {
            ForecastCard(
                f = fc,
                available = summary.available,
                infoContent = {
                    Text(
                        "Showing ${fc.title}.\n\n" +
                                "Projected balance = available balance today + income − fixed expenses − anticipated expenses, counted up to the end of the period.\n\n" +
                                "If the period starts after tomorrow, the days in between are included in the balance and shown as \"Until\" in the card.\n\n" +
                                "Anticipated expenses are estimated from your past one-time expenses, by category.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            )
        }

        item {
            ForecastSection(
                title = "Income",
                subtitle = "Expected in ${fc.title}",
                total = fc.expectedIncome,
                totalColor = GREEN,
                categories = fc.incomeSection,
                items = incomeItems,
                showItems = true,
                emptyText = "No income expected in this period.",
                onEdit = { editingId = it.sourceId },
                onDelete = { u -> txs.occurrenceFor(u.sourceId, u.date)?.let { pendingDelete = it } }
            )
        }

        item {
            ForecastSection(
                title = "Fixed expenses",
                subtitle = "Recurring bills, SIPs, EMIs and scheduled payments",
                total = fc.committedOutflows,
                totalColor = RED,
                categories = fc.fixedSection,
                items = fixedItems,
                showItems = true,
                emptyText = "No fixed expenses in this period.",
                onEdit = { editingId = it.sourceId },
                onDelete = { u -> txs.occurrenceFor(u.sourceId, u.date)?.let { pendingDelete = it } }
            )
        }

        item {
            ForecastSection(
                title = "Anticipated expenses",
                subtitle = fc.anticipatedBasis,
                total = fc.projectedVariableSpend,
                totalColor = RED,
                categories = fc.anticipatedSection,
                items = emptyList(),
                showItems = false,
                emptyText = "Not enough spending history yet. Estimates improve as you record one-time expenses.",
                onEdit = {},
                onDelete = {}
            )
        }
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
private fun ForecastSection(
    title: String,
    subtitle: String,
    total: Double,
    totalColor: Color,
    categories: List<CategoryTotal>,
    items: List<UpcomingItem>,
    showItems: Boolean,
    emptyText: String,
    onEdit: (UpcomingItem) -> Unit,
    onDelete: (UpcomingItem) -> Unit
) {
    // Only one category is expanded at a time
    var openCategory by remember { mutableStateOf<String?>(null) }

    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    money(total),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = totalColor
                )
            }

            HorizontalDivider()

            if (categories.isEmpty()) {
                Text(
                    emptyText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            categories.forEach { c ->
                val expanded = showItems && openCategory == c.name
                val countLabel = when {
                    c.count == 0 -> ""
                    showItems -> "${c.count} scheduled"
                    else -> "based on ${c.count} past entries"
                }

                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable(enabled = showItems) {
                            openCategory = if (expanded) null else c.name
                        }
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            c.name,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium
                        )
                        if (countLabel.isNotEmpty()) {
                            Text(
                                countLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Text(
                        money(c.amount),
                        color = Color(c.colorArgb),
                        fontWeight = FontWeight.SemiBold
                    )
                    if (showItems) {
                        Text(
                            if (expanded) "▴" else "▾",
                            modifier = Modifier.padding(start = 8.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (expanded) {
                    items.filter { it.title == c.name }.forEach { u ->
                        UpcomingRow(
                            u = u,
                            color = Color(c.colorArgb),
                            onEdit = { onEdit(u) },
                            onDelete = { onDelete(u) }
                        )
                    }
                }
            }
        }
    }
}