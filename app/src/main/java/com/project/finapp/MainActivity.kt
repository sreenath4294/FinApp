package com.project.finapp

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.room.Room
import com.project.finapp.config.CURRENCY
import com.project.finapp.data.TransactionRepository
import com.project.finapp.data.local.AppDatabase
import com.project.finapp.data.model.Frequency
import com.project.finapp.data.model.Transaction
import com.project.finapp.data.model.TxType
import com.project.finapp.domain.forecast
import com.project.finapp.domain.summarize
import com.project.finapp.security.DbKeyManager
import com.project.finapp.security.showUnlockPrompt
import com.project.finapp.ui.common.freqLabel
import com.project.finapp.ui.common.typeLabel
import com.project.finapp.ui.components.BalanceHeader
import com.project.finapp.ui.common.EmptyState
import com.project.finapp.ui.components.FilterRow
import com.project.finapp.ui.components.ForecastCard
import com.project.finapp.ui.common.SectionTitle
import com.project.finapp.ui.components.TransactionRow
import com.project.finapp.ui.components.UpcomingRow
import com.project.finapp.ui.theme.FinanceTheme
import com.project.finapp.viewmodel.FinanceViewModel

class MainActivity : FragmentActivity() {

    private val db by lazy {
        Room.databaseBuilder(applicationContext, AppDatabase::class.java, "finance.db")
            .openHelperFactory(
                net.zetetic.database.sqlcipher.SupportOpenHelperFactory(
                    DbKeyManager.getPassphrase(applicationContext)
                )
            )
            .build()
    }

    private val vm by viewModels<FinanceViewModel> {
        viewModelFactory {
            initializer { FinanceViewModel(TransactionRepository(db.dao())) }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        System.loadLibrary("sqlcipher")
        super.onCreate(savedInstanceState)
        // Blocks screenshots, screen recording, and recent-apps previews
        window.setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE
        )

        setContent {
            FinanceTheme {
                var unlocked by remember { mutableStateOf(false) }
                if (unlocked) {
                    FinanceScreen(vm)
                } else {
                    LockScreen(onUnlocked = { unlocked = true })
                }
            }
        }
    }
}

// ---------- Lock screen ----------

@Composable
fun LockScreen(onUnlocked: () -> Unit) {
    val activity = LocalContext.current as FragmentActivity
    var message by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        showUnlockPrompt(activity, onUnlocked) { message = it }
    }

    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(24.dp)
        ) {
            Text("Finance Tracker is locked", style = MaterialTheme.typography.titleMedium)
            if (message.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                Text(
                    message,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center
                )
            }
            Spacer(Modifier.height(16.dp))
            Button(onClick = {
                showUnlockPrompt(activity, onUnlocked) { message = it }
            }) {
                Text("Unlock")
            }
        }
    }
}

// ---------- Screen ----------

@Composable
fun FinanceScreen(vm: FinanceViewModel) {
    val txs by vm.transactions.collectAsState()
    var showAdd by remember { mutableStateOf(false) }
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
            modifier = Modifier
                .fillMaxSize()
                .padding(pad),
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
                    TransactionRow(t, onDelete = { vm.delete(t) })
                }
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

// ---------- Add entry dialog ----------

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddTransactionDialog(onDismiss: () -> Unit, onSave: (Transaction) -> Unit) {
    var type by remember { mutableStateOf(TxType.EXPENSE) }
    var freq by remember { mutableStateOf(Frequency.NONE) }
    var amount by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    val parsed = amount.toDoubleOrNull()
    val valid = parsed != null && parsed > 0

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        title = { Text("New entry", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TxType.entries.forEach { t ->
                        FilterChip(
                            selected = type == t,
                            onClick = { type = t },
                            label = { Text(typeLabel(t)) }
                        )
                    }
                }
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = { Text("Amount") },
                    prefix = { Text(CURRENCY) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("Category (e.g. Rent, Salary, SIP)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    "Repeats",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Frequency.entries.forEach { f ->
                        FilterChip(
                            selected = freq == f,
                            onClick = { freq = f },
                            label = { Text(freqLabel(f)) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = valid,
                onClick = {
                    val amt = parsed ?: return@TextButton
                    onSave(
                        Transaction(
                            type = type,
                            amount = amt,
                            category = category.ifBlank { typeLabel(type) },
                            note = note,
                            frequency = freq,
                            nextDue = if (freq == Frequency.NONE) null else System.currentTimeMillis()
                        )
                    )
                }
            ) { Text("Save", fontWeight = FontWeight.SemiBold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}