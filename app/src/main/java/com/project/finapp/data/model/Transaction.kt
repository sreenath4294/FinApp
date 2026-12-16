package com.project.finapp.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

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