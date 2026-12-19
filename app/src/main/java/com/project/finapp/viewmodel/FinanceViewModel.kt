package com.project.finapp.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.project.finapp.config.DEFAULT_CURRENCY
import com.project.finapp.config.HomeSection
import com.project.finapp.config.ThemeMode
import com.project.finapp.data.AppDataRepository
import com.project.finapp.data.AppState
import com.project.finapp.data.TransactionRepository
import com.project.finapp.data.model.Category
import com.project.finapp.data.model.CreditCard
import com.project.finapp.data.model.Direction
import com.project.finapp.data.model.Loan
import com.project.finapp.data.model.LoanAdvance
import com.project.finapp.data.model.Profile
import com.project.finapp.data.model.Transaction
import com.project.finapp.data.model.TransactionType
import com.project.finapp.data.model.BankAccount
import com.project.finapp.data.model.Asset
import com.project.finapp.domain.ForecastPeriod
import com.project.finapp.domain.advanceEntry
import com.project.finapp.domain.isClosed
import com.project.finapp.domain.paidEntry
import com.project.finapp.domain.paidMonths
import com.project.finapp.domain.seriesEntry
import com.project.finapp.domain.toLocalDate
import com.project.finapp.domain.withSkipped
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID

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
        val existing = txs.value.firstOrNull { it.id == t.id }
        transactions.update(
            t.copy(
                endDate = existing?.endDate,
                balanceExcluded = existing?.balanceExcluded ?: false
            )
        )
    }

    fun deleteTransaction(t: Transaction) = viewModelScope.launch {
        // A loan advance is removed from its loan, so the loan and balance stay in step
        val owner = appState.value.loans.firstOrNull { l -> l.advances.any { it.txId == t.id } }
        if (owner != null) {
            replaceLoan(syncLoan(owner.copy(advances = owner.advances.filterNot { it.txId == t.id })))
        } else {
            transactions.delete(t)
        }
    }

    fun deleteOccurrence(t: Transaction, date: LocalDate) = viewModelScope.launch {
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

    fun setAppLock(enabled: Boolean) = viewModelScope.launch { appData.saveAppLock(enabled) }

    fun saveProfile(p: Profile) = viewModelScope.launch { appData.saveProfile(p) }

    // ----- Settings -----

    fun setCurrency(symbol: String) = viewModelScope.launch {
        appData.saveCurrency(symbol.trim().ifBlank { DEFAULT_CURRENCY })
    }

    fun setForecastPeriod(p: ForecastPeriod) = viewModelScope.launch {
        appData.saveForecastPeriod(p.key)
    }

    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch {
        appData.saveThemeMode(mode)
    }

    fun setHomeSection(section: HomeSection, shown: Boolean) = viewModelScope.launch {
        appData.saveHomeSection(section, shown)
    }

    // ----- Loans and EMIs -----

    fun addLoan(loan: Loan) = viewModelScope.launch {
        val synced = syncLoan(loan)
        appData.saveLoans(appState.value.loans + synced)
    }

    fun updateLoan(loan: Loan) = viewModelScope.launch {
        replaceLoan(syncLoan(loan))
    }

    fun markEmiPaid(loan: Loan) = viewModelScope.launch {
        val current = appState.value.loans.firstOrNull { it.id == loan.id } ?: return@launch
        if (current.isClosed()) return@launch
        replaceLoan(syncLoan(current.copy(paidCount = current.paidCount + 1)))
    }

    fun addLoanAdvance(loan: Loan, tx: Transaction) = viewModelScope.launch {
        val current = appState.value.loans.firstOrNull { it.id == loan.id } ?: return@launch
        val day = tx.date.toLocalDate()
        val adv = LoanAdvance(
            month = YearMonth.from(day).toString(),
            amount = tx.amount,
            epochDay = day.toEpochDay()
        )
        replaceLoan(syncLoan(current.copy(advances = current.advances + adv)))
    }

    fun deleteLoan(id: String) = viewModelScope.launch {
        val loan = appState.value.loans.firstOrNull { it.id == id }
        loan?.seriesTxId?.let { transactions.deleteIds(listOf(it)) }
        appData.saveLoans(appState.value.loans.filterNot { it.id == id })
    }

    private suspend fun syncLoan(loan: Loan): Loan {
        val today = LocalDate.now()
        val previous = appState.value.loans.firstOrNull { it.id == loan.id }

        val keptAdvanceIds = loan.advances.mapNotNull { it.txId }.toSet()
        val removedAdvanceIds = previous?.advances
            ?.mapNotNull { it.txId }
            ?.filter { it !in keptAdvanceIds }
            .orEmpty()
        if (removedAdvanceIds.isNotEmpty()) transactions.deleteIds(removedAdvanceIds)

        if (loan.paidTxIds.isNotEmpty()) transactions.deleteIds(loan.paidTxIds)
        val paidIds = loan.paidMonths().sorted().map { m ->
            transactions.add(loan.paidEntry(m, today))
        }

        val advances = loan.advances.map { a ->
            val tx = loan.advanceEntry(a)
            val id = a.txId?.takeIf { transactions.update(tx.copy(id = it)) > 0 }
                ?: transactions.add(tx)
            a.copy(txId = id)
        }

        val series = loan.seriesEntry(today)
        val seriesId = loan.seriesTxId?.takeIf { transactions.update(series.copy(id = it)) > 0 }
            ?: transactions.add(series)

        return loan.copy(advances = advances, seriesTxId = seriesId, paidTxIds = paidIds)
    }

    private suspend fun replaceLoan(loan: Loan) {
        appData.saveLoans(appState.value.loans.map { if (it.id == loan.id) loan else it })
    }

    // ----- Bank accounts -----

    fun addAccount(a: BankAccount) = viewModelScope.launch {
        appData.saveAccounts(appState.value.accounts + a)
    }

    fun updateAccount(a: BankAccount) = viewModelScope.launch {
        appData.saveAccounts(appState.value.accounts.map { if (it.id == a.id) a else it })
    }

    // Entries tagged to the account stay in Transactions, shown as Cash / other
    fun deleteAccount(id: String) = viewModelScope.launch {
        txs.value.filter { it.accountId == id }.forEach {
            transactions.update(it.copy(accountId = null))
        }
        appData.saveAccounts(appState.value.accounts.filterNot { it.id == id })
    }

    // ----- Credit cards -----

    fun addCard(card: CreditCard) = viewModelScope.launch {
        appData.saveCards(appState.value.cards + card)
    }

    fun updateCard(card: CreditCard) = viewModelScope.launch {
        appData.saveCards(appState.value.cards.map { if (it.id == card.id) card else it })
    }

    // Expenses already tagged with the card stay in Transactions, untagged
    fun deleteCard(id: String) = viewModelScope.launch {
        txs.value.filter { it.cardId == id }.forEach { transactions.update(it.copy(cardId = null)) }
        appData.saveCards(appState.value.cards.filterNot { it.id == id })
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

    // ----- Assets and net worth -----

    fun addAsset(a: Asset) = viewModelScope.launch {
        appData.saveAssets(appState.value.assets + a)
    }

    fun updateAsset(a: Asset) = viewModelScope.launch {
        appData.saveAssets(appState.value.assets.map { if (it.id == a.id) a else it })
    }

    fun deleteAsset(id: String) = viewModelScope.launch {
        appData.saveAssets(appState.value.assets.filterNot { it.id == id })
    }

    fun setIncludeLiabilities(include: Boolean) = viewModelScope.launch {
        appData.saveIncludeLiabilities(include)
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