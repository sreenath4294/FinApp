package com.project.finapp.data.model

// Months are stored as "yyyy-MM"
data class LoanAdvance(val month: String, val amount: Double)

data class Loan(
    val id: String,
    val name: String,
    val principal: Double,
    val annualRatePercent: Double,
    val emiAmount: Double,
    val tenureMonths: Int,
    // Optional. Interest accrues from this month until repayment starts.
    val sanctionMonth: String? = null,
    // First EMI month
    val repaymentStartMonth: String,
    // Day of the month the EMI is debited (1 to 28)
    val emiDay: Int = 1,
    // EMIs paid, not counting missed ones
    val paidCount: Int = 0,
    // Months whose EMI was missed
    val missedMonths: List<String> = emptyList(),
    // Advance (prepayment) payments
    val advances: List<LoanAdvance> = emptyList(),
    // When on, EMIs paid before the current month are deducted from the balance too.
    // Off by default, because those EMIs were paid before tracking started.
    val countPastEmisInBalance: Boolean = false,
    // Id of the recurring EMI entry in Transactions, and ids of the paid-EMI entries
    val seriesTxId: Long? = null,
    val paidTxIds: List<Long> = emptyList()
)