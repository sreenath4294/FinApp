package com.project.finapp.config

const val DEFAULT_CURRENCY = "₹"
const val DEFAULT_FORECAST_PERIOD = "30"

data class CurrencyOption(val symbol: String, val label: String)

val CURRENCY_OPTIONS = listOf(
    CurrencyOption("₹", "Indian Rupee"),
    CurrencyOption("€", "Euro"),
    CurrencyOption("$", "US Dollar")
)

// Optional Home sections the user can switch on or off
enum class HomeSection(val key: String, val label: String) {
    NET_WORTH("net_worth", "Net worth"),
    FORECAST("forecast", "Forecast"),
    LOANS("loans", "Loans & EMIs"),
    CARDS("cards", "Credit cards"),
    ACCOUNTS("accounts", "Bank accounts"),
}

// Light, dark, or follow the phone
enum class ThemeMode(val key: String, val label: String) {
    SYSTEM("system", "System"),
    LIGHT("light", "Light"),
    DARK("dark", "Dark")
}