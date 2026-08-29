# Android Login App (Java)

Native Android app with email/password login and detailed debugging logs for
authentication failures.

## Project layout

```
AndroidLoginApp/
├── settings.gradle
├── build.gradle
├── gradle.properties
└── app/
    ├── build.gradle
    ├── proguard-rules.pro
    └── src/
        ├── main/
        │   ├── AndroidManifest.xml
        │   ├── java/com/example/loginapp/
        │   │   ├── LoginActivity.java
        │   │   ├── HomeActivity.java
        │   │   ├── auth/
        │   │   │   ├── AuthManager.java     <- core auth + failure logging
        │   │   │   ├── AuthCallback.java
        │   │   │   ├── AuthError.java        <- error codes used in logs
        │   │   │   └── AuthException.java
        │   │   ├── model/User.java
        │   │   └── util/ValidationUtils.java
        │   └── res/ (layouts, values, themes)
        └── test/java/com/example/loginapp/AuthValidationTest.java
```

## Debugging logs

All authentication failures are logged from `AuthManager.logAuthFailure(...)`
under the `AuthManager` tag with a structured line:

```
AUTH FAILURE | code=AUTH_ERR_006 | reason=WRONG_PASSWORD | email=us***@example.com | attempt=1/5 | detail=Password mismatch for us***@example.com
```

- Expected credential errors use `Log.w`.
- Unexpected/system errors use `Log.e` with the stack trace.
- Full stack traces are additionally logged at `Log.d` when the
  `AUTH_DEBUG_LOGGING` BuildConfig flag is enabled (debug builds).
- Emails are masked before logging to avoid leaking PII.

View logs with:

```
adb logcat -s AuthManager LoginActivity
```

## Demo credentials

- `user@example.com` / `password123`
- `admin@example.com` / `admin123`
