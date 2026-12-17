package com.project.finapp.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.project.finapp.data.AppState
import com.project.finapp.data.model.Transaction
import com.project.finapp.domain.netWorth
import com.project.finapp.domain.summarize
import com.project.finapp.ui.common.DetailHeader
import com.project.finapp.ui.common.InfoButton
import com.project.finapp.ui.common.LabeledRow
import com.project.finapp.ui.common.money
import com.project.finapp.ui.theme.GREEN
import com.project.finapp.ui.theme.RED

@Composable
fun NetWorthScreen(txs: List<Transaction>, state: AppState, onBack: () -> Unit) {
    val summary = remember(txs, state.types) { summarize(txs, state.types) }
    val nw = remember(summary, state.types) { netWorth(summary, state.types) }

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
                        "Available balance plus everything you've set aside in money-out types marked as counts toward net worth. Savings and Investments are included by default.\n\n" +
                                "Those amounts already left your available balance, so they're added back here to show your total position.",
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
                nw.items.forEach { item ->
                    LabeledRow("+ ${item.name}", money(item.amount), Color(item.colorArgb))
                }
                if (nw.items.isEmpty()) {
                    Text(
                        "No types are marked to count toward net worth. Add one in Settings → Transaction types.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                HorizontalDivider()
                LabeledRow("Net worth", money(nw.total), if (nw.total >= 0) GREEN else RED)
            }
        }
    }
}