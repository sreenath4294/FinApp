package com.project.finapp.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.project.finapp.viewmodel.FinanceViewModel

sealed class Route {
    data object Home : Route()
    data object Transactions : Route()
    data object Scheduled : Route()
    data object Balance : Route()
    data object NetWorth : Route()
    data object Forecast : Route()
    data object Profile : Route()
    data object Settings : Route()
    data object Categories : Route()
    data object Types : Route()
    data object Loans : Route()
    data object Cards : Route()
    data object Accounts : Route()
}

@Composable
fun AppRoot(vm: FinanceViewModel) {
    val state by vm.appState.collectAsState()
    val txs by vm.txs.collectAsState()
    var route by remember { mutableStateOf<Route>(Route.Home) }
    // Stays unlocked through rotation; a fresh app launch locks again
    var unlocked by rememberSaveable { mutableStateOf(false) }

    val ready = state.loaded && state.onboarded
    val locked = ready && state.appLockEnabled && !unlocked
    val isMainTab = route == Route.Home || route == Route.Profile || route == Route.Settings

    BackHandler(enabled = ready && !locked && !isMainTab) {
        route = when (route) {
            Route.Categories, Route.Types -> Route.Settings
            else -> Route.Home
        }
    }

    when {
        !state.loaded -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }

        !state.onboarded -> OnboardingScreen { profile, categories, appLock ->
            vm.completeOnboarding(profile, categories, appLock)
            unlocked = true
        }

        locked -> LockScreen(onUnlocked = { unlocked = true })

        else -> Column(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f)) {
                when (route) {
                    Route.Home -> HomeScreen(
                        vm = vm,
                        onOpenBalance = { route = Route.Balance },
                        onOpenNetWorth = { route = Route.NetWorth },
                        onOpenForecast = { route = Route.Forecast },
                        onOpenTransactions = { route = Route.Transactions },
                        onOpenScheduled = { route = Route.Scheduled },
                        onOpenLoans = { route = Route.Loans },
                        onOpenCards = { route = Route.Cards },
                        onOpenAccounts = { route = Route.Accounts }
                    )

                    Route.Transactions -> TransactionsScreen(
                        vm = vm,
                        onBack = { route = Route.Home }
                    )

                    Route.Scheduled -> ScheduledScreen(
                        vm = vm,
                        onBack = { route = Route.Home }
                    )

                    Route.Loans -> LoansScreen(
                        vm = vm,
                        onBack = { route = Route.Home }
                    )

                    Route.Cards -> CreditCardsScreen(
                        vm = vm,
                        onBack = { route = Route.Home }
                    )

                    Route.Accounts -> AccountsScreen(
                        vm = vm,
                        onBack = { route = Route.Home }
                    )

                    Route.Balance -> BalanceScreen(
                        txs = txs,
                        state = state,
                        onBack = { route = Route.Home }
                    )

                    Route.NetWorth -> NetWorthScreen(
                        txs = txs,
                        state = state,
                        onBack = { route = Route.Home }
                    )

                    Route.Forecast -> ForecastScreen(
                        vm = vm,
                        onBack = { route = Route.Home }
                    )

                    Route.Profile -> ProfileScreen(
                        profile = state.profile,
                        onSave = { vm.saveProfile(it) }
                    )

                    Route.Settings -> SettingsScreen(
                        state = state,
                        onOpen = { route = it },
                        onCurrency = { vm.setCurrency(it) },
                        onForecastPeriod = { vm.setForecastPeriod(it) },
                        onToggleAppLock = { vm.setAppLock(it) },
                        onHomeSection = { section, shown -> vm.setHomeSection(section, shown) },
                        onThemeMode = { vm.setThemeMode(it) }
                    )

                    Route.Categories -> CategoriesScreen(
                        types = state.types,
                        categories = state.categories,
                        onAdd = { name, typeId -> vm.addCategory(name, typeId) },
                        onDelete = { vm.deleteCategory(it) },
                        onBack = { route = Route.Settings }
                    )

                    Route.Types -> TypesScreen(
                        types = state.types,
                        usedTypeIds = txs.map { it.type }.toSet(),
                        onAdd = { name, direction, counts -> vm.addType(name, direction, counts) },
                        onDelete = { vm.deleteType(it) },
                        onBack = { route = Route.Settings }
                    )
                }
            }

            if (isMainTab) {
                NavigationBar {
                    NavigationBarItem(
                        selected = route == Route.Home,
                        onClick = { route = Route.Home },
                        icon = { Icon(Icons.Default.Home, contentDescription = null) },
                        label = { Text("Home") }
                    )
                    NavigationBarItem(
                        selected = route == Route.Profile,
                        onClick = { route = Route.Profile },
                        icon = { Icon(Icons.Default.Person, contentDescription = null) },
                        label = { Text("Profile") }
                    )
                    NavigationBarItem(
                        selected = route == Route.Settings,
                        onClick = { route = Route.Settings },
                        icon = { Icon(Icons.Default.Settings, contentDescription = null) },
                        label = { Text("Settings") }
                    )
                }
            }
        }
    }
}