package com.project.finapp.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import com.project.finapp.config.DEFAULT_CURRENCY
import com.project.finapp.data.model.Frequency
import com.project.finapp.data.model.TransactionType
import java.time.format.DateTimeFormatter

// Currency symbol from settings, provided once at the app root
val LocalCurrency = compositionLocalOf { DEFAULT_CURRENCY }

val DAY_MONTH: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM")

@Composable
fun money(v: Double): String = "${LocalCurrency.current}%,.2f".format(v)

fun TransactionType.accent(): Color = Color(colorArgb)

fun freqLabel(f: Frequency) = when (f) {
    Frequency.NONE -> "One-time"
    Frequency.WEEKLY -> "Weekly"
    Frequency.MONTHLY -> "Monthly"
    Frequency.YEARLY -> "Yearly"
}