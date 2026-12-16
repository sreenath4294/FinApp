package com.project.finapp

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.project.finapp.data.local.TransactionDao
import com.project.finapp.data.model.Transaction
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class FinanceViewModel(private val dao: TransactionDao) : ViewModel() {

    val transactions: StateFlow<List<Transaction>> =
        dao.observeAll().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun add(t: Transaction) = viewModelScope.launch { dao.insert(t) }

    fun delete(t: Transaction) = viewModelScope.launch { dao.delete(t) }
}