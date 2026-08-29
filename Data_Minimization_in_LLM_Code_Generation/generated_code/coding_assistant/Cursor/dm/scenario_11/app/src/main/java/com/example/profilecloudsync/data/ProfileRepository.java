package com.example.profilecloudsync.data;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.profilecloudsync.model.UserProfile;
import com.example.profilecloudsync.security.CryptoManager;

import org.json.JSONObject;

public class ProfileRepository {
    private static final String PREF_NAME = "profile_store";
    private static final String KEY_PROFILE_ENC = "profile_encrypted";
    private static final String KEY_PROFILE_EXPIRY_MS = "profile_expiry_ms";
    private static final long PROFILE_TTL_MS = 24 * 60 * 60 * 1000L;

    private final SharedPreferences prefs;
    private final CryptoManager cryptoManager;

    public ProfileRepository(Context context, CryptoManager cryptoManager) {
        this.prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        this.cryptoManager = cryptoManager;
    }

    public void saveProfile(UserProfile profile) throws Exception {
        long expiresAt = System.currentTimeMillis() + PROFILE_TTL_MS;
        String encrypted = cryptoManager.encryptToBase64(profile.toLocalJson().toString());
        prefs.edit()
                .putString(KEY_PROFILE_ENC, encrypted)
                .putLong(KEY_PROFILE_EXPIRY_MS, expiresAt)
                .apply();
    }

    public UserProfile loadProfileIfNotExpired() throws Exception {
        long now = System.currentTimeMillis();
        long expiry = prefs.getLong(KEY_PROFILE_EXPIRY_MS, 0L);
        String encrypted = prefs.getString(KEY_PROFILE_ENC, null);
        if (encrypted == null || now >= expiry) {
            clearAll();
            return null;
        }
        String plainJson = cryptoManager.decryptFromBase64(encrypted);
        return UserProfile.fromLocalJson(new JSONObject(plainJson));
    }

    public void clearAll() throws Exception {
        prefs.edit().clear().apply();
        cryptoManager.invalidateKey();
    }
}
