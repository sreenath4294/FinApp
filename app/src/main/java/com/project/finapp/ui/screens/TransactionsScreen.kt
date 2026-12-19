package com.project.finapp.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.project.finapp.data.model.Direction
import com.project.finapp.data.model.TransactionType
import com.project.finapp.domain.Occurrence
import com.project.finapp.domain.occurrencesBetween
import com.project.finapp.domain.toLocalDate
import com.project.finapp.ui.common.DetailHeader
import com.project.finapp.ui.common.money
import com.project.finapp.ui.components.FilterRow
import com.project.finapp.ui.components.TransactionRow
import com.project.finapp.ui.dialogs.AddTransactionDialog
import com.project.finapp.ui.dialogs.DeleteOccurrenceDialog
import com.project.finapp.ui.theme.GREEN
import com.project.finapp.ui.theme.RED
import com.project.finapp.viewmodel.FinanceViewModel
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import androidx.compose.runtime.saveable.rememberSaveable
import com.project.finapp.ui.components.SortToggle
import com.project.finapp.ui.dialogs.EditEntryRouter

private val DATE_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE, d MMM yyyy")
private val MONTH_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("MMMM yyyy")

// How many months ahead the user can browse
private const val MONTHS_AHEAD = 12L

@Composable
fun TransactionsScreen(vm: FinanceViewModel, onBack: () -> Unit) {
    val txs by vm.txs.collectAsState()
    val state by vm.appState.collectAsState()

    var showAdd by remember { mutableStateOf(false) }
    var editingId by remember { mutableStateOf<Long?>(null) }
    var pendingDelete by remember { mutableStateOf<Occurrence?>(null) }
    var selectedType by remember { mutableStateOf<String?>(null) }
    var month by remember { mutableStateOf(YearMonth.now()) }
    // true = newest first (default), false = oldest first
    var descending by rememberSaveable { mutableStateOf(true) }

    val typesById = remember(state.types) { state.types.associateBy { it.id } }
    val currentMonth = YearMonth.now()

    // Earliest month with any history, never later than the current month
    val earliestMonth = remember(txs) {
        txs.minOfOrNull { YearMonth.from(it.date.toLocalDate()) }
            ?.let { minOf(it, currentMonth) }
            ?: currentMonth
    }

    // Every occurrence in the selected month: past ones are actuals, later ones are scheduled
    val monthOcc = remember(txs, month) {
        occurrencesBetween(txs, month.atDay(1), month.atEndOfMonth())
    }

    // Totals ignore the type filter
    val income = monthOcc
        .filter { directionOf(it.source.type, typesById) == Direction.IN }
        .sumOf { it.source.amount }
    val expenses = monthOcc
        .filter { directionOf(it.source.type, typesById) == Direction.OUT }
        .filter { it.source.type != TransactionType.CARD_PAYMENT }
        .sumOf { it.source.amount }
    val net = income - expenses

    // List for the selected month, filtered by type, grouped by date in the chosen order
    val groups = remember(monthOcc, selectedType, descending) {
        val ordered = monthOcc
            .filter { selectedType == null || it.source.type == selectedType }
            .sortedWith(
                if (descending) {
                    compareByDescending<Occurrence> { it.date }.thenByDescending { it.source.id }
                } else {
                    compareBy<Occurrence> { it.date }.thenBy { it.source.id }
                }
            )
        // groupBy keeps first-seen order, so the day groups follow the sort above
        ordered.groupBy { it.date }.toList()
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
                "Transactions",
                onBack,
                trailing = {
                    SortToggle(descending = descending, onToggle = { descending = !descending })
                }
            )

            MonthNavigator(
                month = month,
                canPrev = month.isAfter(earliestMonth),
                canNext = month.isBefore(currentMonth.plusMonths(MONTHS_AHEAD)),
                onPrev = { month = month.minusMonths(1) },
                onNext = { month = month.plusMonths(1) }
            )

            MonthTotals(income = income, expenses = expenses, net = net)

            Text(
                when {
                    month.isAfter(currentMonth) ->
                        "Scheduled items only. Anticipated expenses are not included."
                    month == currentMonth ->
                        "Includes scheduled items still to come this month."
                    else -> ""
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            FilterRow(
                types = state.types,
                selected = selectedType,
                onSelect = { selectedType = it }
            )

            if (groups.isEmpty()) {
                Text(
                    if (selectedType == null) {
                        "No transactions in ${month.format(MONTH_FMT)}."
                    } else {
                        "Nothing in this category for ${month.format(MONTH_FMT)}."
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
private fun MonthNavigator(
    month: YearMonth,
    canPrev: Boolean,
    canNext: Boolean,
    onPrev: () -> Unit,
    onNext: () -> Unit
) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onPrev, enabled = canPrev) {
            Icon(Icons.Default.KeyboardArrowLeft, contentDescription = "Previous month")
        }
        Text(
            month.format(MONTH_FMT),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f)
        )
        IconButton(onClick = onNext, enabled = canNext) {
            Icon(Icons.Default.KeyboardArrowRight, contentDescription = "Next month")
        }
    }
}

@Composable
private fun MonthTotals(income: Double, expenses: Double, net: Double) {
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
        Row(Modifier.fillMaxWidth().padding(16.dp)) {
            TotalCell("Income", income, GREEN, Modifier.weight(1f))
            TotalCell("Expenses", expenses, RED, Modifier.weight(1f))
            TotalCell(
                "Net",
                net,
                if (net >= 0) GREEN else RED,
                Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun TotalCell(label: String, value: Double, color: Color, modifier: Modifier) {
    Column(modifier) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            money(value),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = color,
            maxLines = 1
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

private fun directionOf(typeId: String, typesById: Map<String, TransactionType>): Direction =
    typesById[typeId]?.direction ?: Direction.OUT

private fun fallbackType(id: String) = TransactionType(id, id, Direction.OUT, 0xFF757575L)