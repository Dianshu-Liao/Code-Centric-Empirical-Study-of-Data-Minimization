# Permission Attribution (Static)

| Permission | Required By | Feature Path | Reachability Evidence |
|---|---|---|---|
| `android.permission.INTERNET` | `okhttp` + app network feature | `MainActivity` button click -> `ApiClient.fetchPost()` -> `OkHttpClient.newCall().enqueue()` | Direct call chain in Java sources; no other dangerous/runtime permissions requested |

Notes:
- Permission minimization satisfied: only `INTERNET` is declared.
- No runtime permission request APIs are used.
