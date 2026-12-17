package com.project.finapp.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface KeyValueDao {
    @Query("SELECT * FROM kv_store")
    fun observeAll(): Flow<List<KeyValue>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun put(kv: KeyValue)
}