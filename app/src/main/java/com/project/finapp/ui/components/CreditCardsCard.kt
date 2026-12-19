package com.project.finapp.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.project.finapp.data.model.CreditCard
import com.project.finapp.data.model.Transaction
import com.project.finapp.domain.cardSummary
import com.project.finapp.ui.common.DAY_MONTH
import com.project.finapp.ui.common.money
import java.time.LocalDate

@Composable
fun CreditCardsCard(cards: List<CreditCard>, txs: List<Transaction>, onClick: () -> Unit) {
    val today = LocalDate.now()
    val summaries = cards.map { it.cardSummary(txs, today) }
    val totalOutstanding = summaries.sumOf { it.outstanding }
    val totalLimit = cards.sumOf { it.creditLimit }
    val nextIdx = cards.indices.minByOrNull { summaries[it].nextDue }

    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Credit cards",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    "See all ›",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            if (cards.isEmpty()) {
                Text(
                    "No cards added. Tap to add one.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Row(Modifier.fillMaxWidth()) {
                    CardStat("Outstanding", money(totalOutstanding), Modifier.weight(1f))
                    CardStat("Total limit", money(totalLimit), Modifier.weight(1f))
                }
                nextIdx?.let { idx ->
                    Text(
                        "Next due: ${cards[idx].name} · ${summaries[idx].nextDue.format(DAY_MONTH)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun CardStat(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}