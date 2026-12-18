package com.project.finapp.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.project.finapp.data.model.Transaction

@Database(
    entities = [Transaction::class, KeyValue::class],
    version = 5,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun dao(): TransactionDao
    abstract fun keyValueDao(): KeyValueDao
}