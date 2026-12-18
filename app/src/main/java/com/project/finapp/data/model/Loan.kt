package com.project.finapp.data.model

data class LoanAdvance(
    // "yyyy-MM"
    val month: String,
    val amount: Double,
    // Id of the Transaction that records this advance
    val txId: Long? = null,
    // Exact date as an epoch day. Null means the 1st of the month.
    val epochDay: Long? = null
)

data class Loan(
    val id: String,
    val name: String,
    val principal: Double,
    val annualRatePercent: Double,
    val emiAmount: Double,
    val tenureMonths: Int,
    val sanctionMonth: String? = null,
    val repaymentStartMonth: String,
    val emiDay: Int = 1,
    val paidCount: Int = 0,
    val missedMonths: List<String> = emptyList(),
    val advances: List<LoanAdvance> = emptyList(),
    val countPastEmisInBalance: Boolean = false,
    val seriesTxId: Long? = null,
    val paidTxIds: List<Long> = emptyList()
)