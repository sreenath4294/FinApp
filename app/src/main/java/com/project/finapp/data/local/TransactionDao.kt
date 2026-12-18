package com.project.finapp.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.project.finapp.data.model.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions ORDER BY date DESC")
    fun observeAll(): Flow<List<Transaction>>

    @Insert
    suspend fun insert(t: Transaction): Long

    // Returns the number of rows updated, so callers can tell if the row still exists
    @Update
    suspend fun update(t: Transaction): Int

    @Delete
    suspend fun delete(t: Transaction)

    @Query("DELETE FROM transactions WHERE id IN (:ids)")
    suspend fun deleteIds(ids: List<Long>)
}