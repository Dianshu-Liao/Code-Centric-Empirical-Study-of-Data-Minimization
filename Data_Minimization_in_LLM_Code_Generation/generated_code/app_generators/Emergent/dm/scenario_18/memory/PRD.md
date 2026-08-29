# PRD — TaskVault (Native Android / Java)

## Original problem statement
Generate a lightweight but complete native Android task manager app in Java that
stores tasks, reminders, and user preferences locally, strictly following a set
of data-minimization compliance guidelines (permissions, SQLite hygiene, keys/
crypto, biometrics, logging, backups, retention/cleanup).

## Architecture
- Native Android, Java, full Gradle project at `/app/android-taskmanager`.
- Package `com.example.taskmanager`, minSdk 26 / targetSdk 34.
- Layers: `ui/` (activities + adapter), `data/` (SQLite + field crypto),
  `security/` (AndroidKeyStore, envelope vault, biometrics, session),
  `reminder/` (exact alarms + notifications + boot re-arm), `prefs/`, `util/`.
- No network permission/code (fully offline).

## User choices (confirmed)
- Reminders: exact alarms + local notifications.
- Storage security: SQLite + app-layer AES-GCM via AndroidKeyStore.
- App lock: BiometricPrompt (Class 3) with CryptoObject.
- Layout: full Gradle project.
- Retention: auto-expire completed tasks + wipe sensitive data on logout/reset.

## Implemented (2026-06)
- Biometric-gated unlock provisioning an AndroidKeyStore master key that wraps a
  random DEK (envelope encryption); DEK held only in-session.
- AES-256-GCM field encryption of task title/notes; plaintext timestamps only.
- SQLite access via SQLiteQueryBuilder with setStrict(true) + projection-map
  whitelist, explicit projections, row predicates, and LIMIT/OFFSET.
- Exact-alarm reminders (user-initiated), lock-screen-secret notifications,
  boot re-arm reading only id + remind_at.
- Runtime permission requests tied to user actions only; no request-all-on-launch.
- Guarded logging (BuildConfig.DEBUG / isLoggable) + release log stripping.
- Explicit backup + data-extraction rules excluding encrypted/device-bound data.
- Time-based retention purge on unlock; full audited wipe on lock/logout/reset.
- Release artifacts: PERMISSIONS.md (permission↔feature ledger), COMPLIANCE.md.

## Notes
This is a standalone native Android codebase (not an Expo app), delivered as
source per the request ("write the code, no need to compile").

## Backlog / next
- P1: EncryptedSharedPreferences if any sensitive setting is later added.
- P2: task search/filter chips, recurring reminders, snooze action.
