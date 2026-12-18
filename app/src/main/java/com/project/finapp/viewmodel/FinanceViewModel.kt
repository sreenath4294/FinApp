package com.project.finapp.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.project.finapp.config.DEFAULT_CURRENCY
import com.project.finapp.data.AppDataRepository
import com.project.finapp.data.AppState
import com.project.finapp.data.TransactionRepository
import com.project.finapp.data.model.Category
import com.project.finapp.data.model.Direction
import com.project.finapp.data.model.Loan
import com.project.finapp.data.model.Profile
import com.project.finapp.data.model.Transaction
import com.project.finapp.data.model.TransactionType
import com.project.finapp.domain.ForecastPeriod
import com.project.finapp.domain.isClosed
import com.project.finapp.domain.paidEntry
import com.project.finapp.domain.paidMonths
import com.project.finapp.domain.seriesEntry
import com.project.finapp.domain.withSkipped
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID
import com.project.finapp.config.HomeSection

class FinanceViewModel(
    private val transactions: TransactionRepository,
    private val appData: AppDataRepository
) : ViewModel() {

    val txs: StateFlow<List<Transaction>> = transactions.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val appState: StateFlow<AppState> = appData.observeState()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppState())

    // ----- Transactions -----

    fun addTransaction(t: Transaction) = viewModelScope.launch { transactions.add(t) }

    fun updateTransaction(t: Transaction) = viewModelScope.launch {
        // The edit dialog doesn't carry loan-related fields, so keep the saved ones
        val existing = txs.value.firstOrNull { it.id == t.id }
        transactions.update(
            t.copy(
                endDate = existing?.endDate,
                balanceExcluded = existing?.balanceExcluded ?: false
            )
        )
    }

    fun deleteTransaction(t: Transaction) = viewModelScope.launch { transactions.delete(t) }

    fun deleteOccurrence(t: Transaction, date: LocalDate) = viewModelScope.launch {
        // Read the latest saved version so earlier deletions aren't overwritten
        val current = txs.value.firstOrNull { it.id == t.id } ?: t
        transactions.update(current.withSkipped(date))
    }

    // ----- Onboarding, app lock and profile -----

    fun completeOnboarding(profile: Profile, categories: List<Category>, appLock: Boolean) =
        viewModelScope.launch {
            appData.saveProfile(profile)
            appData.saveCategories(categories)
            appData.saveAppLock(appLock)
            appData.markOnboarded()
        }

    // Call only after the phone's unlock prompt has succeeded
    fun setAppLock(enabled: Boolean) = viewModelScope.launch { appData.saveAppLock(enabled) }

    fun saveProfile(p: Profile) = viewModelScope.launch { appData.saveProfile(p) }

    // ----- Settings -----

    fun setCurrency(symbol: String) = viewModelScope.launch {
        appData.saveCurrency(symbol.trim().ifBlank { DEFAULT_CURRENCY })
    }

    fun setForecastPeriod(p: ForecastPeriod) = viewModelScope.launch {
        appData.saveForecastPeriod(p.key)
    }

    // ----- Home sections -----

    fun setHomeSection(section: HomeSection, shown: Boolean) = viewModelScope.launch {
        appData.saveHomeSection(section, shown)
    }

    // ----- Loans and EMIs -----

    fun addLoan(loan: Loan) = viewModelScope.launch {
        val synced = syncLoan(loan)
        appData.saveLoans(appState.value.loans + synced)
    }

    fun updateLoan(loan: Loan) = viewModelScope.launch {
        val synced = syncLoan(loan)
        appData.saveLoans(appState.value.loans.map { if (it.id == loan.id) synced else it })
    }

    // Records one more EMI as paid, then rebuilds the loan's entries
    fun markEmiPaid(loan: Loan) = viewModelScope.launch {
        val current = appState.value.loans.firstOrNull { it.id == loan.id } ?: return@launch
        if (current.isClosed()) return@launch
        val updated = syncLoan(current.copy(paidCount = current.paidCount + 1))
        appData.saveLoans(appState.value.loans.map { if (it.id == loan.id) updated else it })
    }

    // Stops future EMIs. EMIs already paid stay in Transactions as history.
    fun deleteLoan(id: String) = viewModelScope.launch {
        val loan = appState.value.loans.firstOrNull { it.id == id }
        loan?.seriesTxId?.let { transactions.deleteIds(listOf(it)) }
        appData.saveLoans(appState.value.loans.filterNot { it.id == id })
    }

    // Rebuilds the loan's entries: one recurring EMI entry, plus one entry per paid EMI.
    // Returns the loan with the new entry ids saved on it.
    private suspend fun syncLoan(loan: Loan): Loan {
        val today = LocalDate.now()
        if (loan.paidTxIds.isNotEmpty()) transactions.deleteIds(loan.paidTxIds)
        val paidIds = loan.paidMonths().sorted().map { m ->
            transactions.add(loan.paidEntry(m, today))
        }
        val series = loan.seriesEntry(today)
        val seriesId = loan.seriesTxId
            ?.takeIf { transactions.update(series.copy(id = it)) > 0 }
            ?: transactions.add(series)
        return loan.copy(seriesTxId = seriesId, paidTxIds = paidIds)
    }

    // ----- Transaction types -----

    fun addType(name: String, direction: Direction, countsInNetWorth: Boolean) = viewModelScope.launch {
        val current = appState.value.types
        val color = TransactionType.PALETTE[current.size % TransactionType.PALETTE.size]
        val id = "CUSTOM_" + UUID.randomUUID().toString().take(8).uppercase()
        appData.saveTypes(
            current + TransactionType(
                id = id,
                name = name.trim(),
                direction = direction,
                colorArgb = color,
                countsInNetWorth = countsInNetWorth && direction == Direction.OUT
            )
        )
    }

    fun deleteType(id: String) = viewModelScope.launch {
        val isDefault = TransactionType.DEFAULTS.any { it.id == id }
        val inUse = txs.value.any { it.type == id }
        if (isDefault || inUse) return@launch

        val current = appState.value
        appData.saveTypes(current.types.filterNot { it.id == id })
        appData.saveCategories(current.categories.filterNot { it.typeId == id })
    }

    // ----- Categories -----

    fun addCategory(name: String, typeId: String) = viewModelScope.launch {
        val clean = name.trim()
        if (clean.isBlank()) return@launch
        val current = appState.value.categories
        if (current.any { it.typeId == typeId && it.name.equals(clean, ignoreCase = true) }) {
            return@launch
        }
        appData.saveCategories(current + Category(clean, typeId))
    }

    fun deleteCategory(c: Category) = viewModelScope.launch {
        appData.saveCategories(appState.value.categories - c)
    }
}