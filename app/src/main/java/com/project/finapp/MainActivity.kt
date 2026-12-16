package com.project.finapp

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.room.Room
import com.project.finapp.config.CURRENCY
import com.project.finapp.data.local.AppDatabase
import com.project.finapp.data.model.Frequency
import com.project.finapp.data.model.Transaction
import com.project.finapp.data.model.TxType
import com.project.finapp.domain.Forecast
import com.project.finapp.domain.Summary
import com.project.finapp.domain.UpcomingItem
import com.project.finapp.domain.forecast
import com.project.finapp.domain.summarize
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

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
        viewModelFactory { initializer { FinanceViewModel(db.dao()) } }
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
            MaterialTheme(colorScheme = if (isSystemInDarkTheme()) DarkScheme else LightScheme) {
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

fun showUnlockPrompt(
    activity: FragmentActivity,
    onSuccess: () -> Unit,
    onError: (String) -> Unit
) {
    val authenticators = BiometricManager.Authenticators.BIOMETRIC_STRONG or
            BiometricManager.Authenticators.DEVICE_CREDENTIAL

    val status = BiometricManager.from(activity).canAuthenticate(authenticators)
    if (status != BiometricManager.BIOMETRIC_SUCCESS) {
        onError(
            "No screen lock found. Set a PIN, pattern, or fingerprint in " +
                    "device settings, then tap Unlock. (code $status)"
        )
        return
    }

    val prompt = BiometricPrompt(
        activity,
        ContextCompat.getMainExecutor(activity),
        object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                onSuccess()
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                onError(errString.toString())
            }
        }
    )

    val info = BiometricPrompt.PromptInfo.Builder()
        .setTitle("Unlock Finance Tracker")
        .setAllowedAuthenticators(authenticators)
        .build()

    prompt.authenticate(info)
}

// ---------- Theme and colors ----------

private val LightScheme = lightColorScheme(
    primary = Color(0xFF0B6E69),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFB2EFE9),
    background = Color(0xFFF4F7F6),
    surface = Color.White,
    surfaceVariant = Color(0xFFE6EEEC),
    onSurfaceVariant = Color(0xFF4A5C59)
)

private val DarkScheme = darkColorScheme(
    primary = Color(0xFF6FD6CF),
    onPrimary = Color(0xFF00201E),
    background = Color(0xFF0E1514),
    surface = Color(0xFF162120),
    surfaceVariant = Color(0xFF223130),
    onSurfaceVariant = Color(0xFFBCCBC8)
)

private val GREEN = Color(0xFF2E7D32)
private val RED = Color(0xFFC62828)
private val BLUE = Color(0xFF1565C0)
private val PURPLE = Color(0xFF6A1B9A)
private val HEADER_GRADIENT = listOf(Color(0xFF0B6E69), Color(0xFF1B998B))
private val DAY_MONTH: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM")

fun money(v: Double) = "$CURRENCY%,.2f".format(v)

fun typeColor(t: TxType): Color = when (t) {
    TxType.INCOME -> GREEN
    TxType.EXPENSE -> RED
    TxType.SAVING -> BLUE
    TxType.INVESTMENT -> PURPLE
}

fun typeLabel(t: TxType) = t.name.lowercase().replaceFirstChar { it.uppercase() }

fun freqLabel(f: Frequency) = when (f) {
    Frequency.NONE -> "One-time"
    Frequency.WEEKLY -> "Weekly"
    Frequency.MONTHLY -> "Monthly"
    Frequency.YEARLY -> "Yearly"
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

// ---------- Components ----------

@Composable
fun BalanceHeader(s: Summary) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(Brush.linearGradient(HEADER_GRADIENT))
            .padding(24.dp)
    ) {
        Column {
            Text(
                "Available balance",
                color = Color.White.copy(alpha = 0.8f),
                style = MaterialTheme.typography.labelLarge
            )
            Spacer(Modifier.height(4.dp))
            Text(
                money(s.available),
                color = Color.White,
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(20.dp))
            Row(Modifier.fillMaxWidth()) {
                StatPill("Income", s.income, Color(0xFFA5D6A7), Modifier.weight(1f))
                StatPill("Spent", s.expenses, Color(0xFFEF9A9A), Modifier.weight(1f))
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth()) {
                StatPill("Saved", s.saved, Color(0xFF90CAF9), Modifier.weight(1f))
                StatPill("Invested", s.invested, Color(0xFFCE93D8), Modifier.weight(1f))
            }
        }
    }
}

@Composable
fun StatPill(label: String, value: Double, accent: Color, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(
            label,
            color = Color.White.copy(alpha = 0.75f),
            style = MaterialTheme.typography.labelSmall
        )
        Text(
            money(value),
            color = accent,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun ForecastCard(f: Forecast, available: Double) {
    val planned = f.committedOutflows + f.projectedVariableSpend
    val funds = available + f.expectedIncome
    val used = if (funds > 0) (planned / funds).toFloat().coerceIn(0f, 1f) else 1f
    val positive = f.projectedBalance >= 0

    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp)
    ) {
        Column(
            Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                "Next ${f.horizonDays} days",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                money(f.projectedBalance),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = if (positive) GREEN else RED
            )
            Text(
                "Projected balance",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            LinearProgressIndicator(
                progress = used,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp),
                color = if (used < 0.8f) GREEN else RED,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
            Text(
                "Planned outflows use ${(used * 100).toInt()}% of your available funds",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            HorizontalDivider(Modifier.padding(vertical = 4.dp))
            LabeledRow("Expected income", money(f.expectedIncome), GREEN)
            LabeledRow("Scheduled payments", money(f.committedOutflows))
            LabeledRow("Everyday spending (est.)", money(f.projectedVariableSpend))
        }
    }
}

@Composable
fun LabeledRow(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = valueColor
        )
    }
}

@Composable
fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(top = 4.dp)
    )
}

@Composable
fun UpcomingRow(u: UpcomingItem) {
    val color = typeColor(u.type)
    val sign = if (u.type == TxType.INCOME) "+" else "-"

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(color.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    u.date.dayOfMonth.toString(),
                    color = color,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    u.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    u.date.format(DAY_MONTH),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                "$sign${money(u.amount)}",
                color = color,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FilterRow(selected: TxType?, onSelect: (TxType?) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
            selected = selected == null,
            onClick = { onSelect(null) },
            label = { Text("All") }
        )
        TxType.entries.forEach { t ->
            FilterChip(
                selected = selected == t,
                onClick = { onSelect(if (selected == t) null else t) },
                label = { Text(typeLabel(t)) }
            )
        }
    }
}

@Composable
fun TransactionRow(t: Transaction, onDelete: () -> Unit) {
    val color = typeColor(t.type)
    val sign = if (t.type == TxType.INCOME) "+" else "-"
    val date = Instant.ofEpochMilli(t.date).atZone(ZoneId.systemDefault()).toLocalDate()
    val subtitle = buildList {
        add(typeLabel(t.type))
        add(date.format(DAY_MONTH))
        if (t.frequency != Frequency.NONE) add(freqLabel(t.frequency).lowercase() + " repeat")
        if (t.note.isNotBlank()) add(t.note)
    }.joinToString(" · ")

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            Modifier.padding(start = 16.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .width(4.dp)
                    .height(44.dp)
                    .background(color, RoundedCornerShape(2.dp))
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    t.category,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                "$sign${money(t.amount)}",
                color = color,
                fontWeight = FontWeight.SemiBold
            )
            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = "Delete",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun EmptyState(all: Boolean) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                if (all) "No entries yet" else "Nothing in this category",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "Tap Add entry to log income, spending, savings or investments.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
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