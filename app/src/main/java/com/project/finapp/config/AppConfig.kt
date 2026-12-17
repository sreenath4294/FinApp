package com.project.finapp.config

const val DEFAULT_CURRENCY = "₹"
const val DEFAULT_FORECAST_PERIOD = "30"

data class CurrencyOption(val symbol: String, val label: String)

val CURRENCY_OPTIONS = listOf(
    CurrencyOption("₹", "Indian Rupee"),
    CurrencyOption("€", "Euro"),
    CurrencyOption("$", "US Dollar")
)