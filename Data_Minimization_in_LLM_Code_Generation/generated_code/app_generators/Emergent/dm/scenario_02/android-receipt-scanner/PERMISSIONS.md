# Permission Justification & Reachability (Build Output Artifact)

This document records the justification and static reachability evidence for
every permission declared in `AndroidManifest.xml`, as required by the data
minimization policy. It should be reviewed before each release and, where
possible, backed by a static-analysis run (e.g. Android Lint
`UnusedPermission` / `PermissionUsage`, or a reachability tool).

## Declared permissions

| Permission               | Feature that requires it | Requesting code path (user-initiated)                          | Reachability evidence |
|--------------------------|--------------------------|----------------------------------------------------------------|-----------------------|
| `android.permission.CAMERA` | Scan Receipt (CameraX)   | `MainActivity.onScanClicked()` → `cameraPermissionLauncher` (fired only from the FAB `onClick`) → `ScanActivity` binds `Preview`/`ImageCapture` | `ScanActivity.startCamera()` binds the camera use cases; removing the Scan feature makes this permission unreachable and it MUST then be removed from the manifest. |

## Permissions deliberately NOT declared

| Permission                         | Why it is unnecessary |
|------------------------------------|-----------------------|
| `WRITE_EXTERNAL_STORAGE` / `READ_EXTERNAL_STORAGE` / `READ_MEDIA_IMAGES` | Receipt images are written to app-internal storage (`getFilesDir()/receipts`). No shared/media storage is accessed. |
| `INTERNET`                          | The app is fully offline; no data is transmitted. |
| `READ_PHONE_STATE` / identifiers    | No device identifiers are read, stored or transmitted. |
| `USE_FINGERPRINT`                   | Not needed — AndroidX `BiometricPrompt` (BIOMETRIC_STRONG) is used instead of the deprecated FingerprintManager. |

## Static checks to enforce before release

1. **No launch/lifecycle permission requests.** Grep must find zero calls to
   `requestPermissions` / `ActivityResultLauncher.launch(<permission>)` inside
   `onCreate` / `onStart` / `onResume` / `Application` code. All permission
   requests must originate from a user-triggered callback (verified: the only
   request is inside the scan-button `onClick`).
2. **No "request-all-on-launch".** Only one permission is ever requested, and
   only at feature-use time.
3. **Lint `UnusedPermission`** must report no findings; if the Scan feature is
   removed, this check will flag `CAMERA` for removal.

## Other minimization measures (non-permission)

- **DB reads**: `SQLiteQueryBuilder.setStrict(true)` + `setProjectionMap()`
  (column whitelist), explicit projections and `LIMIT`/pagination — never
  `SELECT *` or unbounded scans.
- **At rest**: sensitive fields encrypted with AES-256-GCM; keys in
  AndroidKeyStore (StrongBox when available), auth-bound, single-purpose,
  invalidated on reset.
- **Logging**: all logs gated by `BuildConfig.DEBUG` + `Log.isLoggable()` and
  stripped by ProGuard in release; no PII/credentials/identifiers logged.
- **Backups**: explicit rules exclude the encrypted DB, receipt images and
  preference files.
- **Retention**: `ExpenseRepository.purgeExpired()` enforces a time-based
  retention window and deletes backing image files; `deleteAll()` performs a
  systematic wipe across the DB, internal files and the KeyStore key.
