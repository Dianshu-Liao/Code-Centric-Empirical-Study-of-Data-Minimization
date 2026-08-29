# BookmarkApp — Native Android (Java)

Lightweight app that saves bookmarked articles to a remote backend, built
around the data-minimization compliance requirements.

## Structure
```
app/src/main/java/com/example/bookmarks/
  MainActivity.java              # UI, user-triggered biometric unlock, add/save, logout cleanup
  crypto/CryptoManager.java      # AES-256-GCM keys in AndroidKeyStore
  data/BookmarkContract.java     # explicit SQLite schema (no SELECT *)
  data/BookmarkDbHelper.java     # encrypted cache, whitelisted/bounded queries, retention purge
  data/BookmarkRepository.java   # remote-first sync + local cache, off-main-thread
  data/SessionManager.java       # audited cleanup of all local storage on logout
  model/Bookmark.java            # minimal record
  net/ApiClient.java             # HTTPS-only, sends only required fields, no PII in logs/URLs
  net/TokenStore.java            # short-lived, in-memory, non-persisted token
  ui/BookmarkAdapter.java        # RecyclerView adapter
  util/SecureLog.java            # BuildConfig.DEBUG + Log.isLoggable guarded logging
app/src/main/AndroidManifest.xml # only INTERNET + USE_BIOMETRIC, each justified
app/src/main/res/xml/            # explicit backup rules, TLS-only network config
```

## Permission → feature mapping (data minimization)
| Permission            | Required by                              | Reachability |
|-----------------------|------------------------------------------|--------------|
| `INTERNET`            | Bookmark sync with remote backend        | `net.ApiClient` (HttpsURLConnection) |
| `USE_BIOMETRIC`       | Unlock gate before viewing bookmarks     | `MainActivity` (BiometricPrompt) |

No storage, camera, location, contacts, or phone-state permissions are declared
because no current feature needs them.
