# Permission & Data-Minimization Manifest (Build Artifact)

This file records the justification and static-reachability evidence for every
declared permission, per the data-minimization guidelines. It is intended to be
reviewed before every release.

## Declared permissions

| Permission                     | Feature that requires it        | Triggering code (user-initiated)                                   | Library         |
|--------------------------------|---------------------------------|--------------------------------------------------------------------|-----------------|
| `android.permission.USE_BIOMETRIC` | Optional "Require biometric unlock" (Settings) | `SettingsActivity.setupBiometric()` toggle → `BiometricGate.authenticate()` (called only from `MainActivity.onResume()` when the user previously enabled the toggle) | androidx.biometric |

`uses-feature android.hardware.fingerprint` is declared `required="false"` so the
app installs on devices without biometric hardware.

## Deliberately NOT declared (no reachable feature needs them)

- `INTERNET`, `ACCESS_NETWORK_STATE` — the app never opens a socket. Nothing is
  transmitted off-device; there are no embedded network/analytics SDKs.
- `READ/WRITE_EXTERNAL_STORAGE`, `READ_MEDIA_*` — all data is stored in
  app-internal storage (SQLite `notes.db` + `app_settings` SharedPreferences).
- `CAMERA`, `RECORD_AUDIO`, `ACCESS_*_LOCATION`, `READ_CONTACTS`,
  `READ_PHONE_STATE` — no such features exist.

## Static checks to enforce before release

1. **No request-all-on-launch.** Grep for permission/biometric requests in
   launcher/lifecycle contexts that are not behind a user-enabled flag:
   - `BiometricGate.authenticate` is only invoked when
     `SettingsManager.isBiometricLock()` is `true` (opt-in).
2. **Permission ↔ feature reachability.** Confirm `USE_BIOMETRIC` is only
   reachable from the Settings toggle and the opt-in unlock path (single
   call-site in `BiometricGate`).
3. **Manifest hygiene.** Fail the build if any `uses-permission` has no
   corresponding row in the table above (no blind template merging).

## Data handling summary (minimization)

- **At rest:** note title/body are AES-256-GCM encrypted (`CryptoManager`);
  keys live only in `AndroidKeyStore` (hardware-backed), never in app storage or
  source. The biometric-unlock key is auth-bound and separate from the data key.
- **DB access:** reads go through `SQLiteQueryBuilder` with `setStrict(true)`,
  `setProjectionMap()` (column whitelist), explicit projections, row predicates,
  and bounded `LIMIT`/pagination. No `SELECT *`, no full-table reads.
- **Backups:** explicit rules back up only non-sensitive settings; the encrypted
  DB and any key/runtime artifacts are excluded.
- **Retention:** `NotesRepository.purgeExpired()` enforces time-based expiry;
  "Clear all data" wipes the DB, both keystore keys, and all settings.
- **Logging:** all logging is behind `BuildConfig.DEBUG` / `Log.isLoggable()`
  and stripped in release via ProGuard. Raw note content is never logged.
- **Identifiers:** no persistent hardware identifiers are read or stored.
