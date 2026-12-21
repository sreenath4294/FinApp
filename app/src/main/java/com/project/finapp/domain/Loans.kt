package com.project.finapp.domain

import com.project.finapp.data.model.Frequency
import com.project.finapp.data.model.Loan
import com.project.finapp.data.model.Transaction
import com.project.finapp.data.model.TransactionType
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import kotlin.math.pow
import com.project.finapp.data.model.LoanAdvance

// Expenses created from loan EMIs use this prefix in their category.
// Anticipated spending skips them, so an EMI isn't estimated twice.
const val LOAN_CATEGORY_PREFIX = "EMI · "

private val MONTH_LABEL: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM yyyy")

fun YearMonth.label(): String = format(MONTH_LABEL)

fun parseMonth(s: String?): YearMonth? =
    s?.takeIf { it.isNotBlank() }?.let { runCatching { YearMonth.parse(it) }.getOrNull() }

fun Loan.repaymentStart(): YearMonth = YearMonth.parse(repaymentStartMonth)

fun Loan.sanctionOrStart(): YearMonth = parseMonth(sanctionMonth) ?: repaymentStart()

fun Loan.missedSet(): Set<YearMonth> = missedMonths.mapNotNull { parseMonth(it) }.toSet()

fun Loan.isClosed(): Boolean = paidCount >= tenureMonths

fun Loan.progress(): Float =
    if (tenureMonths <= 0) 1f else (paidCount.toFloat() / tenureMonths).coerceIn(0f, 1f)

// EMI day kept between 1 and 28 so every month has it
fun Loan.emiDayClamped(): Int = emiDay.coerceIn(1, 28)

fun Loan.emiDate(m: YearMonth): LocalDate = m.atDay(emiDayClamped())

// Every EMI month in the tenure, starting from the repayment start
fun Loan.dueMonths(): List<YearMonth> =
    (0 until tenureMonths).map { repaymentStart().plusMonths(it.toLong()) }

// The first `paidCount` EMI months that weren't missed
fun Loan.paidMonths(): Set<YearMonth> {
    val missed = missedSet()
    return dueMonths().filter { it !in missed }.take(paidCount).toSet()
}

// The next EMI that is neither paid nor missed
fun Loan.nextDueMonth(): YearMonth {
    val missed = missedSet()
    val paid = paidMonths()
    return dueMonths().firstOrNull { it !in missed && it !in paid } ?: dueMonths().last()
}

fun Loan.nextDue(): LocalDate = emiDate(nextDueMonth())

// EMI dates the recurring entry must not count: paid, missed, and dates already past.
// Past dates are either covered by paid entries or are overdue.
fun Loan.seriesSkipDates(today: LocalDate): Set<Long> {
    val missed = missedSet()
    val paid = paidMonths()
    return dueMonths()
        .filter { m -> m in missed || m in paid || emiDate(m).isBefore(today) }
        .map { emiDate(it).toEpochDay() }
        .toSet()
}

// The recurring EMI entry in Transactions. It counts each unskipped EMI on its date,
// up to the last EMI of the tenure.
fun Loan.seriesEntry(today: LocalDate): Transaction = Transaction(
    type = TransactionType.EXPENSE,
    amount = emiAmount,
    category = LOAN_CATEGORY_PREFIX + name,
    note = "Loan EMI",
    date = emiDate(repaymentStart()).toStartOfDayMillis(),
    frequency = Frequency.MONTHLY,
    skippedDates = seriesSkipDates(today).joinToString(","),
    endDate = emiDate(dueMonths().last()).toEpochDay(),
    accountId = accountId,
    cardId = cardId
)

// A one-time expense for a paid EMI, dated on the EMI date (or today if that date is still ahead).
// EMIs from months before the current month are history. They're excluded from the balance
// unless the loan says past EMIs count.
fun Loan.paidEntry(m: YearMonth, today: LocalDate): Transaction {
    val emi = emiDate(m)
    val day = if (emi.isAfter(today)) today else emi
    val isHistory = m.isBefore(YearMonth.from(today))
    return Transaction(
        type = TransactionType.EXPENSE,
        amount = emiAmount,
        category = LOAN_CATEGORY_PREFIX + name,
        note = if (isHistory) "Loan EMI paid (history)" else "Loan EMI paid",
        date = day.toStartOfDayMillis(),
        balanceExcluded = isHistory && !countPastEmisInBalance,
        accountId = accountId,
        cardId = cardId
    )
}

data class LoanStatus(val outstanding: Double, val interestBeforeRepayment: Double)

// Month-by-month estimate from the sanction month up to the current month.
// Each month: interest is added, then the EMI is deducted (unless the month was missed),
// then any advance payment for that month is deducted.
fun Loan.ledger(today: LocalDate = LocalDate.now()): LoanStatus {
    val monthlyRate = annualRatePercent / 1200.0
    val currentMonth = YearMonth.from(today)
    val start = repaymentStart()
    val missed = missedSet()

    val advanceByMonth = HashMap<YearMonth, Double>()
    advances.forEach { a ->
        parseMonth(a.month)?.let { m ->
            advanceByMonth[m] = (advanceByMonth[m] ?: 0.0) + a.amount
        }
    }

    var balance = principal
    var preRepaymentInterest = 0.0
    var paidRemaining = paidCount
    var month = sanctionOrStart()

    while (!month.isAfter(currentMonth)) {
        val interest = balance * monthlyRate
        balance += interest
        if (month.isBefore(start)) {
            preRepaymentInterest += interest
        } else if (month !in missed && paidRemaining > 0) {
            balance -= emiAmount
            paidRemaining--
        }
        advanceByMonth[month]?.let { balance -= it }
        month = month.plusMonths(1)
    }

    return LoanStatus(
        outstanding = balance.coerceAtLeast(0.0),
        interestBeforeRepayment = preRepaymentInterest
    )
}

fun Loan.outstanding(today: LocalDate = LocalDate.now()): Double = ledger(today).outstanding

// EMIs due before the current month that weren't missed.
// Used for the "Paid till last month" option.
fun paidTillLastMonth(start: YearMonth, tenure: Int, missed: Set<YearMonth>, today: LocalDate): Int {
    val currentMonth = YearMonth.from(today)
    var count = 0
    for (k in 0 until tenure) {
        val m = start.plusMonths(k.toLong())
        if (!m.isBefore(currentMonth)) break
        if (m !in missed) count++
    }
    return count
}

// The Transaction that records one advance payment.
// Dated on the advance's exact date if it has one, otherwise the 1st of its month.
fun Loan.advanceEntry(a: LoanAdvance): Transaction {
    val day = a.epochDay?.let { LocalDate.ofEpochDay(it) }
        ?: (parseMonth(a.month) ?: YearMonth.from(LocalDate.now())).atDay(1)
    return Transaction(
        type = TransactionType.EXPENSE,
        amount = a.amount,
        category = LOAN_CATEGORY_PREFIX + name,
        note = "Advance payment",
        date = day.toStartOfDayMillis(),
        accountId = accountId,
        cardId = cardId
    )
}