package com.project.finapp.domain

import com.project.finapp.data.model.Direction
import com.project.finapp.data.model.TransactionType

data class NetWorthItem(val name: String, val amount: Double, val colorArgb: Long)

data class NetWorth(val available: Double, val items: List<NetWorthItem>) {
    val total: Double get() = available + items.sumOf { it.amount }
}

// Money-out types marked "counts toward net worth" are added back. They already
// left the available balance when they were recorded, so this shows the full position.
fun netWorth(summary: Summary, types: List<TransactionType>): NetWorth {
    val items = types
        .filter { it.countsInNetWorth && it.direction == Direction.OUT }
        .map { NetWorthItem(it.name, summary.totalsByType[it.id] ?: 0.0, it.colorArgb) }
    return NetWorth(summary.available, items)
}