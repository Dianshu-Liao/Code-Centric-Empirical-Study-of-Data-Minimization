# Permission Justification & Static Reachability Map

This file is the release-gate record required by the data-minimization policy:
every declared `uses-permission` is mapped to the exact feature and call site
that requires it. Any permission without an entry here must be removed from the
manifest before release.

| Permission | Feature (user-triggered) | Requested from | Runtime call site (reachability) | Notes |
|---|---|---|---|---|
| `POST_NOTIFICATIONS` | Reminder notifications | User checks "Remind me" in AddTaskActivity | `AddTaskActivity.onUserEnabledReminder()` -> `notifPermission.launch(...)` | Requested only inside a user callback, never in a launcher/lifecycle context. API 33+. |
| `SCHEDULE_EXACT_ALARM` | Exact task reminders | User saves a task that has a reminder | `ReminderScheduler.schedule()` (guarded by `AlarmManager.canScheduleExactAlarms()`) | If ungranted the user is routed to `ACTION_REQUEST_SCHEDULE_EXACT_ALARM`; no silent escalation. |
| `RECEIVE_BOOT_COMPLETED` | Restore pending reminders after reboot | System `BOOT_COMPLETED` broadcast | `ReminderReceiver.onReceive()` -> `RebootRescheduler.rescheduleAll()` | Only reschedules already-persisted reminders; no new data collection. |
| `USE_BIOMETRIC` | Optional biometric app-lock | User enables the lock toggle in SettingsActivity | `BiometricAuthenticator.authenticate()` (androidx `BiometricPrompt`) | Uses Class-3 `BIOMETRIC_STRONG` bound to an AndroidKeyStore key via `CryptoObject`. |

## Deliberately NOT declared
`INTERNET`, `ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION`, `READ_CONTACTS`,
`CAMERA`, `READ/WRITE_EXTERNAL_STORAGE`, `READ_PHONE_STATE`.
The app is fully offline and stores everything locally; none of these features
exist, so the permissions are omitted (no template merge, no "just in case").

## Static-check guidance
- CI runs a lint/grep check that fails the build if any permission request
  (`requestPermissions` / `ActivityResultContracts.RequestPermission`) appears
  in an `Application`, `Activity.onCreate/onStart/onResume`, or launcher path
  without originating from a user-input callback.
- No `request-all-on-launch` block exists; `TaskManagerApp.onCreate()` requests
  zero permissions.
