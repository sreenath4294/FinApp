package com.project.finapp.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.project.finapp.data.model.Asset
import com.project.finapp.domain.netWorth
import com.project.finapp.domain.summarize
import com.project.finapp.ui.common.DAY_MONTH
import com.project.finapp.ui.common.DetailHeader
import com.project.finapp.ui.common.InfoButton
import com.project.finapp.ui.common.LabeledRow
import com.project.finapp.ui.common.money
import com.project.finapp.ui.components.RowActionsMenu
import com.project.finapp.ui.dialogs.AssetDialog
import com.project.finapp.ui.theme.GREEN
import com.project.finapp.ui.theme.RED
import com.project.finapp.viewmodel.FinanceViewModel
import java.time.LocalDate

private val ASSET_COLOR = Color(0xFF00695C)

@Composable
fun NetWorthScreen(vm: FinanceViewModel, onBack: () -> Unit) {
    val txs by vm.txs.collectAsState()
    val state by vm.appState.collectAsState()

    var showAddAsset by remember { mutableStateOf(false) }
    var editingAsset by remember { mutableStateOf<Asset?>(null) }
    var pendingDelete by remember { mutableStateOf<Asset?>(null) }

    val summary = remember(txs, state.types, state.accounts) {
        summarize(txs, state.types, state.accounts)
    }
    val nw = remember(summary, state.types, state.assets, state.cards, state.loans, txs, state.includeLiabilities) {
        netWorth(summary, state.types, state.assets, state.cards, state.loans, txs, state.includeLiabilities)
    }

    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        DetailHeader("Net worth", onBack)

        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
            Row(
                Modifier.padding(start = 20.dp, end = 8.dp, top = 20.dp, bottom = 20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    money(nw.total),
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Bold,
                    color = if (nw.total >= 0) GREEN else RED,
                    modifier = Modifier.weight(1f)
                )
                InfoButton(title = "How net worth is calculated") {
                    Text(
                        "Net worth = available balance + savings and investments + asset values" +
                                (if (nw.includeLiabilities) " − credit card dues and loans outstanding." else ".") +
                                "\n\nSavings and investments are added back because they already left your balance. " +
                                "Assets are added at their estimated value.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Breakdown", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                LabeledRow("Available balance", money(nw.available))
                nw.typeItems.forEach { item ->
                    LabeledRow("+ ${item.name}", money(item.amount), Color(item.colorArgb))
                }
                LabeledRow("+ Assets", money(nw.assetsTotal), ASSET_COLOR)
                if (nw.includeLiabilities) {
                    LabeledRow("− Liabilities", money(nw.liabilitiesTotal), RED)
                } else {
                    Text(
                        "Liabilities are excluded. Change this in Settings.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                HorizontalDivider()
                LabeledRow("Net worth", money(nw.total), if (nw.total >= 0) GREEN else RED)
            }
        }

        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Assets",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { showAddAsset = true }) { Text("+ Add asset") }
                }
                Text(
                    "Estimated current value of FDs, gold, property and other holdings.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (state.assets.isEmpty()) {
                    Text(
                        "No assets added yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                state.assets.forEach { a ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                a.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "${a.kind.label} · valued ${LocalDate.ofEpochDay(a.valuedOnEpochDay).format(DAY_MONTH)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            money(a.estimatedValue),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = ASSET_COLOR
                        )
                        RowActionsMenu(
                            onEdit = { editingAsset = a },
                            onDelete = { pendingDelete = a }
                        )
                    }
                }
            }
        }

        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Liabilities", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(
                    if (nw.includeLiabilities) "Included in net worth."
                    else "Excluded from net worth. Change this in Settings.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (nw.liabilities.isEmpty()) {
                    Text(
                        "No card dues or loans outstanding.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                nw.liabilities.forEach { item ->
                    LabeledRow("− ${item.name}", money(item.amount), RED)
                }
            }
        }
    }

    if (showAddAsset) {
        AssetDialog(
            onDismiss = { showAddAsset = false },
            onSave = {
                vm.addAsset(it)
                showAddAsset = false
            }
        )
    }

    editingAsset?.let { a ->
        AssetDialog(
            initial = a,
            onDismiss = { editingAsset = null },
            onSave = {
                vm.updateAsset(it)
                editingAsset = null
            }
        )
    }

    pendingDelete?.let { a ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete asset?", fontWeight = FontWeight.Bold) },
            text = {
                Text("\"${a.name}\" will be removed from net worth. Any purchase entry in Transactions stays.")
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.deleteAsset(a.id)
                    pendingDelete = null
                }) {
                    Text(
                        "Delete",
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("Cancel") } }
        )
    }
}