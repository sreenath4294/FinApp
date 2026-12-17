# Finance Tracker

A private, offline Android app to track income, expenses, savings, and investments, see what's coming up, and monitor your net worth. All data stays on your device.

- **Package:** `com.project.finapp`
- **Min Android:** 8.0 (API 26)
- **Language and UI:** Kotlin, Jetpack Compose, Material 3

## Features

### Onboarding
- First launch asks for your name and an optional gender.
- Choose categories for each transaction type, or tap **Skip, use defaults**.
- Optional app lock, which uses your phone's fingerprint, face, or screen lock.

### Home
- **Available balance** card with a breakdown by transaction type. Tap it to open the balance page.
- **Net worth** card. Tap it to open the net worth page.
- **Forecast** card for the next 7, 30, 60, or 90 days. Tap it to open the forecast page.
- **Coming up:** the next scheduled items, each with a three-dot menu, swipe-to-delete, and edit.
- **Recent transactions:** the last five entries dated today or earlier. Scheduled entries aren't shown here, since they appear under Coming up.
- **Add entry** floating button.

### Transactions
- Full list grouped by date, newest first, with **Today**, **Yesterday**, and **Upcoming** labels.
- Filter chips for each transaction type.
- Each row has a three-dot menu (Edit, Delete) and supports swipe-to-delete.

### Add and edit entries
- Choose a transaction type, amount, category, optional note, and date.
- Category suggestions appear for the selected type. Categories set up in onboarding or Settings show up here.
- Repeat options: one-time, weekly, monthly, or yearly. Recurring entries start on the date you pick.
- Future-dated entries appear in the forecast until their date arrives.
- Editing a recurring entry changes the whole series.

### Delete
- Every delete asks for confirmation.
- Recurring entries warn that all past and future occurrences will be removed.

### Balance page
- Available balance, with totals for each transaction type, grouped into money in and money out.
- An info button explains how the balance is counted.

### Net worth page
- Available balance plus the totals of money-out types marked "counts toward net worth." Savings and Investments are included by default.
- A breakdown of each contributing type.

### Forecast page
- Projected balance for the chosen window.
- Expected income, scheduled payments, and estimated everyday spending.
- Full list of upcoming items with edit, delete, and swipe actions.
- An info button explains the projection.

### Profile
- Name and gender, editable at any time.

### Settings
- **Categories:** add or remove categories for each transaction type.
- **Transaction types:** add custom types as money in or money out. Choose whether a money-out type counts toward net worth. Default types can't be removed, and a type can't be removed while entries use it.
- **Currency:** dropdown with ₹ (default), €, $, and Other for any symbol.
- **App lock:** on or off. Turning it on requires a screen lock on the phone. Turning it off requires the phone unlock.
- **Forecast window:** 7, 30, 60, or 90 days.

## How the numbers work

**Available balance** counts everything that has happened up to and including today.
- One-time entries count once, on their date.
- Recurring entries count every occurrence from their start date through today.
- Money in adds to the balance. Money out subtracts from it.
- Future-dated entries aren't counted yet.

**Net worth** = available balance + totals of money-out types marked "counts toward net worth." Those amounts already left the balance when recorded, so net worth adds them back to show your full position.

**Forecast** = available balance + expected income − scheduled payments − estimated everyday spending.
- Scheduled payments and income are the occurrences after today, within the forecast window.
- Everyday spending is the average one-time expense per day over the last 90 days, applied across the window.

## Security and privacy

- **Encrypted database:** SQLCipher encrypts the whole database file.
- **Hardware-backed key:** a random database passphrase is wrapped with a key in the Android Keystore.
- **App lock:** uses the phone's own biometric or screen lock through `BiometricPrompt`.
- **Screenshots blocked:** `FLAG_SECURE` hides the app in screenshots, screen recordings, and recent-app previews.
- **No internet permission:** the app doesn't request network access, so it can't send data anywhere.
- **Backups disabled:** `allowBackup="false"` keeps data out of Google and ADB backups.

**Important:** the database key lives on this device. If the app is uninstalled, cleared, or the phone is reset, the data can't be recovered. Keep a record of important information outside the app until backup and export are available.

## Tech stack

- Kotlin, Jetpack Compose, Material 3
- Room with a SQLCipher-encrypted database (KSP)
- ViewModel and Kotlin Flows
- BiometricPrompt for app lock
- Android Keystore for key storage

## Project structure

```
app/src/main/java/com/project/finapp/
├── MainActivity.kt              Activity setup, database, and encryption
├── config/
│   ├── AppConfig.kt             Currency options, forecast windows
│   └── DefaultCategories.kt     Default categories for each type
├── data/
│   ├── AppDataRepository.kt     Profile, settings, types, categories (key-value)
│   ├── TransactionRepository.kt Transactions
│   ├── local/                   Room DAOs, database, converters, migrations
│   └── model/                   Transaction, TransactionType, Category, Profile
├── domain/
│   ├── DateUtils.kt             Date helpers and occurrence counting
│   ├── Summary.kt               Available balance and totals
│   ├── Forecast.kt              Upcoming items and projection
│   └── NetWorth.kt              Net worth calculation
├── security/
│   ├── DbKeyManager.kt          Keystore-backed database key
│   └── BiometricLock.kt         Phone unlock prompt and screen-lock check
├── viewmodel/
│   └── FinanceViewModel.kt
└── ui/
    ├── common/                  Formatters, shared components, info button, detail header
    ├── components/             Balance card, net worth card, forecast card,
    │                           transaction and upcoming rows, row actions, filters
    ├── dialogs/                Add/edit entry, delete confirmation, currency, text input
    ├── screens/                Home, Transactions, Balance, Net worth, Forecast,
    │                           Profile, Settings, Categories, Types, Onboarding,
    │                           Lock screen, App root (navigation)
    └── theme/                  Colors and theme
```

## Requirements

- Android Studio (latest stable)
- JDK 17 (use the JDK bundled with Android Studio or a separate Temurin 17)
- Android SDK with API 34
- A phone or emulator with a screen lock set, if you want to use app lock

## Getting started

```bash
git clone https://github.com/sreenath4294/FinApp.git
cd FinApp
git checkout develop
```

1. Open the project folder in Android Studio.
2. Under **Settings → Build Tools → Gradle**, set **Gradle JDK** to JDK 17.
3. Sync Gradle and run the app.

## Roadmap

- Auto-lock when the app goes to the background
- Mark a scheduled bill as paid, moving it to the next due date
- Encrypted backup and restore
- Edit and delete from the balance and net worth pages

## Branches

- `main`: stable, tested versions.
- `develop`: day-to-day work. Feature branches merge here first, then into `main`.

## License

Add a license here if you plan to share the project.