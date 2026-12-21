package com.project.finapp.ui.dialogs

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.project.finapp.viewmodel.FinanceViewModel

// The "Add entry" button and its dialog, shared by Home, Transactions and Scheduled
@Composable
fun AddEntryFab(vm: FinanceViewModel) {
    val state by vm.appState.collectAsState()
    var show by remember { mutableStateOf(false) }

    ExtendedFloatingActionButton(
        onClick = { show = true },
        icon = { Icon(Icons.Default.Add, contentDescription = null) },
        text = { Text("Add entry") }
    )

    if (show) {
        AddTransactionDialog(
            types = state.types,
            categories = state.categories,
            loans = state.loans,
            cards = state.cards,
            accounts = state.accounts,
            onAdvance = { loan, tx -> vm.addLoanAdvance(loan, tx) },
            onDismiss = { show = false },
            onSave = { entry ->
                vm.addTransaction(entry)
                show = false
            }
        )
    }
}