package com.project.finapp.data

import com.project.finapp.data.local.TransactionDao
import com.project.finapp.data.model.Transaction
import kotlinx.coroutines.flow.Flow

class TransactionRepository(private val dao: TransactionDao) {

    fun observeAll(): Flow<List<Transaction>> = dao.observeAll()

    suspend fun add(t: Transaction) = dao.insert(t)

    suspend fun update(t: Transaction) = dao.update(t)

    suspend fun delete(t: Transaction) = dao.delete(t)
}