package com.project.finapp

import androidx.room.*
import kotlinx.coroutines.flow.Flow

const val CURRENCY = "$" // change to your currency symbol

enum class TxType { INCOME, EXPENSE, SAVING, INVESTMENT }
enum class Frequency { NONE, WEEKLY, MONTHLY, YEARLY }

@Entity(tableName = "transactions")
data class Transaction(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: TxType,
    val amount: Double,
    val category: String,
    val note: String = "",
    val date: Long = System.currentTimeMillis(),
    // NONE = a logged actual; anything else = a scheduled item used for forecasting
    val frequency: Frequency = Frequency.NONE,
    val nextDue: Long? = null
)

class Converters {
    @TypeConverter fun typeToString(v: TxType) = v.name
    @TypeConverter fun stringToType(v: String) = TxType.valueOf(v)
    @TypeConverter fun freqToString(v: Frequency) = v.name
    @TypeConverter fun stringToFreq(v: String) = Frequency.valueOf(v)
}

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions ORDER BY date DESC")
    fun observeAll(): Flow<List<Transaction>>

    @Insert
    suspend fun insert(t: Transaction)

    @Delete
    suspend fun delete(t: Transaction)
}

@Database(entities = [Transaction::class], version = 1, exportSchema = false)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun dao(): TransactionDao
}