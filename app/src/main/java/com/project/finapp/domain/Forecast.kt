package com.project.finapp.domain

import com.project.finapp.data.model.Direction
import com.project.finapp.data.model.Frequency
import com.project.finapp.data.model.Transaction
import com.project.finapp.data.model.TransactionType
import java.time.LocalDate
import java.time.temporal.ChronoUnit

data class UpcomingItem(
    val title: String,
    val amount: Double,
    val date: LocalDate,
    val typeId: String,
    val direction: Direction,
    // The saved entry this occurrence comes from, so it can be edited or deleted
    val sourceId: Long,
    // Repeat rule of the source entry, used for the row subtitle
    val frequency: Frequency = Frequency.NONE
)

// One line in a forecast section, e.g. "Groceries  4,200"
data class CategoryTotal(
    val name: String,
    val amount: Double,
    val colorArgb: Long,
    val count: Int
)

data class Forecast(
    val title: String,
    val periodStart: LocalDate,
    val periodEnd: LocalDate,
    // Scheduled occurrences inside the selected period
    val upcoming: List<UpcomingItem>,
    val expectedIncome: Double,
    val committedOutflows: Double,
    val projectedVariableSpend: Double,
    // Days between today and the period start, and their net effect on the balance
    val bridgeDays: Long,
    val bridgeNet: Double,
    // Balance at the end of the period
    val projectedBalance: Double,
    val incomeSection: List<CategoryTotal>,
    val fixedSection: List<CategoryTotal>,
    val anticipatedSection: List<CategoryTotal>,
    val anticipatedBasis: String
)

private const val FALLBACK_COLOR = 0xFF757575L

// Month uses the last 3 months of spending; every other period uses the last 90 days
private fun lookbackStart(period: ForecastPeriod, today: LocalDate): LocalDate =
    if (period == ForecastPeriod.MONTH) today.minusMonths(3) else today.minusDays(90)

private fun lookbackLabel(period: ForecastPeriod): String =
    if (period == ForecastPeriod.MONTH) "last 3 months" else "last 90 days"

fun forecast(
    txs: List<Transaction>,
    types: List<TransactionType>,
    period: ForecastPeriod,
    available: Double,
    today: LocalDate = LocalDate.now()
): Forecast {
    val range = period.range(today)
    val typesById = types.associateBy { it.id }
    val directions = types
        .filter { it.id != TransactionType.CARD_PAYMENT }
        .associate { it.id to it.direction }

    // Scheduled occurrences from tomorrow through the end of the period
    val scheduled = txs.flatMap { t ->
        val direction = directions[t.type] ?: return@flatMap emptyList<UpcomingItem>()
        occurrenceDates(t, today.plusDays(1), range.end).map { d ->
            UpcomingItem(t.category, t.amount, d, t.type, direction, t.id, t.frequency)
        }
    }
    val inPeriod = scheduled.filter { !it.date.isBefore(range.start) }.sortedBy { it.date }
    val beforePeriod = scheduled.filter { it.date.isBefore(range.start) }

    // Days between today and the period start. Null when the period starts tomorrow.
    val bridgeRange = if (range.start.isAfter(today.plusDays(1))) {
        DateRange(today.plusDays(1), range.start.minusDays(1))
    } else {
        null
    }

    val past = txs.filter {
        it.type == TransactionType.EXPENSE &&
                it.frequency == Frequency.NONE &&
                !it.date.toLocalDate().isAfter(today) &&
                !it.category.startsWith(LOAN_CATEGORY_PREFIX)
    }
    val expenseColor = typesById[TransactionType.EXPENSE]?.colorArgb ?: FALLBACK_COLOR
    val lookStart = lookbackStart(period, today)
    val lookLabel = lookbackLabel(period)

    // Period figures
    val periodIncome = inPeriod.filter { it.direction == Direction.IN }.sumOf { it.amount }
    val periodFixed = inPeriod.filter { it.direction == Direction.OUT }.sumOf { it.amount }
    val periodSpend = anticipatedSpend(past, range, today, lookStart, lookLabel, expenseColor)
    val periodSpendTotal = periodSpend.items.sumOf { it.amount }

    // Days before the period start
    val bridgeIncome = beforePeriod.filter { it.direction == Direction.IN }.sumOf { it.amount }
    val bridgeFixed = beforePeriod.filter { it.direction == Direction.OUT }.sumOf { it.amount }
    val bridgeSpend = bridgeRange
        ?.let {
            anticipatedSpend(past, it, today, lookStart, lookLabel, expenseColor)
                .items.sumOf { c -> c.amount }
        }
        ?: 0.0
    val bridgeDays = bridgeRange?.let { ChronoUnit.DAYS.between(it.start, it.end) + 1 } ?: 0L
    val bridgeNet = bridgeIncome - bridgeFixed - bridgeSpend

    val projectedBalance = available + periodIncome - periodFixed - periodSpendTotal + bridgeNet

    return Forecast(
        title = period.title(range),
        periodStart = range.start,
        periodEnd = range.end,
        upcoming = inPeriod,
        expectedIncome = periodIncome,
        committedOutflows = periodFixed,
        projectedVariableSpend = periodSpendTotal,
        bridgeDays = bridgeDays,
        bridgeNet = bridgeNet,
        projectedBalance = projectedBalance,
        incomeSection = groupTotals(inPeriod.filter { it.direction == Direction.IN }, typesById),
        fixedSection = groupTotals(inPeriod.filter { it.direction == Direction.OUT }, typesById),
        anticipatedSection = periodSpend.items,
        anticipatedBasis = periodSpend.basis
    )
}

