package com.project.finapp.data.model

data class CreditCard(
    val id: String,
    val name: String,
    val bank: String = "",
    val last4: String = "",
    val creditLimit: Double,
    val statementDay: Int,
    val dueDay: Int,
    // Outstanding balance as of the date below, entered by the user
    val outstandingAmount: Double = 0.0,
    val outstandingAsOfEpochDay: Long
)