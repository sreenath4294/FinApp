package com.project.finapp.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import com.project.finapp.config.HomeSection
import com.project.finapp.data.AppState
import com.project.finapp.domain.ForecastPeriod
import com.project.finapp.security.phoneHasScreenLock
import com.project.finapp.security.requestDeviceAuth
import com.project.finapp.ui.dialogs.CurrencyDialog

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    state: AppState,
    onOpen: (Route) -> Unit,
    onCurrency: (String) -> Unit,
    onForecastPeriod: (ForecastPeriod) -> Unit,
    onToggleAppLock: (Boolean) -> Unit,
    onHomeSection: (HomeSection, Boolean) -> Unit,
    onThemeMode: (com.project.finapp.config.ThemeMode) -> Unit,
    onIncludeLiabilities: (Boolean) -> Unit,
    onReplayTour: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as FragmentActivity
    var editingCurrency by remember { mutableStateOf(false) }
    var showNoLock by remember { mutableStateOf(false) }

    // Turning on needs a screen lock on the phone. Turning off needs the phone unlock.
    fun changeAppLock(enable: Boolean) {
        if (enable && !phoneHasScreenLock(context)) {
            showNoLock = true
            return
        }
        requestDeviceAuth(activity, if (enable) "Turn on app lock" else "Turn off app lock") { ok ->
            if (ok) onToggleAppLock(enable)
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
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
            title = "App tour",
            subtitle = "Replay the walkthrough of every feature.",
            onClick = onReplayTour
        )
        SettingsItem(
            title = "Currency",
            subtitle = "Current: ${state.currency}",
            onClick = { editingCurrency = true }
        )
        AppLockRow(
            enabled = state.appLockEnabled,
            onToggle = { changeAppLock(it) }
        )

        AppearanceCard(mode = state.themeMode, onMode = onThemeMode)

        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "Include liabilities in net worth",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        "Subtracts credit card dues and outstanding loans.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = state.includeLiabilities,
                    onCheckedChange = onIncludeLiabilities
                )
            }
        }

        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Forecast period",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    "Used on Home and the Forecast page. You can also change it on the Forecast page.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ForecastPeriod.entries.forEach { p ->
                        FilterChip(
                            selected = state.forecastPeriodKey == p.key,
                            onClick = { onForecastPeriod(p) },
                            label = { Text(p.label) }
                        )
                    }
                }
            }
        }

        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    "Home sections",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    "Choose which cards appear on Home. Balance and Recent transactions always show.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                HomeSection.entries.forEach { section ->
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            section.label,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = section in state.homeSections,
                            onCheckedChange = { onHomeSection(section, it) }
                        )
                    }
                }
            }
        }
    }

    if (editingCurrency) {
        CurrencyDialog(
            current = state.currency,
            onDismiss = { editingCurrency = false },
            onSave = {
                onCurrency(it)
                editingCurrency = false
            }
        )
    }

    if (showNoLock) {
        AlertDialog(
            onDismissRequest = { showNoLock = false },
            shape = RoundedCornerShape(28.dp),
            title = { Text("No screen lock found", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Set a PIN, pattern, password, or fingerprint in your phone's settings first, then come back to turn on app lock."
                )
            },
            confirmButton = {
                TextButton(onClick = { showNoLock = false }) { Text("OK") }
            }
        )
    }
}

@Composable
private fun AppLockRow(enabled: Boolean, onToggle: (Boolean) -> Unit) {
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
        Row(
            Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    "App lock",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    if (enabled) "On. Unlock with your fingerprint, face, or phone screen lock."
                    else "Off. Anyone with your unlocked phone can open the app.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(checked = enabled, onCheckedChange = onToggle)
        }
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