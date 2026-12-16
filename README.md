# Finance Tracker

An Android app to track income, expenses, savings, and investments, and to forecast upcoming expenses for the next 30 days.

## Features

- Log income, expenses, savings, and investments
- Set entries to repeat weekly, monthly, or yearly (salary, rent, SIPs, EMIs, subscriptions)
- 30-day forecast showing expected income, scheduled payments, estimated everyday spending, and projected balance
- All data stored locally on the device

## How the forecast works

- Scheduled items (bills, SIPs, EMIs, subscriptions) are projected on their repeat schedule.
- Everyday spending is estimated from the average daily expense over the last 90 days.
- Projected balance = current available balance + expected income − scheduled payments − estimated everyday spending.

## Tech stack

- Kotlin
- Jetpack Compose with Material 3
- Room database (with KSP)
- ViewModel and Kotlin Flows

## Requirements

- Android Studio (latest stable)
- JDK 17
- Android SDK with API 34
- Minimum Android version: 8.0 (API 26)

## Getting started

1. Clone the repository and switch to the `develop` branch:
   ```bash
   git clone https://github.com/YOUR_USERNAME/FinApp.git
   cd FinApp
   git checkout develop
   ```
2. Open the project folder in Android Studio.
3. Set **Gradle JDK** to JDK 17 under **Settings → Build Tools → Gradle**.
4. Sync Gradle and run the app on an emulator or device.

## Project structure

```
app/src/main/java/com/example/finance/
├── Models.kt            # Transaction entity, enums, DAO, database
├── Finance.kt           # Summary and forecast calculations
├── FinanceViewModel.kt  # ViewModel exposing transactions
└── MainActivity.kt      # Compose UI
```

## Roadmap

- Date picker for entries
- Category budgets with alerts
- Charts for monthly and category spending
- Mark scheduled bills as paid
- CSV export and backup
- Biometric lock

## License

Add a license here if you plan to share the project.