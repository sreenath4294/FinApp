package com.project.finapp.data.model

enum class Direction { IN, OUT }

data class TransactionType(
    val id: String,
    val name: String,
    val direction: Direction,
    val colorArgb: Long,
    // Only used for money-out types: their totals are added back to get net worth
    val countsInNetWorth: Boolean = false
) {
    companion object {
        const val INCOME = "INCOME"
        const val EXPENSE = "EXPENSE"
        const val SAVING = "SAVING"
        const val INVESTMENT = "INVESTMENT"
        // Paying a credit card bill from an account. A transfer, not spending.
        const val CARD_PAYMENT = "CARD_PAYMENT"
        // Buying an asset such as an FD, gold or property. Its value is tracked as an Asset.
        const val ASSET = "ASSET"

        val DEFAULTS = listOf(
            TransactionType(INCOME, "Income", Direction.IN, 0xFF2E7D32L),
            TransactionType(EXPENSE, "Expense", Direction.OUT, 0xFFC62828L),
            TransactionType(SAVING, "Saving", Direction.OUT, 0xFF1565C0L, countsInNetWorth = true),
            TransactionType(INVESTMENT, "Investment", Direction.OUT, 0xFF6A1B9AL, countsInNetWorth = true),
            TransactionType(CARD_PAYMENT, "Card payment", Direction.OUT, 0xFF455A64L),
            TransactionType(ASSET, "Asset", Direction.OUT, 0xFF00695CL)
        )

        val PALETTE: List<Long> = listOf(
            0xFFEF6C00L, 0xFF00838FL, 0xFFAD1457L, 0xFF558B2FL, 0xFF4E342EL
        )
    }
}