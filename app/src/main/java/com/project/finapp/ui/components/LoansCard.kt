package com.project.finapp.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import com.project.finapp.data.model.Loan
import com.project.finapp.domain.isClosed
import com.project.finapp.domain.label
import com.project.finapp.domain.nextDueMonth
import com.project.finapp.domain.outstanding
import com.project.finapp.ui.common.money

@Composable
fun LoansCard(loans: List<Loan>, onClick: () -> Unit) {
    val active = loans.filter { !it.isClosed() }.sortedBy { it.nextDueMonth() }
    val next = active.firstOrNull()

    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Loans & EMIs",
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

            if (active.isEmpty()) {
                Text(
                    if (loans.isEmpty()) "No loans added. Tap to track an EMI."
                    else "All loans are closed.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Row(Modifier.fillMaxWidth()) {
                    LoanStat("Monthly EMI", money(active.sumOf { it.emiAmount }), Modifier.weight(1f))
                    LoanStat(
                        "Outstanding (est.)",
                        money(active.sumOf { it.outstanding() }),
                        Modifier.weight(1f)
                    )
                }
                next?.let {
                    Text(
                        "Next: ${it.name} · ${it.nextDueMonth().label()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun LoanStat(label: String, value: String, modifier: Modifier = Modifier) {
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