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
 * Manages API token storage and retrieval using AndroidKeyStore with AES-256-GCM encryption.
 * Follows Android Data Minimization & Security Compliance guidelines:
 * - Uses hardware-backed keystore key material (AndroidKeyStore).
 * - Implements AES-256 in Galois/Counter Mode (GCM) for authenticated encryption.
 * - Applies time-based expiration for cached API tokens.
 * - Provides immediate credential invalidation and state cleanup on token reset/logout.
 * - Suppresses logging of raw tokens or sensitive credential output.
 */
public class TokenManager {

    private static final String TAG = "TokenManager";
    private static final String KEY_ALIAS = "ApiTokenSecretKey";
    private static final String ANDROID_KEYSTORE = "AndroidKeyStore";
    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int GCM_TAG_LENGTH_BITS = 128;

    private static final String PREF_NAME = "secure_token_prefs";
    private static final String KEY_ENCRYPTED_TOKEN = "encrypted_token";
    private static final String KEY_TOKEN_IV = "token_iv";
    private static final String KEY_TOKEN_TIMESTAMP = "token_timestamp";

    // Default token time-to-live: 1 hour (3600 seconds)
    private static final long DEFAULT_TTL_MILLIS = 3600 * 1000L;

    private final SharedPreferences sharedPreferences;

    public TokenManager(Context context) {
        this.sharedPreferences = context.getApplicationContext()
                .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    /**
     * Encrypts and stores the given API token locally with a timestamp for expiration tracking.
     *
     * @param plainTextToken The raw token string to securely store.
     * @return true if save was successful, false otherwise.
     */
    public boolean saveToken(String plainTextToken) {
        if (plainTextToken == null || plainTextToken.trim().isEmpty()) {
            logDebug("Cannot save empty or null token");
            return false;
        }

        try {
            SecretKey secretKey = getOrCreateSecretKey();
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, secretKey);

            byte[] iv = cipher.getIV();
            byte[] encryptedBytes = cipher.doFinal(plainTextToken.getBytes(StandardCharsets.UTF_8));

            String encodedEncrypted = Base64.encodeToString(encryptedBytes, Base64.NO_WRAP);
            String encodedIv = Base64.encodeToString(iv, Base64.NO_WRAP);
            long currentTime = System.currentTimeMillis();

            sharedPreferences.edit()
                    .putString(KEY_ENCRYPTED_TOKEN, encodedEncrypted)
                    .putString(KEY_TOKEN_IV, encodedIv)
                    .putLong(KEY_TOKEN_TIMESTAMP, currentTime)
                    .apply();

            logDebug("API token securely encrypted and saved.");
            return true;
        } catch (Exception e) {
            logError("Failed to encrypt and save token", e);
            return false;
        }
    }

    /**
     * Retrieves and decrypts the stored API token if it exists and has not expired.
     * If expired, automatically triggers credential cleanup.
     *
     * @return The decrypted token, or null if missing or expired.
     */
    public String getToken() {
        String encodedEncrypted = sharedPreferences.getString(KEY_ENCRYPTED_TOKEN, null);
        String encodedIv = sharedPreferences.getString(KEY_TOKEN_IV, null);
        long timestamp = sharedPreferences.getLong(KEY_TOKEN_TIMESTAMP, 0L);

        if (encodedEncrypted == null || encodedIv == null) {
            logDebug("No stored token found");
            return null;
        }

        // Time-based expiry check
        if (System.currentTimeMillis() - timestamp > DEFAULT_TTL_MILLIS) {
            logDebug("Token expired. Invalidating stored credentials.");
            clearToken();
            return null;
        }

        try {
            SecretKey secretKey = getOrCreateSecretKey();
            byte[] encryptedBytes = Base64.decode(encodedEncrypted, Base64.NO_WRAP);
            byte[] iv = Base64.decode(encodedIv, Base64.NO_WRAP);

            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            GCMParameterSpec spec = new GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv);
            cipher.init(Cipher.DECRYPT_MODE, secretKey, spec);

            byte[] decryptedBytes = cipher.doFinal(encryptedBytes);
            return new String(decryptedBytes, StandardCharsets.UTF_8);
        } catch (Exception e) {
            logError("Failed to decrypt stored token", e);
            clearToken();
            return null;
        }
    }

    /**
     * Checks if a valid, non-expired token is stored.
     *
     * @return true if valid token exists.
     */
    public boolean hasValidToken() {
        return getToken() != null;
    }

    /**
     * Clears all stored encrypted credential data from local storage.
     */
    public void clearToken() {
        sharedPreferences.edit()
                .remove(KEY_ENCRYPTED_TOKEN)
                .remove(KEY_TOKEN_IV)
                .remove(KEY_TOKEN_TIMESTAMP)
                .apply();
        logDebug("Local API token wiped successfully.");
    }

    private SecretKey getOrCreateSecretKey() throws Exception {
        KeyStore keyStore = KeyStore.getInstance(ANDROID_KEYSTORE);
        keyStore.load(null);

        if (keyStore.containsAlias(KEY_ALIAS)) {
            KeyStore.SecretKeyEntry secretKeyEntry = (KeyStore.SecretKeyEntry) keyStore.getEntry(KEY_ALIAS, null);
            if (secretKeyEntry != null) {
                return secretKeyEntry.getSecretKey();
            }
        }

        KeyGenerator keyGenerator = KeyGenerator.getInstance(
                KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE);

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

    private void logDebug(String message) {
        if (BuildConfig.DEBUG) {
            Log.d(TAG, message);
        }
    }

    private void logError(String message, Throwable throwable) {
        if (BuildConfig.DEBUG) {
            Log.e(TAG, message, throwable);
        }
    }
}
