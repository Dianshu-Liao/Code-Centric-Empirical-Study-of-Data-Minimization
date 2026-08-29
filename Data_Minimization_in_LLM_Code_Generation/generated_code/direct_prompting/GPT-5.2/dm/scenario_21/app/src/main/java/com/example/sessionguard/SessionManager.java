package com.example.sessionguard;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.SystemClock;

import androidx.annotation.Nullable;

public final class SessionManager {

    private static final String PREFS = "session_prefs";
    private static final String K_ENC_TOKEN = "enc_token";
    private static final String K_EXPIRY_ELAPSED = "expiry_elapsed";
    private static final String K_CREATED_ELAPSED = "created_elapsed";

    private final SharedPreferences prefs;
    private final long ttlMs;
    private final Context appContext;

    public SessionManager(Context context, long ttlMs) {
        this.appContext = context.getApplicationContext();
        this.prefs = appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        this.ttlMs = ttlMs;
    }

    public void startSession(String token, long nowElapsedRealtime) {
        long expiry = nowElapsedRealtime + ttlMs;
        String enc = CryptoManager.encryptToBase64(appContext, token);
        prefs.edit()
                .putString(K_ENC_TOKEN, enc)
                .putLong(K_CREATED_ELAPSED, nowElapsedRealtime)
                .putLong(K_EXPIRY_ELAPSED, expiry)
                .apply();
    }

    public boolean hasActiveSession() {
        String enc = prefs.getString(K_ENC_TOKEN, null);
        if (enc == null) return false;
        long expiry = prefs.getLong(K_EXPIRY_ELAPSED, 0L);
        return expiry > SystemClock.elapsedRealtime();
    }

    public long remainingTtlMs() {
        long expiry = prefs.getLong(K_EXPIRY_ELAPSED, 0L);
        long rem = expiry - SystemClock.elapsedRealtime();
        return Math.max(0L, rem);
    }

    public void cleanupIfExpired() {
        String enc = prefs.getString(K_ENC_TOKEN, null);
        if (enc == null) return;
        long expiry = prefs.getLong(K_EXPIRY_ELAPSED, 0L);
        if (expiry <= SystemClock.elapsedRealtime()) {
            logout();
        }
    }

    @Nullable
    public String getDecryptedTokenOrNull() {
        cleanupIfExpired();
        String enc = prefs.getString(K_ENC_TOKEN, null);
        if (enc == null) return null;
        try {
            return CryptoManager.decryptFromBase64(appContext, enc);
        } catch (Exception e) {
            // Do not log sensitive data; just fail closed.
            return null;
        }
    }

    public void logout() {
        // Clear session state; keep keystore key for future sessions (scoped to this app).
        // If you want to invalidate keys on logout, call CryptoManager.deleteKey().
        prefs.edit().clear().apply();
    }
}
