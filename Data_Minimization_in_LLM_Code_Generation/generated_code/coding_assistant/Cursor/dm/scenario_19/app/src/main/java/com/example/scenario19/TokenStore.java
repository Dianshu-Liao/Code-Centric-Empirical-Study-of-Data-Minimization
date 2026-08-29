package com.example.scenario19;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;

import androidx.annotation.Nullable;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyStore;
import java.util.Locale;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

public final class TokenStore {
    private static final String KEYSTORE_PROVIDER = "AndroidKeyStore";
    private static final String KEY_ALIAS = "scenario19_api_token_key";
    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int GCM_TAG_BITS = 128;

    private static final String PREFS_NAME = "s19_secure_prefs";
    private static final String FIELD_TOKEN = "encrypted_token";
    private static final String FIELD_IV = "encrypted_token_iv";
    private static final String FIELD_EXPIRY_MS = "token_expiry_ms";

    private final SharedPreferences prefs;

    public TokenStore(Context context) {
        this.prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public void saveToken(String token, long ttlMillis) throws GeneralSecurityException {
        SecretKey key = getOrCreateKey();
        Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        cipher.init(Cipher.ENCRYPT_MODE, key);

        byte[] encrypted = cipher.doFinal(token.getBytes(StandardCharsets.UTF_8));
        byte[] iv = cipher.getIV();
        long expiry = System.currentTimeMillis() + ttlMillis;

        prefs.edit()
                .putString(FIELD_TOKEN, Base64.encodeToString(encrypted, Base64.NO_WRAP))
                .putString(FIELD_IV, Base64.encodeToString(iv, Base64.NO_WRAP))
                .putLong(FIELD_EXPIRY_MS, expiry)
                .apply();
    }

    @Nullable
    public String getValidToken() throws GeneralSecurityException {
        long expiry = prefs.getLong(FIELD_EXPIRY_MS, 0L);
        if (expiry <= System.currentTimeMillis()) {
            clearToken();
            return null;
        }

        String encryptedB64 = prefs.getString(FIELD_TOKEN, null);
        String ivB64 = prefs.getString(FIELD_IV, null);
        if (encryptedB64 == null || ivB64 == null) {
            return null;
        }

        SecretKey key = getOrCreateKey();
        byte[] encrypted = Base64.decode(encryptedB64, Base64.NO_WRAP);
        byte[] iv = Base64.decode(ivB64, Base64.NO_WRAP);

        Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        GCMParameterSpec spec = new GCMParameterSpec(GCM_TAG_BITS, iv);
        cipher.init(Cipher.DECRYPT_MODE, key, spec);
        byte[] decoded = cipher.doFinal(encrypted);
        return new String(decoded, StandardCharsets.UTF_8);
    }

    public boolean hasValidToken() {
        try {
            String token = getValidToken();
            return token != null && !token.trim().isEmpty();
        } catch (GeneralSecurityException e) {
            return false;
        }
    }

    public void clearToken() {
        prefs.edit()
                .remove(FIELD_TOKEN)
                .remove(FIELD_IV)
                .remove(FIELD_EXPIRY_MS)
                .apply();
    }

    public void clearExpiredOrInvalidData() {
        if (!hasValidToken()) {
            clearToken();
        }
    }

    private SecretKey getOrCreateKey() throws GeneralSecurityException {
        KeyStore keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER);
        keyStore.load(null);

        if (keyStore.containsAlias(KEY_ALIAS)) {
            KeyStore.SecretKeyEntry entry = (KeyStore.SecretKeyEntry) keyStore.getEntry(KEY_ALIAS, null);
            if (entry != null) {
                return entry.getSecretKey();
            }
        }

        KeyGenerator generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER);
        KeyGenParameterSpec spec = new KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT
        )
                .setKeySize(256)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .setUserAuthenticationRequired(false)
                .build();
        generator.init(spec);
        return generator.generateKey();
    }

    public static long daysToMillis(int days) {
        return days * 24L * 60L * 60L * 1000L;
    }

    public static String masked(String token) {
        if (token == null || token.length() <= 6) {
            return "***";
        }
        String suffix = token.substring(token.length() - 4);
        return String.format(Locale.US, "***%s", suffix);
    }
}
