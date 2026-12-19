package com.project.finapp.domain

import com.project.finapp.data.model.Asset
import com.project.finapp.data.model.CreditCard
import com.project.finapp.data.model.Direction
import com.project.finapp.data.model.Loan
import com.project.finapp.data.model.Transaction
import com.project.finapp.data.model.TransactionType
import java.time.LocalDate

data class NetWorthItem(val name: String, val amount: Double, val colorArgb: Long)

private const val ASSET_COLOR = 0xFF00695CL
private const val LIABILITY_COLOR = 0xFFC62828L

data class NetWorth(
    val available: Double,
    // Savings and investments marked to count toward net worth
    val typeItems: List<NetWorthItem>,
    val assets: List<NetWorthItem>,
    // Amounts owed, as positive numbers
    val liabilities: List<NetWorthItem>,
    val includeLiabilities: Boolean
) {
    val typesTotal: Double get() = typeItems.sumOf { it.amount }
    val assetsTotal: Double get() = assets.sumOf { it.amount }
    val liabilitiesTotal: Double get() = liabilities.sumOf { it.amount }
    val total: Double
        get() = available + typesTotal + assetsTotal -
                (if (includeLiabilities) liabilitiesTotal else 0.0)
}

fun netWorth(
    summary: Summary,
    types: List<TransactionType>,
    assets: List<Asset>,
    cards: List<CreditCard>,
    loans: List<Loan>,
    txs: List<Transaction>,
    includeLiabilities: Boolean,
    today: LocalDate = LocalDate.now()
): NetWorth {
    val typeItems = types
        .filter { it.countsInNetWorth && it.direction == Direction.OUT }
        .map { NetWorthItem(it.name, summary.totalsByType[it.id] ?: 0.0, it.colorArgb) }
    val assetItems = assets.map { NetWorthItem(it.name, it.estimatedValue, ASSET_COLOR) }
    val cardItems = cards.map {
        NetWorthItem(it.name, it.cardSummary(txs, today).outstanding, LIABILITY_COLOR)
    }
    val loanItems = loans
        .filter { !it.isClosed() }
        .map { NetWorthItem(it.name, it.outstanding(today), LIABILITY_COLOR) }

    return NetWorth(
        available = summary.available,
        typeItems = typeItems,
        assets = assetItems,
        liabilities = cardItems + loanItems,
        includeLiabilities = includeLiabilities
    )
}