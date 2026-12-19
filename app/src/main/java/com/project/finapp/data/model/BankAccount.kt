package com.project.finapp.data.model

data class BankAccount(
    val id: String,
    val name: String,
    // Balance on openingAsOfEpochDay. Entries tagged to the account after that date change it.
    val openingBalance: Double,
    val openingAsOfEpochDay: Long
)