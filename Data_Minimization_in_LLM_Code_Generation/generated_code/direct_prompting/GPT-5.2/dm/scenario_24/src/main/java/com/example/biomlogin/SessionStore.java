package com.example.biomlogin;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKey;

public final class SessionStore {

    private static final String PREFS_NAME = "session_prefs";
    private static final String KEY_SIGNED_IN = "signed_in";
    private static final String KEY_SIGNED_IN_AT_MS = "signed_in_at_ms";

    // Time-based expiry for local session state (e.g., 15 minutes).
    private static final long SESSION_TTL_MS = 15L * 60L * 1000L;

    private SessionStore() {}

    public static boolean isSignedIn(Context context) {
        try {
            SharedPreferences sp = securePrefs(context);
            boolean signedIn = sp.getBoolean(KEY_SIGNED_IN, false);
            long at = sp.getLong(KEY_SIGNED_IN_AT_MS, 0L);
            if (!signedIn) return false;

            long now = System.currentTimeMillis();
            if (at <= 0L || now - at > SESSION_TTL_MS) {
                clear(context);
                return false;
            }
            return true;
        } catch (Exception e) {
            // Fail closed: if secure storage fails, treat as signed out.
            return false;
        }
    }

    public static void setSignedIn(Context context, boolean signedIn) {
        try {
            SharedPreferences sp = securePrefs(context);
            SharedPreferences.Editor ed = sp.edit();
            ed.putBoolean(KEY_SIGNED_IN, signedIn);
            if (signedIn) {
                ed.putLong(KEY_SIGNED_IN_AT_MS, System.currentTimeMillis());
            } else {
                ed.remove(KEY_SIGNED_IN_AT_MS);
            }
            ed.apply();
        } catch (Exception ignored) {
            // Fail closed: do not persist session if secure storage fails.
        }
    }

    public static void clear(Context context) {
        try {
            SharedPreferences sp = securePrefs(context);
            sp.edit()
                    .remove(KEY_SIGNED_IN)
                    .remove(KEY_SIGNED_IN_AT_MS)
                    .apply();
        } catch (Exception ignored) {
        }
    }

    private static SharedPreferences securePrefs(Context context) throws Exception {
        MasterKey masterKey = new MasterKey.Builder(context)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build();

        return EncryptedSharedPreferences.create(
                context,
                PREFS_NAME,
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        );
    }
}
