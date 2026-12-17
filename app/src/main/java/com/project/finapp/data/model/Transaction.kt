package com.project.finapp.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class Frequency { NONE, WEEKLY, MONTHLY, YEARLY }

@Entity(tableName = "transactions")
data class Transaction(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    // Refers to TransactionType.id, e.g. "INCOME" or "CUSTOM_1A2B3C4D"
    val type: String,
    val amount: Double,
    val category: String,
    val note: String = "",
    val date: Long = System.currentTimeMillis(),
    // NONE = one-time entry; anything else = recurring
    val frequency: Frequency = Frequency.NONE,
    val nextDue: Long? = null
)