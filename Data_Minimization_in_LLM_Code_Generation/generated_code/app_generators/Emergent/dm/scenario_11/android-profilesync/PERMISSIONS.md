# Permission Justification & Static Reachability Record

Compliance artifact for the data-minimization review. Every declared permission is mapped to the
single feature that requires it, with the code path that exercises it. No permission is declared
preemptively, and none is requested from a launcher/lifecycle context.

| Permission | Min/Max SDK | Feature (user-initiated) | Reachable from | Justification |
|---|---|---|---|---|
| `android.permission.INTERNET` | all | Cloud profile sync | `ProfileActivity.onSync()` → `ApiClient.get().syncProfile(...)` (Retrofit/OkHttp) | Required to transmit the profile to the HTTPS endpoint. Triggered only by the user tapping "Sync to cloud". |
| `android.permission.USE_BIOMETRIC` | 28+ | Biometric unlock of encrypted profile | `ProfileActivity.onSave()/onUnlockAndLoad()` → `BiometricAuthenticator.authenticate(...)` → `BiometricPrompt` | Required for Class 3 (`BIOMETRIC_STRONG`) authentication that gates the AES-GCM key. Triggered only by user tap. |
| `android.permission.USE_FINGERPRINT` | 23–27 (`maxSdkVersion=27`) | Same biometric unlock on legacy devices | same as above | Legacy fingerprint permission for API 23–27; capped so it is not declared on API 28+. |

## Permissions deliberately NOT declared
No location, storage (READ/WRITE_EXTERNAL_STORAGE, media), camera, microphone, contacts,
READ_PHONE_STATE, GET_ACCOUNTS, or advertising-ID permissions are declared, because no current
feature requires them. Manifest templates were not blindly merged.

## Static-check guidance (release gate)
- Flag any `requestPermissions(...)` / permission-backed API call reachable from `Application.onCreate`,
  `Activity.onCreate/onStart/onResume`, `BroadcastReceiver`, or a launcher `<intent-filter>` without an
  intervening user-input callback (`OnClickListener`, etc.).
- In this app, all permission-backed calls originate from `View.OnClickListener` handlers in
  `ProfileActivity`; `MainActivity`/`ProfileActivity` `onCreate` perform no permission requests and no
  network/biometric calls.
- Recommended tooling: Android Lint (custom `PermissionUsage` rule), R8 reachability report, and a CI
  grep gate over lifecycle methods.

## SDK data-collection audit
- Only Retrofit/OkHttp/Gson and androidx.biometric are bundled — none collect analytics or identifiers.
- OkHttp logging is forced to `NONE` in release and `BASIC` (no headers/bodies) in debug, with the
  `Authorization` header redacted (`ApiClient`).
