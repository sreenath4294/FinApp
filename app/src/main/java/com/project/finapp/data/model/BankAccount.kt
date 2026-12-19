package com.project.finapp.data.model

enum class AccountKind(val key: String, val label: String) {
    BANK("bank", "Bank account"),
    CASH("cash", "Cash in hand");

    companion object {
        fun fromKey(k: String?): AccountKind = entries.firstOrNull { it.key == k } ?: BANK
    }
}

data class BankAccount(
    val id: String,
    val name: String,
    val kind: AccountKind = AccountKind.BANK,
    // Balance on openingAsOfEpochDay. Entries linked to the account after that date change it.
    val openingBalance: Double,
    val openingAsOfEpochDay: Long
)