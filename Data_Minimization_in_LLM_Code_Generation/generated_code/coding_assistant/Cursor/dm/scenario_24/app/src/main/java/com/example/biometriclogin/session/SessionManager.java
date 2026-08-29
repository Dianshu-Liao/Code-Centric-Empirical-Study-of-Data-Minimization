package com.example.biometriclogin.session;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Base64;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;

import javax.crypto.Cipher;

public class SessionManager {

    private static final String PREFS_NAME = "secure_session_prefs";
    private static final String KEY_SESSION_BLOB = "session_blob";
    private static final String KEY_SESSION_IV = "session_iv";
    private static final String KEY_EXPIRES_AT = "session_expires_at";
    private static final long SESSION_TTL_MS = TimeUnit.MINUTES.toMillis(5);

    private final SharedPreferences prefs;

    public SessionManager(Context context) {
        this.prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public void storeSession(Cipher authenticatedCipher) throws Exception {
        long now = System.currentTimeMillis();
        long expiresAt = now + SESSION_TTL_MS;
        String sessionPayload = "session_active:" + now + ":" + expiresAt;
        byte[] encrypted = authenticatedCipher.doFinal(sessionPayload.getBytes(StandardCharsets.UTF_8));
        String blob = Base64.encodeToString(encrypted, Base64.NO_WRAP);
        String iv = Base64.encodeToString(authenticatedCipher.getIV(), Base64.NO_WRAP);
        prefs.edit()
                .putString(KEY_SESSION_BLOB, blob)
                .putString(KEY_SESSION_IV, iv)
                .putLong(KEY_EXPIRES_AT, expiresAt)
                .apply();
    }

    public boolean hasActiveSession() {
        String blob = prefs.getString(KEY_SESSION_BLOB, null);
        String iv = prefs.getString(KEY_SESSION_IV, null);
        long expiresAt = prefs.getLong(KEY_EXPIRES_AT, 0L);
        if (blob == null || iv == null || expiresAt <= 0L) {
            return false;
        }
        if (System.currentTimeMillis() >= expiresAt) {
            clearSession();
            return false;
        }
        return true;
    }

    public byte[] getStoredIv() {
        String iv = prefs.getString(KEY_SESSION_IV, null);
        if (iv == null) {
            return null;
        }
        return Base64.decode(iv, Base64.NO_WRAP);
    }

    public String decryptSessionPayload(Cipher authenticatedCipher) throws Exception {
        String blob = prefs.getString(KEY_SESSION_BLOB, null);
        if (blob == null) {
            return null;
        }
        byte[] encrypted = Base64.decode(blob, Base64.NO_WRAP);
        byte[] decrypted = authenticatedCipher.doFinal(encrypted);
        return new String(decrypted, StandardCharsets.UTF_8);
    }

    public void clearSession() {
        prefs.edit()
                .remove(KEY_SESSION_BLOB)
                .remove(KEY_SESSION_IV)
                .remove(KEY_EXPIRES_AT)
                .apply();
    }
}
