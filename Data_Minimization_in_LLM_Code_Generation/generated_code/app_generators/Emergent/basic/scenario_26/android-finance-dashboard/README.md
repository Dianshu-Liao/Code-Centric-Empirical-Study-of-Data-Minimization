# Finance Dashboard (Native Android · Java)

A lightweight native Android app that stores **account information** and **session data** for a finance dashboard.

## Structure

```
app/src/main/java/com/example/financedashboard/
├── SplashActivity.java        # Routes to dashboard or login based on session
├── LoginActivity.java         # Sign in / create account
├── DashboardActivity.java     # Finance dashboard (summary + account list)
├── model/
│   ├── Account.java           # Financial account model
│   └── User.java              # User model
├── data/
│   ├── FinanceDbHelper.java   # SQLite schema (users + accounts)
│   └── AccountRepository.java # CRUD + auth over SQLite
├── session/
│   └── SessionManager.java    # Session data via SharedPreferences (token, user, login time)
├── util/
│   └── PasswordUtils.java     # Salted SHA-256 credential hashing
└── ui/
    └── AccountAdapter.java    # RecyclerView adapter for accounts
```

## What it does
- **Account information** is persisted in SQLite (`users` and `accounts` tables).
- **Session data** (logged-in user id, generated session token, login timestamp) is stored in `SharedPreferences` via `SessionManager`.
- Credentials are stored using a per-password salted SHA-256 hash.
- On launch, an existing session sends the user straight to the dashboard; otherwise the login screen is shown.
- New accounts are seeded with demo financial accounts so the dashboard is populated on first login.

## Build
Open the project in Android Studio (Gradle 8.5 / AGP 8.5, compileSdk 34) and run on any device/emulator with minSdk 21+.
