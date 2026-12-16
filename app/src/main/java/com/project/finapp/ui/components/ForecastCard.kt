package com.project.finapp.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.project.finapp.domain.Forecast
import com.project.finapp.ui.common.LabeledRow
import com.project.finapp.ui.common.money
import com.project.finapp.ui.theme.GREEN
import com.project.finapp.ui.theme.RED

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
        }
    }
}