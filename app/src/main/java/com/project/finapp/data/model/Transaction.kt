package com.project.finapp.data.model

import androidx.room.ColumnInfo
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
    // Start date of the entry (for recurring entries, the first occurrence)
    val date: Long = System.currentTimeMillis(),
    // NONE = one-time entry; anything else = recurring
    val frequency: Frequency = Frequency.NONE,
    val nextDue: Long? = null,
    // Epoch days of single occurrences that are skipped, comma separated
    @ColumnInfo(name = "skipped_dates", defaultValue = "''")
    val skippedDates: String = "",
    // Last date of a recurring entry as an epoch day. Null means it never ends.
    @ColumnInfo(name = "end_date")
    val endDate: Long? = null,
    // True for entries that don't affect the balance, such as EMIs paid before tracking started
    @ColumnInfo(name = "balance_excluded", defaultValue = "0")
    val balanceExcluded: Boolean = false,
    // Credit card this expense was paid with, or the card being paid for a card payment
    @ColumnInfo(name = "card_id")
    val cardId: String? = null,
    // Bank account this entry is tagged to. Null means cash or other.
    @ColumnInfo(name = "account_id")
    val accountId: String? = null
)