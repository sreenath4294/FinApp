package com.project.finapp.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import com.project.finapp.ui.common.InfoButton
import com.project.finapp.ui.common.LabeledRow
import com.project.finapp.ui.common.money
import com.project.finapp.ui.theme.GREEN
import com.project.finapp.ui.theme.RED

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
                "Next ${f.horizonDays} days",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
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
                        "Projected balance",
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
            LabeledRow("Expected income", money(f.expectedIncome), GREEN)
            LabeledRow("Scheduled payments", money(f.committedOutflows))
            LabeledRow("Everyday spending (est.)", money(f.projectedVariableSpend))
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