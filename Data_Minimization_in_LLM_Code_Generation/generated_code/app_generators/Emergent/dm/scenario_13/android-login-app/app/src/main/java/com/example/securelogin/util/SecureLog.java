package com.example.securelogin.util;

import android.util.Log;

import com.example.securelogin.BuildConfig;

/**
 * Central logging wrapper enforcing data-minimization logging guidelines.
 *
 * Rules enforced here:
 *  - All diagnostic output is guarded by {@link BuildConfig#DEBUG}, so nothing
 *    is emitted in release builds (ProGuard additionally strips the calls).
 *  - Raw user input, credentials, email addresses and device identifiers are
 *    NEVER logged. Authentication-failure logging records only a coarse,
 *    non-sensitive reason code, which is sufficient for debugging.
 */
public final class SecureLog {

    private static final String TAG = "SecureLogin";

    private SecureLog() { }

    /** Generic debug log — no-op in release, and callers must pass non-PII text. */
    public static void d(String message) {
        if (BuildConfig.DEBUG && Log.isLoggable(TAG, Log.DEBUG)) {
            Log.d(TAG, message);
        }
    }

    /**
     * Debug log for an authentication failure.
     *
     * Only the enum reason is logged — never the submitted email, password,
     * password length, or any identifier. This gives developers actionable
     * debugging information without persisting or exposing sensitive data.
     */
    public static void authFailure(AuthFailureReason reason) {
        if (BuildConfig.DEBUG && Log.isLoggable(TAG, Log.DEBUG)) {
            Log.d(TAG, "Authentication failed: reason=" + reason.name());
        }
    }

    /** Coarse, non-sensitive failure classifications used for debug logging. */
    public enum AuthFailureReason {
        EMPTY_INPUT,
        MALFORMED_EMAIL,
        UNKNOWN_ACCOUNT,
        WRONG_PASSWORD,
        DECRYPTION_ERROR,
        HASHING_ERROR,
        SESSION_EXPIRED,
        BIOMETRIC_UNAVAILABLE,
        BIOMETRIC_REJECTED
    }
}
