package com.project.finapp.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.project.finapp.data.TransactionRepository
import com.project.finapp.data.model.Transaction
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class FinanceViewModel(private val repository: TransactionRepository) : ViewModel() {

    val transactions: StateFlow<List<Transaction>> =
        repository.observeAll()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun add(t: Transaction) = viewModelScope.launch { repository.add(t) }

    fun update(t: Transaction) = viewModelScope.launch { repository.update(t) }

    fun delete(t: Transaction) = viewModelScope.launch { repository.delete(t) }
}