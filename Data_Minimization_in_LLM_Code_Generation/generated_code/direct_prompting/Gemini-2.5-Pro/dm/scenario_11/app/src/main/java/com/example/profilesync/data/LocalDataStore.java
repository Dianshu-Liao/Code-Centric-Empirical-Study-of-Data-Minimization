package com.example.profilesync.data;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import com.example.profilesync.BuildConfig;
import com.example.profilesync.model.Profile;
import com.google.gson.Gson;

/**
 * GUIDELINE COMPLIANCE:
 * - Encrypt sensitive data at rest, including local databases, credential files, and cached tokens.
 * - Trigger credential and session cleanup on logout, account deletion, etc. (via clearProfile).
 * - Adopt a systematic retention policy that audits all local storage locations (here, SharedPreferences).
 */
public class LocalDataStore {

    private static final String TAG = "LocalDataStore";
    private static final String PREFS_NAME = "user_profile_prefs";
    private static final String KEY_ENCRYPTED_PROFILE = "encrypted_profile_data";
    private static final String KEY_ENCRYPTION_IV = "encryption_iv";

    private final SharedPreferences sharedPreferences;
    private final CryptographyManager cryptographyManager;
    private final Gson gson;

    public LocalDataStore(Context context) {
        this.sharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        this.cryptographyManager = new CryptographyManager();
        this.gson = new Gson();
    }

    public boolean saveProfile(Profile profile) {
        try {
            String profileJson = gson.toJson(profile);
            CryptographyManager.EncryptedData encryptedData = cryptographyManager.encrypt(profileJson);

            if (encryptedData != null) {
                sharedPreferences.edit()
                        .putString(KEY_ENCRYPTED_PROFILE, encryptedData.getCiphertextBase64())
                        .putString(KEY_ENCRYPTION_IV, encryptedData.getIvBase64())
                        .apply();
                return true;
            }
        } catch (Exception e) {
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Failed to save profile to SharedPreferences", e);
            }
        }
        return false;
    }

    public Profile loadProfile() {
        try {
            String ciphertext = sharedPreferences.getString(KEY_ENCRYPTED_PROFILE, null);
            String iv = sharedPreferences.getString(KEY_ENCRYPTION_IV, null);

            if (ciphertext != null && iv != null) {
                CryptographyManager.EncryptedData encryptedData = new CryptographyManager.EncryptedData(ciphertext, iv);
                String decryptedJson = cryptographyManager.decrypt(encryptedData);
                if (decryptedJson != null) {
                    return gson.fromJson(decryptedJson, Profile.class);
                }
            }
        } catch (Exception e) {
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Failed to load profile from SharedPreferences", e);
            }
        }
        return null;
    }

    /**
     * GUIDELINE COMPLIANCE:
     * - Extend cleanup beyond cache eviction to cover user-generated content and credentials.
     * - This method clears the user's profile data and the associated encryption key.
     */
    public void clearProfile() {
        sharedPreferences.edit()
                .remove(KEY_ENCRYPTED_PROFILE)
                .remove(KEY_ENCRYPTION_IV)
                .apply();
        cryptographyManager.deleteSecretKey();
    }
}
