package com.example.loginapp.auth;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.example.loginapp.BuildConfig;
import com.example.loginapp.model.User;
import com.example.loginapp.util.ValidationUtils;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Handles email/password authentication.
 *
 * <p>This implementation uses a small in-memory user store to simulate a backend
 * so the app is self-contained. Every authentication failure is logged in detail
 * via {@link Log} to aid debugging. Failure logs include a stable error code,
 * the (masked) email, the failure reason and the current attempt counter.</p>
 */
public class AuthManager {

    private static final String TAG = "AuthManager";

    /** Max failed attempts per email before the account is temporarily locked. */
    private static final int MAX_ATTEMPTS = 5;

    private static AuthManager instance;

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    /** Fake credential store: email -> password. Replace with a real backend. */
    private final Map<String, String> credentialStore = new HashMap<>();

    /** Tracks failed attempts per email to demonstrate lockout logging. */
    private final Map<String, AtomicInteger> failedAttempts = new HashMap<>();

    private AuthManager() {
        // Seed a demo account so the app is usable out of the box.
        credentialStore.put("user@example.com", "password123");
        credentialStore.put("admin@example.com", "admin123");
    }

    public static synchronized AuthManager getInstance() {
        if (instance == null) {
            instance = new AuthManager();
        }
        return instance;
    }

    /**
     * Attempts to authenticate the given credentials asynchronously.
     * Result is delivered on the main thread through {@code callback}.
     */
    public void login(final String rawEmail, final String password, final AuthCallback callback) {
        final String email = rawEmail == null ? "" : rawEmail.trim().toLowerCase(Locale.ROOT);

        executor.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    User user = authenticate(email, password);
                    // Reset failure counter on success.
                    failedAttempts.remove(email);
                    debugLog("Authentication SUCCESS for " + maskEmail(email));
                    deliverSuccess(callback, user);
                } catch (AuthException e) {
                    logAuthFailure(email, e);
                    deliverFailure(callback, e);
                }
            }
        });
    }

    /**
     * Synchronous core authentication logic. Throws {@link AuthException} on any
     * failure so the failure reason can be logged uniformly.
     */
    private User authenticate(String email, String password) throws AuthException {
        // 1. Basic presence validation.
        if (ValidationUtils.isEmpty(email)) {
            throw new AuthException(AuthError.EMPTY_EMAIL);
        }
        if (ValidationUtils.isEmpty(password)) {
            throw new AuthException(AuthError.EMPTY_PASSWORD);
        }

        // 2. Format validation.
        if (!ValidationUtils.isValidEmail(email)) {
            throw new AuthException(AuthError.INVALID_EMAIL_FORMAT,
                    "Rejected email did not match RFC pattern: " + maskEmail(email));
        }
        if (!ValidationUtils.isPasswordLongEnough(password)) {
            throw new AuthException(AuthError.PASSWORD_TOO_SHORT,
                    "Password length " + password.length()
                            + " is below minimum " + ValidationUtils.MIN_PASSWORD_LENGTH);
        }

        // 3. Lockout check.
        AtomicInteger attempts = failedAttempts.get(email);
        if (attempts != null && attempts.get() >= MAX_ATTEMPTS) {
            throw new AuthException(AuthError.ACCOUNT_LOCKED,
                    "Account " + maskEmail(email) + " locked after "
                            + attempts.get() + " failed attempts");
        }

        // 4. Simulate a small network/backend latency.
        simulateNetworkDelay();

        // 5. Credential verification against the fake store.
        if (!credentialStore.containsKey(email)) {
            throw new AuthException(AuthError.USER_NOT_FOUND,
                    "No user record found for " + maskEmail(email));
        }

        String expected = credentialStore.get(email);
        if (!expected.equals(password)) {
            throw new AuthException(AuthError.WRONG_PASSWORD,
                    "Password mismatch for " + maskEmail(email));
        }

        // Success.
        String displayName = email.substring(0, email.indexOf('@'));
        return new User(email, displayName);
    }

    /**
     * Emits a detailed, structured debug log for an authentication failure.
     * This is the central place where all auth failures are traced.
     */
    private void logAuthFailure(String email, AuthException exception) {
        AuthError error = exception.getError();

        // Increment and record the attempt counter for credential failures.
        int attemptCount = 0;
        if (error == AuthError.WRONG_PASSWORD || error == AuthError.USER_NOT_FOUND) {
            AtomicInteger counter = failedAttempts.get(email);
            if (counter == null) {
                counter = new AtomicInteger(0);
                failedAttempts.put(email, counter);
            }
            attemptCount = counter.incrementAndGet();
        }

        String message = String.format(Locale.ROOT,
                "AUTH FAILURE | code=%s | reason=%s | email=%s | attempt=%d/%d | detail=%s",
                error.getCode(),
                error.name(),
                maskEmail(email),
                attemptCount,
                MAX_ATTEMPTS,
                exception.getMessage());

        // Warn-level for expected credential errors, error-level for anything else.
        switch (error) {
            case EMPTY_EMAIL:
            case EMPTY_PASSWORD:
            case INVALID_EMAIL_FORMAT:
            case PASSWORD_TOO_SHORT:
            case USER_NOT_FOUND:
            case WRONG_PASSWORD:
            case ACCOUNT_LOCKED:
                Log.w(TAG, message);
                break;
            default:
                Log.e(TAG, message, exception);
                break;
        }

        // Verbose stack trace only when debug logging build flag is on.
        if (BuildConfig.AUTH_DEBUG_LOGGING) {
            Log.d(TAG, "AUTH FAILURE stack trace for code " + error.getCode(), exception);
        }
    }

    private void debugLog(String message) {
        if (BuildConfig.AUTH_DEBUG_LOGGING) {
            Log.d(TAG, message);
        }
    }

    /**
     * Masks the local part of an email for safe logging (never log full PII).
     * e.g. "john.doe@example.com" -> "jo***@example.com"
     */
    private String maskEmail(String email) {
        if (email == null || email.isEmpty()) {
            return "<empty>";
        }
        int at = email.indexOf('@');
        if (at <= 0) {
            return "***";
        }
        String local = email.substring(0, at);
        String domain = email.substring(at);
        String visible = local.length() <= 2 ? local.substring(0, 1) : local.substring(0, 2);
        return visible + "***" + domain;
    }

    private void simulateNetworkDelay() {
        try {
            Thread.sleep(600);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private void deliverSuccess(final AuthCallback callback, final User user) {
        mainHandler.post(new Runnable() {
            @Override
            public void run() {
                callback.onSuccess(user);
            }
        });
    }

    private void deliverFailure(final AuthCallback callback, final AuthException exception) {
        mainHandler.post(new Runnable() {
            @Override
            public void run() {
                callback.onFailure(exception);
            }
        });
    }
}
