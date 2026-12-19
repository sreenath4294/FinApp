package com.project.finapp.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.project.finapp.domain.Forecast
import com.project.finapp.ui.common.DAY_MONTH
import com.project.finapp.ui.common.InfoButton
import com.project.finapp.ui.common.LabeledRow
import com.project.finapp.ui.common.money
import com.project.finapp.ui.theme.GREEN
import com.project.finapp.ui.theme.RED
import kotlin.math.abs

@Composable
fun ForecastCard(
    f: Forecast,
    available: Double,
    onClick: (() -> Unit)? = null,
    infoContent: (@Composable () -> Unit)? = null
) {
    val planned = f.committedOutflows + f.projectedVariableSpend
    val funds = available + f.expectedIncome
    val used = if (funds > 0) (planned / funds).toFloat().coerceIn(0f, 1f) else 1f
    val positive = f.projectedBalance >= 0
    val dates = f.periodStart.format(DAY_MONTH) + " – " + f.periodEnd.format(DAY_MONTH)

    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = RoundedCornerShape(24.dp)
    ) {
        Column(
            Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                f.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                dates,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        money(f.projectedBalance),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (positive) GREEN else RED
                    )
                    Text(
                        "Projected balance at end of period",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (infoContent != null) {
                    InfoButton(title = "How the projection works", content = infoContent)
                }
            }

            LinearProgressIndicator(
                progress = { used },
                modifier = Modifier.fillMaxWidth().height(8.dp),
                color = if (used < 0.8f) GREEN else RED,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
            Text(
                "Planned outflows use ${(used * 100).toInt()}% of your available funds",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            HorizontalDivider(Modifier.padding(vertical = 4.dp))

            if (f.bridgeDays > 0) {
                LabeledRow(
                    "Until ${f.periodStart.format(DAY_MONTH)}",
                    signed(f.bridgeNet),
                    if (f.bridgeNet >= 0) GREEN else RED
                )
            }
            LabeledRow("Expected income", money(f.expectedIncome), GREEN)
            LabeledRow("Fixed expenses", money(f.committedOutflows))
            LabeledRow("Anticipated expenses", money(f.projectedVariableSpend))

            if (f.cardDues > 0) LabeledRow("Card dues", money(f.cardDues))

            if (onClick != null) {
                Text(
                    "Tap for details ›",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun signed(v: Double): String = (if (v >= 0) "+" else "-") + money(abs(v))