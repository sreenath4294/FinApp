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
import com.project.finapp.data.model.Direction
import com.project.finapp.data.model.Transaction
import com.project.finapp.data.model.TransactionType
import com.project.finapp.domain.Summary
import com.project.finapp.domain.summarize
import com.project.finapp.ui.common.DetailHeader
import com.project.finapp.ui.common.InfoButton
import com.project.finapp.ui.common.LabeledRow
import com.project.finapp.ui.common.accent
import com.project.finapp.ui.common.money
import com.project.finapp.ui.theme.GREEN
import com.project.finapp.ui.theme.RED

@Composable
fun BalanceScreen(txs: List<Transaction>, state: AppState, onBack: () -> Unit) {
    val summary = remember(txs, state.types) { summarize(txs, state.types) }
    val inTypes = state.types.filter { it.direction == Direction.IN }
    val outTypes = state.types.filter {
        it.direction == Direction.OUT && it.id != TransactionType.CARD_PAYMENT
    }
    val totalIn = inTypes.sumOf { summary.totalsByType[it.id] ?: 0.0 }
    val totalOut = outTypes.sumOf { summary.totalsByType[it.id] ?: 0.0 }

    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        DetailHeader("Available balance", onBack)

        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
            Row(
                Modifier.padding(start = 20.dp, end = 8.dp, top = 20.dp, bottom = 20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    money(summary.available),
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Bold,
                    color = if (summary.available >= 0) GREEN else RED,
                    modifier = Modifier.weight(1f)
                )
                InfoButton(title = "How it's counted") {
                    Text(
                        "Available balance = total money in − total money out, counted up to today.\n\n" +
                                "• One-time entries count on their date.\n" +
                                "• Recurring entries count each occurrence from their start date through today.\n" +
                                "• Savings and investments are money out, so they reduce this number. Net worth adds them back.\n" +
                                "• Future-dated entries aren't counted yet. See Forecast for what's coming.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        TypeBreakdownCard("Money in", inTypes, summary, totalIn, GREEN)
        TypeBreakdownCard("Money out", outTypes, summary, totalOut, RED)
    }
}

@Composable
private fun TypeBreakdownCard(
    title: String,
    types: List<TransactionType>,
    summary: Summary,
    total: Double,
    totalColor: Color
) {
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            types.forEach { t ->
                LabeledRow(t.name, money(summary.totalsByType[t.id] ?: 0.0), t.accent())
            }
            HorizontalDivider()
            LabeledRow("Total", money(total), totalColor)
        }
    }
}