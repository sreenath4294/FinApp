package com.project.finapp.config

import com.project.finapp.data.model.Category
import com.project.finapp.data.model.TransactionType

private val DEFAULT_NAMES: List<Pair<String, List<String>>> = listOf(
    TransactionType.INCOME to listOf("Salary", "Business", "Interest", "Bonus", "Other"),
    TransactionType.EXPENSE to listOf(
        "Rent", "Groceries", "Bills", "Transport", "Food",
        "Shopping", "Health", "Entertainment", "Other"
    ),
    TransactionType.SAVING to listOf("Emergency fund", "Goal", "Other"),
    TransactionType.INVESTMENT to listOf("SIP", "Stocks", "Mutual fund", "Gold", "Other")
)

val DEFAULT_CATEGORIES: List<Category> = DEFAULT_NAMES.flatMap { (typeId, names) ->
    names.map { Category(it, typeId) }
}