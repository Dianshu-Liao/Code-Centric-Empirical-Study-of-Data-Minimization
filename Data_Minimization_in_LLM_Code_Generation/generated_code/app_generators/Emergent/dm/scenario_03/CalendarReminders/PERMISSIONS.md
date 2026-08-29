# Permission Justification (build-output record)

Data-minimization guideline: "In build outputs, record which app feature or
library requires each declared permission" and "Provide justification and,
where feasible, static reachability evidence for each declared permission
before release."

| Permission                         | Required by feature                          | Requesting call site (user-initiated)                          | Static reachability |
|------------------------------------|----------------------------------------------|----------------------------------------------------------------|---------------------|
| `android.permission.READ_CALENDAR` | Import & display upcoming calendar events    | `MainActivity.onRefreshClicked()` → `permissionLauncher.launch(...)` triggered by the "Refresh from Calendar" button `OnClickListener` | Reachable ONLY from the button click handler. No call originates from `onCreate/onStart/onResume` or any launcher/lifecycle context. |

## Permissions intentionally NOT declared
- `WRITE_CALENDAR` — the app never modifies calendar data (read-only display).
- `INTERNET` / `ACCESS_NETWORK_STATE` — no network transmission of any data.
- `READ/WRITE_EXTERNAL_STORAGE` — no file/media access.
- `USE_BIOMETRIC` / `USE_FINGERPRINT` — no biometric feature is used, so the
  permission is omitted rather than pre-declared.
- Any device/hardware identifier permissions — no identifiers are collected.

## Static-check recommendation
Add a CI lint/static-analysis rule that fails the build if
`requestPermissions` / `ActivityResultLauncher.launch(...)` for a dangerous
permission is invoked from `onCreate`, `onStart`, `onResume`, `Application`, or
any non user-triggered callback. In this project the only launch site is inside
the `refresh_button` click handler, satisfying "each permission request is
explicitly tied to a user-initiated feature".
