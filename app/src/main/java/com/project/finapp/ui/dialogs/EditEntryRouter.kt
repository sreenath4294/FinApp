package com.project.finapp.ui.dialogs

import androidx.compose.runtime.Composable
import com.project.finapp.data.model.Category
import com.project.finapp.data.model.Loan
import com.project.finapp.data.model.Transaction
import com.project.finapp.data.model.TransactionType
import com.project.finapp.viewmodel.FinanceViewModel

// Opens the right editor for a saved entry.
// Entries that belong to a loan (its recurring EMI or a paid EMI) open the loan dialog.
// Everything else opens the normal entry dialog.
@Composable
fun EditEntryRouter(
    txId: Long,
    txs: List<Transaction>,
    loans: List<Loan>,
    types: List<TransactionType>,
    categories: List<Category>,
    vm: FinanceViewModel,
    onClose: () -> Unit
) {
    val loan = loans.firstOrNull {
        it.seriesTxId == txId || txId in it.paidTxIds || it.advances.any { a -> a.txId == txId }
    }
    if (loan != null) {
        LoanDialog(
            initial = loan,
            onDismiss = onClose,
            onSave = { updated ->
                vm.updateLoan(updated)
                onClose()
            }
        )
        return
    }

    val tx = txs.firstOrNull { it.id == txId }
    if (tx == null) {
        onClose()
        return
    }
    AddTransactionDialog(
        initial = tx,
        types = types,
        categories = categories,
        onDismiss = onClose,
        onSave = { entry ->
            vm.updateTransaction(entry)
            onClose()
        }
    )
}