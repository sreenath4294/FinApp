package com.project.finapp.ui.common

import androidx.compose.ui.graphics.Color
import com.project.finapp.config.CURRENCY
import com.project.finapp.data.model.Frequency
import com.project.finapp.data.model.TxType
import com.project.finapp.ui.theme.BLUE
import com.project.finapp.ui.theme.GREEN
import com.project.finapp.ui.theme.PURPLE
import com.project.finapp.ui.theme.RED
import java.time.format.DateTimeFormatter

val DAY_MONTH: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM")

fun money(v: Double) = "$CURRENCY%,.2f".format(v)

fun typeColor(t: TxType): Color = when (t) {
    TxType.INCOME -> GREEN
    TxType.EXPENSE -> RED
    TxType.SAVING -> BLUE
    TxType.INVESTMENT -> PURPLE
}

fun typeLabel(t: TxType) = t.name.lowercase().replaceFirstChar { it.uppercase() }

fun freqLabel(f: Frequency) = when (f) {
    Frequency.NONE -> "One-time"
    Frequency.WEEKLY -> "Weekly"
    Frequency.MONTHLY -> "Monthly"
    Frequency.YEARLY -> "Yearly"
}