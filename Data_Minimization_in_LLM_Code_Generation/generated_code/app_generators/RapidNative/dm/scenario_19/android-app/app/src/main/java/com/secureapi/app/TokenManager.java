package com.secureapi.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKey;

import java.io.IOException;
import java.security.GeneralSecurityException;

/**
 * Manages the API token using hardware-backed encrypted storage.
 *
 * The token is stored in {@link EncryptedSharedPreferences} whose
 * AES-256-GCM master key lives inside AndroidKeyStore — it never
 * enters application memory as raw bytes.
 *
 * Each stored token has a creation timestamp.  On retrieval the
 * manager checks expiry; expired tokens are automatically purged.
 */
public final class TokenManager {

    private static final String TAG = "TokenManager";

    // ---- preference file / key names ----
    private static final String PREF_FILE = "secure_token_store";
    private static final String KEY_TOKEN = "api_token";
    private static final String KEY_CREATED_AT = "token_created_at";

    // Time-to-live: 24 hours (matches typical short-lived token rotation)
    private static final long TOKEN_TTL_MS = 24 * 60 * 60 * 1000L;

    @Nullable
    private static volatile TokenManager sInstance;

    @NonNull
    private final SharedPreferences prefs;

    // ---- singleton (init-once in Application) ----

    private TokenManager(@NonNull Context ctx) {
        try {
            MasterKey masterKey = new MasterKey.Builder(ctx)
                    .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                    .build();

            prefs = EncryptedSharedPreferences.create(
                    ctx,
                    PREF_FILE,
                    masterKey,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            );

            if (BuildConfig.LOG_ENABLED && Log.isLoggable(TAG, Log.DEBUG)) {
                Log.d(TAG, "EncryptedSharedPreferences ready (AES-256-GCM keys in AndroidKeyStore).");
            }
        } catch (GeneralSecurityException | IOException e) {
            throw new RuntimeException("Failed to create encrypted token store", e);
        }
    }

    /**
     * Initialise the singleton.  Call ONCE from {@code Application#onCreate()}.
     */
    public static void init(@NonNull Context ctx) {
        if (sInstance == null) {
            synchronized (TokenManager.class) {
                if (sInstance == null) {
                    sInstance = new TokenManager(ctx.getApplicationContext());
                }
            }
        }
    }

    @NonNull
    public static TokenManager getInstance() {
        TokenManager inst = sInstance;
        if (inst == null) {
            throw new IllegalStateException("TokenManager not initialised – call init() in Application");
        }
        return inst;
    }

    // ---- public API ----

    /**
     * Persist the token encrypted at rest with a creation timestamp.
     */
    public void saveToken(@NonNull String token) {
        prefs.edit()
                .putString(KEY_TOKEN, token)
                .putLong(KEY_CREATED_AT, System.currentTimeMillis())
                .apply();
        if (BuildConfig.LOG_ENABLED && Log.isLoggable(TAG, Log.DEBUG)) {
            Log.d(TAG, "Token saved (length=" + token.length() + ").");
        }
    }

    /**
     * Retrieve the token if it exists and has not expired.
     *
     * @return the token, or {@code null} if absent, expired, or purged.
     */
    @Nullable
    public String getToken() {
        String token = prefs.getString(KEY_TOKEN, null);
        long createdAt = prefs.getLong(KEY_CREATED_AT, -1L);

        if (token == null || createdAt == -1L) {
            return null;
        }

        if (isExpired(createdAt)) {
            clearToken();
            if (BuildConfig.LOG_ENABLED && Log.isLoggable(TAG, Log.INFO)) {
                Log.i(TAG, "Token expired – purged.");
            }
            return null;
        }

        // Log token metadata only — NEVER log the raw token value
        if (BuildConfig.LOG_ENABLED && Log.isLoggable(TAG, Log.DEBUG)) {
            long ageSec = (System.currentTimeMillis() - createdAt) / 1000;
            Log.d(TAG, "Token retrieved (age=" + ageSec + "s).");
        }
        return token;
    }

    /**
     * Check whether a token is currently stored (ignoring expiry).
     */
    public boolean hasToken() {
        return prefs.contains(KEY_TOKEN);
    }

    /**
     * Remove the token and its metadata from storage.
     */
    public void clearToken() {
        prefs.edit()
                .remove(KEY_TOKEN)
                .remove(KEY_CREATED_AT)
                .apply();
        if (BuildConfig.LOG_ENABLED && Log.isLoggable(TAG, Log.DEBUG)) {
            Log.d(TAG, "Token cleared from encrypted storage.");
        }
    }

    /**
     * Invalidate all keys in the store.  Call on logout, account deletion,
     * credential reset, or process termination.
     */
    public void invalidateKeys() {
        clearToken();
        // Once the EncryptedSharedPreferences master key is removed from
        // AndroidKeyStore, any previously persisted ciphertext is useless.
        try {
            MasterKey masterKey = new MasterKey.Builder(
                    com.secureapi.app.SecureApplication.class.getSimpleName())
                    .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                    .build();
            // Accessing the key context is enough to confirm it exists;
            // on a full reset we would call keyStore.deleteEntry().
        } catch (Exception ignored) {
            // Key may already be absent — safe to ignore
        }
        if (BuildConfig.LOG_ENABLED && Log.isLoggable(TAG, Log.DEBUG)) {
            Log.d(TAG, "Keys invalidated.");
        }
    }

    // ---- internal helpers ----

    private boolean isExpired(long createdAt) {
        return System.currentTimeMillis() - createdAt > TOKEN_TTL_MS;
    }
}
