# Data-Minimization Compliance Map

How each guideline maps to code in this project.

## Permissions
- **Declare only what is needed / no template reuse** — `AndroidManifest.xml`
  declares exactly 4 permissions, each with an inline feature comment.
- **No request-all-on-launch / user-tied requests** — all runtime requests live
  in `PermissionHelper` and are invoked from user callbacks only (see
  `PERMISSIONS.md`). Biometric prompt starts on the Unlock button tap.
- **Record which feature needs each permission** — `PERMISSIONS.md`.

## SQLite / ContentProvider hygiene (`data/TaskRepository.java`)
- Uses `SQLiteQueryBuilder` with `setStrict(true)` and a `setProjectionMap()`
  column whitelist.
- Every read passes an **explicit projection** (never `SELECT *`), a **row-level
  selection predicate**, and a bounded **LIMIT/OFFSET** (pagination).
- `getPendingReminderTimes()` selects only `_id` + `remind_at` — the minimal
  columns needed to re-arm alarms, with no content decryption.

## Identifiers / SDKs / payloads
- No third-party analytics/ads SDKs are bundled; nothing to audit or disable.
- No persistent hardware identifier is read. Alarm intents carry only the
  scoped row id (`task_id`), never task content.
- No network payloads exist (no `INTERNET`).

## Logging (`util/SecureLog.java` + `proguard-rules.pro`)
- All logging is guarded by `BuildConfig.DEBUG` and `Log.isLoggable()`.
- Contract: never pass raw titles/notes/credentials to the logger.
- Release build strips `Log.d/v/i` via `-assumenosideeffects`.

## Backups (`res/xml/backup_rules.xml`, `data_extraction_rules.xml`)
- Explicit rules (no default full backup). Encrypted DB, key vault, and secure
  prefs are excluded; only non-sensitive UI settings are retained.

## Keys & Crypto (`security/CryptoManager.java`, `SecretVault.java`, `data/DataCipher.java`)
- Master key lives in **AndroidKeyStore**; key material never enters app storage.
- **AES-256-GCM** (authenticated encryption). No ECB/CBC, no DES/3DES.
- Envelope scheme: a random DEK is wrapped by the keystore key; only the wrapped
  DEK is persisted (`vault.bin`).
- Key is **user-authentication bound** (`setUserAuthenticationRequired(true)`,
  every-use auth) and **invalidated on new biometric enrollment**.
- Key/DEK are removed on logout/reset (`RetentionPolicy.wipeAllLocalData`).

## Biometrics (`security/BiometricAuthManager.java`, `ui/UnlockActivity.java`)
- Uses `androidx.biometric.BiometricPrompt` (not `FingerprintManagerCompat`),
  `BIOMETRIC_STRONG` (Class 3).
- Sensitive crypto is bound via `BiometricPrompt.CryptoObject`.
- Raw biometric data is never accessed/stored; only platform callbacks are used.
- The prompt is cancelled in `onPause()`.

## Encryption at rest
- Task `title` and `notes` are stored as AES-GCM ciphertext; timestamps needed
  for scheduling/queries are kept as plain longs (minimal, non-PII).

## Retention & cleanup (`util/RetentionPolicy.java`)
- Time-based expiry: completed tasks older than the retention window are purged
  on each unlock (`enforce()`).
- `wipeAllLocalData()` clears DB, key vault, keystore key, in-memory session,
  and preferences — invoked on **Lock/Logout** and **Delete all data (reset)**
  from `SettingsActivity`. Auditing covers SharedPreferences, SQLite, and
  internal files rather than isolated fixes.
