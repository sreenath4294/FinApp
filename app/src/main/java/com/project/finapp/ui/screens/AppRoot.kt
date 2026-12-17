package com.project.finapp.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.project.finapp.viewmodel.FinanceViewModel

sealed class Route {
    data object Home : Route()
    data object Profile : Route()
    data object Settings : Route()
    data object Categories : Route()
    data object Types : Route()
}

@Composable
fun AppRoot(vm: FinanceViewModel) {
    val state by vm.appState.collectAsState()
    val txs by vm.txs.collectAsState()
    var route by remember { mutableStateOf<Route>(Route.Home) }

    val onMainTab = route == Route.Home || route == Route.Profile || route == Route.Settings

    // Hardware back: sub-screens return to Settings, other screens return to Home
    BackHandler(enabled = !onMainTab) {
        route = if (route == Route.Categories || route == Route.Types) Route.Settings else Route.Home
    }

    Column(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f)) {
            when (route) {
                Route.Home -> FinanceScreen(vm)

                Route.Profile -> ProfileScreen(
                    profile = state.profile,
                    onSave = { vm.saveProfile(it) }
                )

                Route.Settings -> SettingsScreen(
                    state = state,
                    onOpen = { route = it },
                    onCurrency = { vm.setCurrency(it) },
                    onForecastDays = { vm.setForecastDays(it) }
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
                    onAdd = { name, direction -> vm.addType(name, direction) },
                    onDelete = { vm.deleteType(it) },
                    onBack = { route = Route.Settings }
                )
            }
        }

        if (onMainTab) {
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