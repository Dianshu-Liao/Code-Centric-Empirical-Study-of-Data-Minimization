# Permission Justification & Static Reachability

| Permission | Feature / Library | Static Reachability | User-Triggered? |
|---|---|---|---|
| `android.permission.READ_CALENDAR` | Calendar event import | `CalendarHelper.queryUpcomingEvents()` → `ContentResolver.query(CalendarContract.Instances.CONTENT_URI, ...)` | Yes — only called from `MainActivity.onImportRequested()`, which is bound to `btnImport.setOnClickListener()` |

## Notes
- No other permissions are declared. The app does not access contacts, location, storage, or network.
- The single permission request is never issued in `onCreate()`, `onResume()`, or any lifecycle callback. It is gated behind user interaction with the "Import Events" button.
- The `permissionLauncher` callback explicitly ties the request result back to the button-initiated flow.
