package com.project.finapp.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.project.finapp.config.FORECAST_OPTIONS
import com.project.finapp.data.AppState
import com.project.finapp.ui.dialogs.TextInputDialog

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    state: AppState,
    onOpen: (Route) -> Unit,
    onCurrency: (String) -> Unit,
    onForecastDays: (Int) -> Unit
) {
    var editingCurrency by remember { mutableStateOf(false) }

    Column(
        Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            "Settings",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )

        SettingsItem(
            title = "Categories",
            subtitle = "${state.categories.size} saved. Shown as suggestions when adding entries.",
            onClick = { onOpen(Route.Categories) }
        )
        SettingsItem(
            title = "Transaction types",
            subtitle = "${state.types.size} types. Defaults plus your own.",
            onClick = { onOpen(Route.Types) }
        )
        SettingsItem(
            title = "Currency symbol",
            subtitle = "Currently ${state.currency}",
            onClick = { editingCurrency = true }
        )

        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Forecast window",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    "How far ahead the forecast looks",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FORECAST_OPTIONS.forEach { days ->
                        FilterChip(
                            selected = state.forecastDays == days,
                            onClick = { onForecastDays(days) },
                            label = { Text("$days days") }
                        )
                    }
                }
            }
        }
    }

    if (editingCurrency) {
        TextInputDialog(
            title = "Currency symbol",
            label = "Symbol, for example \$, ₹ or €",
            initial = state.currency,
            onDismiss = { editingCurrency = false },
            onSave = {
                onCurrency(it)
                editingCurrency = false
            }
        )
    }
}

@Composable
private fun SettingsItem(title: String, subtitle: String, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp)
    ) {
        Row(
            Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                "›",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}