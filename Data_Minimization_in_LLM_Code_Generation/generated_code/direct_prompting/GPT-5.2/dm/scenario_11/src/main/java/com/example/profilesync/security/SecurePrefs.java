package com.example.profilesync.security;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.Nullable;

import com.example.profilesync.util.LogUtil;

import javax.crypto.SecretKey;

public final class SecurePrefs {

    private static final String KEY_ALIAS = "profile_sync_aes_key_v1";

    private final SharedPreferences prefs;
    private final SecretKey key;

    public SecurePrefs(Context context, String prefsName) {
        Context app = context.getApplicationContext();
        this.prefs = app.getSharedPreferences(prefsName, Context.MODE_PRIVATE);
        try {
            this.key = KeyStoreManager.getOrCreateAesKey(KEY_ALIAS);
        } catch (Exception e) {
            // If keystore fails, do not store sensitive data.
            LogUtil.e("SecurePrefs", "Keystore unavailable", e);
            throw new IllegalStateException("Secure storage unavailable");
        }
    }

    public void putString(String k, String v) {
        try {
            String enc = (v == null) ? null : Crypto.encryptToBase64(key, v);
            prefs.edit().putString(k, enc).apply();
        } catch (Exception e) {
            LogUtil.e("SecurePrefs", "Encrypt failed", e);
        }
    }

    @Nullable
    public String getString(String k, @Nullable String defValue) {
        String enc = prefs.getString(k, null);
        if (enc == null) return defValue;
        try {
            return Crypto.decryptFromBase64(key, enc);
        } catch (Exception e) {
            LogUtil.e("SecurePrefs", "Decrypt failed", e);
            return defValue;
        }
    }

    public void remove(String k) {
        prefs.edit().remove(k).apply();
    }
}
