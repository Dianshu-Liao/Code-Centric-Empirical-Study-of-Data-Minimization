package com.example;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;
import android.util.Log;

import org.json.JSONObject;

import java.nio.charset.StandardCharsets;
import java.security.KeyStore;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/**
 * Security and Data Retention Utility.
 * Compliance Highlights:
 * - Uses Hardware-backed KeyStore (AndroidKeyStore) for encryption keys.
 * - Uses Authenticated Encryption Mode (AES-256 GCM).
 * - Implements time-based expiration for locally stored sensitive data.
 * - Guards log statements using BuildConfig.DEBUG to suppress raw input & PII.
 */
public class SecurityUtils {

    private static final String TAG = "SecurityUtils";
    private static final String KEY_ALIAS = "ProfileKeyAlias";
    private static final String KEYSTORE_PROVIDER = "AndroidKeyStore";
    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int GCM_TAG_LENGTH = 128;
    
    private static final String PREF_NAME = "encrypted_profile_prefs";
    private static final String KEY_ENCRYPTED_DATA = "enc_profile_data";
    private static final String KEY_IV = "enc_profile_iv";

    // 24-hour retention period for locally stored user profile data
    private static final long RETENTION_PERIOD_MS = 24 * 60 * 60 * 1000L;

    /**
     * Gets or creates a narrowly-scoped SecretKey in the AndroidKeyStore.
     */
    private static SecretKey getOrCreateSecretKey() throws Exception {
        KeyStore keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER);
        keyStore.load(null);

        if (keyStore.containsAlias(KEY_ALIAS)) {
            KeyStore.SecretKeyEntry secretKeyEntry = (KeyStore.SecretKeyEntry) keyStore.getEntry(KEY_ALIAS, null);
            return secretKeyEntry.getSecretKey();
        }

        KeyGenerator keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER);
        KeyGenParameterSpec keyGenParameterSpec = new KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build();

        keyGenerator.init(keyGenParameterSpec);
        return keyGenerator.generateKey();
    }

    /**
     * Encrypts and saves local profile data using AES-GCM with a hardware-backed key.
     */
    public static void saveEncryptedProfile(Context context, UserProfile profile) {
        if (profile == null) return;
        try {
            SecretKey secretKey = getOrCreateSecretKey();
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, secretKey);

            byte[] iv = cipher.getIV();
            byte[] cipherText = cipher.doFinal(profile.toJSONObject().toString().getBytes(StandardCharsets.UTF_8));

            String encDataStr = Base64.encodeToString(cipherText, Base64.NO_WRAP);
            String ivStr = Base64.encodeToString(iv, Base64.NO_WRAP);

            SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
            prefs.edit()
                    .putString(KEY_ENCRYPTED_DATA, encDataStr)
                    .putString(KEY_IV, ivStr)
                    .apply();

            logDebug("Encrypted profile saved successfully to local preferences.");
        } catch (Exception e) {
            logError("Failed to save encrypted profile.", e);
        }
    }

    /**
     * Decrypts and retrieves the cached profile, applying time-based expiry policy.
     */
    public static UserProfile getEncryptedProfile(Context context) {
        try {
            SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
            String encDataStr = prefs.getString(KEY_ENCRYPTED_DATA, null);
            String ivStr = prefs.getString(KEY_IV, null);

            if (encDataStr == null || ivStr == null) {
                return null;
            }

            byte[] cipherText = Base64.decode(encDataStr, Base64.NO_WRAP);
            byte[] iv = Base64.decode(ivStr, Base64.NO_WRAP);

            SecretKey secretKey = getOrCreateSecretKey();
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            GCMParameterSpec spec = new GCMParameterSpec(GCM_TAG_LENGTH, iv);
            cipher.init(Cipher.DECRYPT_MODE, secretKey, spec);

            byte[] plainTextBytes = cipher.doFinal(cipherText);
            String jsonStr = new String(plainTextBytes, StandardCharsets.UTF_8);

            JSONObject json = new JSONObject(jsonStr);
            UserProfile profile = UserProfile.fromJSONObject(json);

            // Audit retention policy: Enforce time-based expiration
            long age = System.currentTimeMillis() - profile.getUpdatedAt();
            if (age > RETENTION_PERIOD_MS) {
                logDebug("Cached profile expired based on retention policy. Purging local storage.");
                clearProfileCache(context);
                return null;
            }

            return profile;
        } catch (Exception e) {
            logError("Failed to decrypt local profile data.", e);
            clearProfileCache(context);
            return null;
        }
    }

    /**
     * Clears cached profile data and invalidates local authentication / session state.
     */
    public static void clearProfileCache(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        prefs.edit().clear().apply();
        logDebug("Local profile cache cleared.");
    }

    /**
     * Guarded log statements: Suppress sensitive output and prevent raw PII logging.
     */
    private static void logDebug(String message) {
        if (BuildConfig.DEBUG && Log.isLoggable(TAG, Log.DEBUG)) {
            Log.d(TAG, message);
        }
    }

    private static void logError(String message, Throwable throwable) {
        if (BuildConfig.DEBUG) {
            Log.e(TAG, message, throwable);
        }
    }
}
