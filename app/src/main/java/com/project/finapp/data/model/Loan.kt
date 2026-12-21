package com.project.finapp.data.model

data class LoanAdvance(
    val month: String,
    val amount: Double,
    val txId: Long? = null,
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
    val paidTxIds: List<Long> = emptyList(),
    // Account or card the EMIs are paid from. Null means cash / other.
    val accountId: String? = null,
    val cardId: String? = null
)