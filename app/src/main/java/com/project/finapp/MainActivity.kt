package com.project.finapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.room.Room

class MainActivity : ComponentActivity() {

    private val db by lazy {
        Room.databaseBuilder(applicationContext, AppDatabase::class.java, "finance.db").build()
    }

    private val vm by viewModels<FinanceViewModel> {
        viewModelFactory { initializer { FinanceViewModel(db.dao()) } }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { FinanceScreen(vm) } }
    }
}

private val GREEN = Color(0xFF2E7D32)
private val RED = Color(0xFFC62828)
private val BLUE = Color(0xFF1565C0)
private val PURPLE = Color(0xFF6A1B9A)

fun money(v: Double) = "$CURRENCY%,.2f".format(v)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FinanceScreen(vm: FinanceViewModel) {
    val txs by vm.transactions.collectAsState()
    var showAdd by remember { mutableStateOf(false) }
    val summary = remember(txs) { summarize(txs) }
    val fc = remember(txs) { forecast(txs, 30) }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Finance Tracker") }) },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAdd = true }) {
                Icon(Icons.Default.Add, contentDescription = "Add")
            }
        }
    ) { pad ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(pad),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { SummaryCard(summary) }
            item { ForecastCard(fc) }
            item { Text("Transactions", style = MaterialTheme.typography.titleMedium) }
            items(txs, key = { it.id }) { t ->
                TransactionRow(t, onDelete = { vm.delete(t) })
            }
        }
    }

    if (showAdd) {
        AddTransactionDialog(
            onDismiss = { showAdd = false },
            onSave = { vm.add(it); showAdd = false }
        )
    }
}

@Composable
fun SummaryCard(s: Summary) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Available balance", style = MaterialTheme.typography.labelLarge)
            Text(money(s.available), style = MaterialTheme.typography.headlineMedium)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Stat("Income", s.income, GREEN)
                Stat("Spent", s.expenses, RED)
                Stat("Saved", s.saved, BLUE)
                Stat("Invested", s.invested, PURPLE)
            }
        }
    }
}

@Composable
fun Stat(label: String, value: Double, color: Color) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall)
        Text(money(value), style = MaterialTheme.typography.titleSmall, color = color)
    }
}

@Composable
fun ForecastCard(f: Forecast) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Next ${f.horizonDays} days", style = MaterialTheme.typography.titleMedium)
            Text(
                "Projected balance: ${money(f.projectedBalance)}",
                style = MaterialTheme.typography.titleLarge
            )
            Text("Expected income: ${money(f.expectedIncome)}")
            Text("Scheduled payments: ${money(f.committedOutflows)}")
            Text("Estimated everyday spending: ${money(f.projectedVariableSpend)}")
            HorizontalDivider(Modifier.padding(vertical = 4.dp))
            if (f.upcoming.isEmpty()) {
                Text("No scheduled items due in this window.")
            }
            f.upcoming.take(10).forEach { u ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("${u.date}  ${u.category}")
                    Text(money(u.amount))
                }
            }
        }
    }
}

@Composable
fun TransactionRow(t: Transaction, onDelete: () -> Unit) {
    val color = when (t.type) {
        TxType.INCOME -> GREEN
        TxType.EXPENSE -> RED
        TxType.SAVING -> BLUE
        TxType.INVESTMENT -> PURPLE
    }
    val sign = if (t.type == TxType.INCOME) "+" else "-"
    val repeat = if (t.frequency == Frequency.NONE) "" else " · repeats ${t.frequency.name.lowercase()}"
    val note = if (t.note.isBlank()) "" else " · ${t.note}"

    Card(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(t.category, style = MaterialTheme.typography.titleSmall)
                Text(
                    "${t.type.name.lowercase()}$repeat$note",
                    style = MaterialTheme.typography.labelSmall
                )
            }
            Text("$sign${money(t.amount)}", color = color, style = MaterialTheme.typography.titleSmall)
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "Delete")
            }
        }
    }
}

@Composable
fun AddTransactionDialog(onDismiss: () -> Unit, onSave: (Transaction) -> Unit) {
    var type by remember { mutableStateOf(TxType.EXPENSE) }
    var freq by remember { mutableStateOf(Frequency.NONE) }
    var amount by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New entry") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ChipRow(TxType.entries, type, { it.name.lowercase() }) { type = it }
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = { Text("Amount") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("Category (e.g. Rent, Salary, SIP)") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note (optional)") },
                    singleLine = true
                )
                Text("Repeats", style = MaterialTheme.typography.labelLarge)
                ChipRow(Frequency.entries, freq, { it.name.lowercase() }) { freq = it }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val amt = amount.toDoubleOrNull() ?: return@TextButton
                onSave(
                    Transaction(
                        type = type,
                        amount = amt,
                        category = category.ifBlank { type.name.lowercase() },
                        note = note,
                        frequency = freq,
                        // Recurring items start from today; add a date picker later
                        nextDue = if (freq == Frequency.NONE) null else System.currentTimeMillis()
                    )
                )
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun <T> ChipRow(options: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        options.forEach { o ->
            FilterChip(
                selected = o == selected,
                onClick = { onSelect(o) },
                label = { Text(label(o)) }
            )
        }
    }
}