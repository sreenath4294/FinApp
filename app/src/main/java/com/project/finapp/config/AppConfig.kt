package com.project.finapp.config

const val DEFAULT_CURRENCY = "₹"
const val DEFAULT_FORECAST_DAYS = 30
val FORECAST_OPTIONS = listOf(7, 30, 60, 90)

data class CurrencyOption(val symbol: String, val label: String)

val CURRENCY_OPTIONS = listOf(
    CurrencyOption("₹", "Indian Rupee"),
    CurrencyOption("€", "Euro"),
    CurrencyOption("$", "US Dollar")
)