package com.project.finapp.ui.tour

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private data class TourStep(
    val title: String,
    val where: String,
    val points: List<String>
)

private val TOUR_STEPS = listOf(
    TourStep(
        title = "Welcome",
        where = "Start here",
        points = listOf(
            "Track income, expenses, savings, investments, bank accounts, credit cards and loans in one place.",
            "All data stays on this phone. Nothing is sent anywhere.",
            "This short tour shows where each feature is. You can replay it from Settings."
        )
    ),
    TourStep(
        title = "Home",
        where = "Home tab",
        points = listOf(
            "The available balance card shows your total money and each account's balance.",
            "Net worth, Forecast, Loans & EMIs and Credit cards are cards you can tap for details.",
            "Coming up shows your next scheduled payments. Recent transactions shows your latest entries.",
            "Turn these cards on or off in Settings → Home sections."
        )
    ),
    TourStep(
        title = "Available balance",
        where = "Home → tap the Available balance card",
        points = listOf(
            "Shows your accounts and cash, with money in and money out by type.",
            "Card spending doesn't reduce this until you pay the card bill.",
            "Add a bank account or cash in hand from this page, and edit or delete them here."
        )
    ),
    TourStep(
        title = "Add an entry",
        where = "Add entry button, on Home, Transactions and Scheduled",
        points = listOf(
            "Choose the type (Income, Expense, Saving, Investment, Asset and more), amount, category and date.",
            "Paid from or Received in: cash, one of your accounts, or a credit card for expenses.",
            "Repeats: set an entry to weekly, monthly or yearly for salary, rent, SIPs and subscriptions.",
            "Loan advance: turn on the switch to record a prepayment against a loan."
        )
    ),
    TourStep(
        title = "Scheduled",
        where = "Home → Scheduled → See all",
        points = listOf(
            "Each recurring entry appears once, with its next date and repeat rule.",
            "Filter by type, and switch between soonest first and latest first.",
            "Tap ⋮ to edit or delete. For a recurring entry you can delete only the next date, or all occurrences."
        )
    ),
    TourStep(
        title = "Transactions",
        where = "Home → Recent transactions → See all",
        points = listOf(
            "Browse by month with the arrows. You can see up to 12 months ahead for scheduled items.",
            "The top card shows income, expenses and net for the month.",
            "Filter chips narrow the list by type. The sort icon switches between newest and oldest first.",
            "Swipe a row left, or tap ⋮, to delete it."
        )
    ),
    TourStep(
        title = "Forecast",
        where = "Home → Forecast card",
        points = listOf(
            "Projects your balance for 7, 30, 60 or 90 days, the next week, or the next month.",
            "Sections show Income, Fixed expenses (bills, SIPs, EMIs) and Anticipated expenses by category.",
            "Anticipated spending is estimated from your last 90 days, or the last 3 months for a monthly forecast.",
            "Card dues to be paid are deducted from the projected balance."
        )
    ),
    TourStep(
        title = "Credit cards",
        where = "Home → Credit cards",
        points = listOf(
            "Each card has a limit, statement date and payment due date.",
            "Available credit is the limit minus outstanding. Each card expense reduces it.",
            "Pay a bill with a Card payment entry from an account. This reduces the outstanding.",
            "After each statement, edit the card and set Outstanding as of to the statement date."
        )
    ),
    TourStep(
        title = "Loans & EMIs",
        where = "Home → Loans & EMIs",
        points = listOf(
            "Enter the loan amount, interest rate, and either the EMI or the number of EMIs. The other is calculated.",
            "Choose the account or card each EMI is paid from.",
            "Mark EMIs as paid when they're debited. Advance payments reduce the outstanding.",
            "Optional: sanction month, repayment start, missed EMIs, and EMIs already paid."
        )
    ),
    TourStep(
        title = "Net worth",
        where = "Home → Net worth",
        points = listOf(
            "Net worth = available balance + savings and investments + assets − card dues and loans.",
            "Add assets such as FDs, gold and property, with their estimated current value.",
            "Liabilities can be included or excluded in Settings."
        )
    ),
    TourStep(
        title = "Profile and Settings",
        where = "Profile tab and Settings tab",
        points = listOf(
            "Profile holds your name and gender.",
            "Settings has categories, transaction types, currency, appearance (System, Light or Dark), forecast period and app lock.",
            "App lock uses your phone's fingerprint, face or screen lock."
        )
    ),
    TourStep(
        title = "You're all set",
        where = "Settings → App tour",
        points = listOf(
            "Start by adding your bank account or cash balance, then your credit cards and loans.",
            "Add your regular income and bills as repeating entries so the forecast is useful.",
            "You can replay this tour any time from Settings → App tour."
        )
    )
)

@Composable
fun TourScreen(onFinish: () -> Unit) {
    var step by rememberSaveable { mutableStateOf(0) }
    val last = TOUR_STEPS.lastIndex
    val current = TOUR_STEPS[step]

    // System back goes to the previous step; on the first step it closes the tour
    BackHandler {
        if (step > 0) step-- else onFinish()
    }

    Column(
        Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "${step + 1} of ${TOUR_STEPS.size}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onFinish) { Text("Skip tour") }
        }

        LinearProgressIndicator(
            progress = { (step + 1f) / TOUR_STEPS.size },
            modifier = Modifier.fillMaxWidth(),
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )

        Spacer(Modifier.height(8.dp))

        Text(
            current.title,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            "Where: ${current.where}",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary
        )

        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            current.points.forEach { point ->
                Row {
                    Text(
                        "•  ",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        point,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            OutlinedButton(
                onClick = { if (step > 0) step-- },
                enabled = step > 0
            ) {
                Text("Back")
            }
            Button(onClick = { if (step < last) step++ else onFinish() }) {
                Text(if (step == last) "Finish" else "Next", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}