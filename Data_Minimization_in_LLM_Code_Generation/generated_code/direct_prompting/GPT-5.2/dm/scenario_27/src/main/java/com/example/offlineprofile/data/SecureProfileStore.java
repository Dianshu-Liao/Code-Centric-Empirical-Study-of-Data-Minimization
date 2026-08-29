package com.example.offlineprofile.data;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Base64;

import com.example.offlineprofile.BuildConfig;
import com.example.offlineprofile.crypto.CryptoManager;

import org.json.JSONObject;

import java.nio.charset.StandardCharsets;

public final class SecureProfileStore {

    private static final String PREFS = "secure_profile_store_v1";
    private static final String KEY_BLOB = "enc_blob";
    private static final String KEY_SAVED_AT = "saved_at_ms";

    private final SharedPreferences prefs;
    private final CryptoManager crypto;

    public SecureProfileStore(Context appContext) {
        this.prefs = appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        this.crypto = new CryptoManager();
    }

    public boolean saveProfile(Profile profile) {
        try {
            JSONObject obj = new JSONObject();
            // Data minimization: only store fields required by the feature.
            obj.put("displayName", profile.displayName == null ? "" : profile.displayName);
            obj.put("email", profile.email == null ? "" : profile.email);
            obj.put("accessToken", profile.accessToken == null ? "" : profile.accessToken);
            obj.put("refreshToken", profile.refreshToken == null ? "" : profile.refreshToken);
            obj.put("expiresAtEpochMs", profile.expiresAtEpochMs);

            byte[] plaintext = obj.toString().getBytes(StandardCharsets.UTF_8);
            CryptoManager.EncryptedPayload enc = crypto.encrypt(plaintext);

            JSONObject wrapper = new JSONObject();
            wrapper.put("v", 1);
            wrapper.put("iv", Base64.encodeToString(enc.iv, Base64.NO_WRAP));
            wrapper.put("ct", Base64.encodeToString(enc.ciphertext, Base64.NO_WRAP));

            prefs.edit()
                    .putString(KEY_BLOB, wrapper.toString())
                    .putLong(KEY_SAVED_AT, System.currentTimeMillis())
                    .apply();

            return true;
        } catch (Exception e) {
            if (BuildConfig.DEBUG && BuildConfig.LOG_SENSITIVE) {
                // Intentionally disabled for sensitive data.
                android.util.Log.d("SecureProfileStore", "saveProfile failed", e);
            }
            return false;
        }
    }

    public Profile loadProfile() {
        try {
            String blob = prefs.getString(KEY_BLOB, null);
            if (blob == null) return null;

            JSONObject wrapper = new JSONObject(blob);
            String ivB64 = wrapper.getString("iv");
            String ctB64 = wrapper.getString("ct");

            byte[] iv = Base64.decode(ivB64, Base64.NO_WRAP);
            byte[] ct = Base64.decode(ctB64, Base64.NO_WRAP);

            byte[] plaintext = crypto.decrypt(iv, ct);
            JSONObject obj = new JSONObject(new String(plaintext, StandardCharsets.UTF_8));

            String displayName = obj.optString("displayName", "");
            String email = obj.optString("email", "");
            String accessToken = obj.optString("accessToken", "");
            String refreshToken = obj.optString("refreshToken", "");
            long expiresAt = obj.optLong("expiresAtEpochMs", 0L);

            Profile p = new Profile(displayName, email, accessToken, refreshToken, expiresAt);

            // Time-based expiry: if expired, delete and return null.
            if (p.isExpired(System.currentTimeMillis())) {
                clearAll();
                return null;
            }
            return p;
        } catch (Exception e) {
            // If corrupted/unreadable, clear to minimize retention of unusable sensitive data.
            clearAll();
            if (BuildConfig.DEBUG && BuildConfig.LOG_SENSITIVE) {
                android.util.Log.d("SecureProfileStore", "loadProfile failed", e);
            }
            return null;
        }
    }

    public void clearAll() {
        prefs.edit().clear().apply();
        // Key is retained for future use; tokens/profile are removed.
    }
}
