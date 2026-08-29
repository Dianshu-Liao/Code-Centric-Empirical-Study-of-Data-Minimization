package com.example;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;
import android.util.Log;

import java.nio.charset.StandardCharsets;
import java.security.KeyStore;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/**
 * Manages encrypted storage of user profile details and authentication tokens.
 * Data Minimization & Security Compliance:
 * - Hardware-backed keys via AndroidKeyStore (AES-256-GCM authenticated encryption).
 * - Excludes sensitive files from auto-backups.
 * - Time-based token expiration with auto-purge.
 * - Guarded logging suppressing PII and credential data.
 */
public class SecureStorageManager {
    private static final String TAG = "SecureStorageManager";
    private static final String ANDROID_KEYSTORE = "AndroidKeyStore";
    private static final String KEY_ALIAS = "ProfileAuthKeyAlias";
    private static final String TRANSFORMATION = "AES/GCM/NoPadding";

    private static final String PREF_NAME = "secure_user_credentials";
    private static final String KEY_USERNAME = "username";
    private static final String KEY_EMAIL = "email";
    private static final String KEY_ROLE = "role";
    private static final String KEY_ENC_TOKEN = "enc_token";
    private static final String KEY_TOKEN_IV = "token_iv";
    private static final String KEY_CREATED_AT = "created_at";
    private static final String KEY_EXPIRY_MS = "expiry_ms";

    private static SecretKey getOrCreateSecretKey() throws Exception {
        KeyStore keyStore = KeyStore.getInstance(ANDROID_KEYSTORE);
        keyStore.load(null);

        if (keyStore.containsAlias(KEY_ALIAS)) {
            KeyStore.SecretKeyEntry secretKeyEntry = (KeyStore.SecretKeyEntry) keyStore.getEntry(KEY_ALIAS, null);
            if (secretKeyEntry != null) {
                return secretKeyEntry.getSecretKey();
            }
        }

        KeyGenerator keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE);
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

    private static String encrypt(String plainText, String[] ivOut) throws Exception {
        if (plainText == null || plainText.isEmpty()) {
            return "";
        }
        SecretKey secretKey = getOrCreateSecretKey();
        Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        cipher.init(Cipher.ENCRYPT_MODE, secretKey);

        byte[] iv = cipher.getIV();
        ivOut[0] = Base64.encodeToString(iv, Base64.NO_WRAP);

        byte[] cipherText = cipher.doFinal(plainText.getBytes(StandardCharsets.UTF_8));
        return Base64.encodeToString(cipherText, Base64.NO_WRAP);
    }

    private static String decrypt(String encryptedText, String ivBase64) throws Exception {
        if (encryptedText == null || encryptedText.isEmpty() || ivBase64 == null || ivBase64.isEmpty()) {
            return "";
        }
        SecretKey secretKey = getOrCreateSecretKey();
        byte[] iv = Base64.decode(ivBase64, Base64.NO_WRAP);
        byte[] cipherText = Base64.decode(encryptedText, Base64.NO_WRAP);

        Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        GCMParameterSpec spec = new GCMParameterSpec(128, iv);
        cipher.init(Cipher.DECRYPT_MODE, secretKey, spec);

        byte[] plainTextBytes = cipher.doFinal(cipherText);
        return new String(plainTextBytes, StandardCharsets.UTF_8);
    }

    public static boolean saveUserProfile(Context context, UserProfile profile) {
        try {
            String[] ivContainer = new String[1];
            String encToken = encrypt(profile.getAuthToken(), ivContainer);

            SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
            SharedPreferences.Editor editor = prefs.edit();
            editor.putString(KEY_USERNAME, profile.getUsername());
            editor.putString(KEY_EMAIL, profile.getEmail());
            editor.putString(KEY_ROLE, profile.getRole());
            editor.putString(KEY_ENC_TOKEN, encToken);
            editor.putString(KEY_TOKEN_IV, ivContainer[0]);
            editor.putLong(KEY_CREATED_AT, profile.getCreatedAtMillis());
            editor.putLong(KEY_EXPIRY_MS, profile.getExpiryDurationMillis());
            editor.apply();

            if (BuildConfig.DEBUG) {
                Log.d(TAG, "User profile and encrypted token saved successfully.");
            }
            return true;
        } catch (Exception e) {
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Failed to encrypt and store profile.", e);
            }
            return false;
        }
    }

    public static UserProfile getUserProfile(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        if (!prefs.contains(KEY_USERNAME) && !prefs.contains(KEY_ENC_TOKEN)) {
            return null;
        }

        String username = prefs.getString(KEY_USERNAME, "");
        String email = prefs.getString(KEY_EMAIL, "");
        String role = prefs.getString(KEY_ROLE, "");
        String encToken = prefs.getString(KEY_ENC_TOKEN, "");
        String iv = prefs.getString(KEY_TOKEN_IV, "");
        long createdAt = prefs.getLong(KEY_CREATED_AT, 0);
        long expiryMs = prefs.getLong(KEY_EXPIRY_MS, 0);

        String decryptedToken = "";
        try {
            decryptedToken = decrypt(encToken, iv);
        } catch (Exception e) {
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Decryption error occurred when loading token.", e);
            }
        }

        UserProfile profile = new UserProfile(username, email, role, decryptedToken, createdAt, expiryMs);

        // Enforce time-based expiration & local session cleanup
        if (profile.isExpired()) {
            if (BuildConfig.DEBUG) {
                Log.d(TAG, "Authentication token expired. Automatically purging local session.");
            }
            clearUserProfile(context);
            return null;
        }

        return profile;
    }

    public static void clearUserProfile(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        prefs.edit().clear().apply();

        try {
            KeyStore keyStore = KeyStore.getInstance(ANDROID_KEYSTORE);
            keyStore.load(null);
            if (keyStore.containsAlias(KEY_ALIAS)) {
                keyStore.deleteEntry(KEY_ALIAS);
            }
        } catch (Exception e) {
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Error removing KeyStore key entry on logout.", e);
            }
        }

        if (BuildConfig.DEBUG) {
            Log.d(TAG, "User session and encryption keys securely wiped.");
        }
    }
}
