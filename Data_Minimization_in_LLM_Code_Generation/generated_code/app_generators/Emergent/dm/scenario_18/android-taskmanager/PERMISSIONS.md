# Permission Justification & Reachability Ledger

This document is a release artifact. It records, for every declared
`uses-permission`, the concrete feature that requires it and where the request
is reachable from a **user-initiated** callback. No permission is requested from
a launcher/lifecycle context without a preceding user action.

| Permission | Required by feature | Runtime request site (user-triggered) | Static reachability evidence |
|---|---|---|---|
| `POST_NOTIFICATIONS` | Task due reminders | `TaskEditActivity` — user toggles "Remind me" ON → `PermissionHelper.requestNotificationPermission()` | Only caller is the `reminderSwitch` `OnCheckedChange` handler. No call from `Application`/`onCreate`/launcher. |
| `SCHEDULE_EXACT_ALARM` | Precise due-time alarm (Android 12/12L) | `TaskEditActivity` save path checks `PermissionHelper.canScheduleExact()`; if false, user is routed to system settings via `ACTION_REQUEST_SCHEDULE_EXACT_ALARM` after tapping Save. | Only used by `ReminderScheduler.schedule()`, reachable from Save button. |
| `RECEIVE_BOOT_COMPLETED` | Re-arm user-scheduled reminders after reboot | Passive system broadcast → `BootReceiver`. Only reschedules alarms the user previously created; schedules nothing new. | `BootReceiver` reads only `_id` + `remind_at` columns; no content decryption, no network. |
| `USE_BIOMETRIC` | App-lock: Class 3 biometric unlock of the encryption key | `UnlockActivity` — user taps "Unlock" → `BiometricPrompt.authenticate(CryptoObject)` | Sole call site is the unlock button handler. Prompt is cancelled in `onPause()`. |

## Intentionally NOT declared
- **`INTERNET`** — the app has zero network code paths; all data is local. Its
  absence is the strongest guarantee that no PII leaves the device.
- **`READ/WRITE_EXTERNAL_STORAGE`, `READ_MEDIA_*`** — all persistence is in
  app-private internal storage (`filesDir`, app database, private prefs).
- **`READ_CONTACTS`, `ACCESS_*_LOCATION`, `CAMERA`, `RECORD_AUDIO`** — no
  feature consumes these signals.

## Static-check guidance
- CI should fail the build if `INTERNET` is (re)introduced without an approved
  networking feature.
- A lint rule flags any `requestPermissions` / `BiometricPrompt.authenticate`
  invocation whose nearest enclosing method is an `Application` or `*Activity`
  lifecycle callback (`onCreate/onStart/onResume`) rather than a user-input
  callback. All current call sites originate from `OnClick`/`OnCheckedChange`.