private fun groupTotals(
    items: List<UpcomingItem>,
    typesById: Map<String, TransactionType>
): List<CategoryTotal> =
    items.groupBy { it.typeId to it.title }
        .map { (key, list) ->
            CategoryTotal(
                name = key.second,
                amount = list.sumOf { it.amount },
                colorArgb = typesById[key.first]?.colorArgb ?: FALLBACK_COLOR,
                count = list.size
            )
        }
        .sortedByDescending { it.amount }

private data class Anticipated(val items: List<CategoryTotal>, val basis: String)

// Estimates spending for one window of dates, per category.
// The daily pace comes from the look-back period (90 days, or 3 months for Month).
// Last year's same window is averaged in only for categories that had entries there.
private fun anticipatedSpend(
    past: List<Transaction>,
    window: DateRange,
    today: LocalDate,
    lookStart: LocalDate,
    lookLabel: String,
    color: Long
): Anticipated {
    if (past.isEmpty()) {
        return Anticipated(emptyList(), "Needs past expense entries to estimate")
    }

    val earliest = past.minOf { it.date.toLocalDate() }
    val recent = past.filter { !it.date.toLocalDate().isBefore(lookStart) }

    // Divide by the days actually recorded, so a new user's estimate isn't diluted
    val lookbackDays = ChronoUnit.DAYS.between(lookStart, today) + 1
    val recordedDays = ChronoUnit.DAYS.between(earliest, today) + 1
    val spanDays = minOf(lookbackDays, recordedDays).coerceAtLeast(1L)
    val windowDays = (ChronoUnit.DAYS.between(window.start, window.end) + 1).coerceAtLeast(1L)

    val yearStart = window.start.minusYears(1)
    val yearEnd = window.end.minusYears(1)
    val hasLastYear = !earliest.isAfter(yearStart)
    val lastYear = if (hasLastYear) {
        past.filter {
            val d = it.date.toLocalDate()
            !d.isBefore(yearStart) && !d.isAfter(yearEnd)
        }
    } else {
        emptyList()
    }

    val recentByCat = recent.groupBy { it.category }
    val lastYearByCat = lastYear.groupBy { it.category }

    val items = recentByCat.map { (cat, list) ->
        val pattern = list.sumOf { it.amount } / spanDays * windowDays
        val lastYearEntries = lastYearByCat[cat]
        val amount = if (lastYearEntries.isNullOrEmpty()) {
            pattern
        } else {
            (pattern + lastYearEntries.sumOf { it.amount }) / 2
        }
        CategoryTotal(
            name = cat,
            amount = amount,
            colorArgb = color,
            count = list.size
        )
    }
        .filter { it.amount > 0.0 }
        .sortedByDescending { it.amount }

    val basis = if (hasLastYear) {
        "Based on the $lookLabel. Categories with spending last year in the same period are averaged with it."
    } else {
        "Based on the $lookLabel of spending"
    }
    return Anticipated(items, basis)
}