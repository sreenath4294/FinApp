package com.project.finapp.domain

import kotlin.math.ceil
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToLong

// Longest loan the calculator will accept
const val MAX_TENURE_MONTHS = 600

data class EmiTerms(
    val emi: Double,
    val tenure: Int,
    val emiCalculated: Boolean,
    val tenureCalculated: Boolean
)

// Interest charged in one month on the principal
fun monthlyInterest(principal: Double, annualRatePercent: Double): Double =
    principal * annualRatePercent / 1200.0

private fun round2(v: Double): Double = (v * 100).roundToLong() / 100.0

// Works out the EMI and tenure from the amount, rate, and whichever of EMI or tenure is given.
// If both are given, they're used as entered. Returns null when the values can't form a loan.
fun resolveEmiTerms(
    principal: Double,
    annualRatePercent: Double,
    emi: Double?,
    tenure: Int?
): EmiTerms? {
    if (principal <= 0 || annualRatePercent < 0) return null
    val r = annualRatePercent / 1200.0

    return when {
        emi != null && tenure != null -> {
            if (emi <= 0 || tenure <= 0 || tenure > MAX_TENURE_MONTHS) {
                null
            } else {
                EmiTerms(emi, tenure, emiCalculated = false, tenureCalculated = false)
            }
        }

        tenure != null -> {
            if (tenure <= 0 || tenure > MAX_TENURE_MONTHS) {
                null
            } else {
                // Standard EMI formula: P × r × (1+r)^n / ((1+r)^n − 1)
                val calc = if (r == 0.0) {
                    principal / tenure
                } else {
                    val growth = (1 + r).pow(tenure)
                    principal * r * growth / (growth - 1)
                }
                EmiTerms(round2(calc), tenure, emiCalculated = true, tenureCalculated = false)
            }
        }

        emi != null -> {
            if (emi <= 0) {
                null
            } else {
                // Solve the same formula for n: n = −ln(1 − P×r / EMI) / ln(1 + r)
                val n = if (r == 0.0) {
                    ceil(principal / emi)
                } else {
                    if (emi <= principal * r) return null // EMI doesn't cover the monthly interest
                    -ln(1 - principal * r / emi) / ln(1 + r)
                }
                val months = ceil(n).toInt().coerceAtLeast(1)
                if (months > MAX_TENURE_MONTHS) {
                    null
                } else {
                    EmiTerms(emi, months, emiCalculated = false, tenureCalculated = true)
                }
            }
        }

        else -> null
    }
}