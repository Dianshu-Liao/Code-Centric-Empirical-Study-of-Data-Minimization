package com.example.scenario13;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.util.Base64;

import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.security.SecureRandom;
import java.util.Arrays;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;

public final class TokenStore {
    private static final String PREFS_NAME = "auth_secure_store";
    private static final String KEY_ALIAS = "auth_token_key_v1";
    private static final String FIELD_TOKEN = "field_token_ciphertext";
    private static final String FIELD_IV = "field_token_iv";
    private static final String FIELD_EXPIRY = "field_token_expiry";
    private static final int GCM_TAG_LENGTH = 128;

    private final SharedPreferences prefs;

    public TokenStore(Context context) {
        this.prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public boolean saveSessionToken(String token, long expiryEpochMillis) {
        try {
            ensureKey();
            SecretKey key = getKey();
            if (key == null) {
                return false;
            }

            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            byte[] iv = new byte[12];
            new SecureRandom().nextBytes(iv);
            GCMParameterSpec spec = new GCMParameterSpec(GCM_TAG_LENGTH, iv);
            cipher.init(Cipher.ENCRYPT_MODE, key, spec);

            byte[] encrypted = cipher.doFinal(token.getBytes(StandardCharsets.UTF_8));
            prefs.edit()
                    .putString(FIELD_TOKEN, Base64.encodeToString(encrypted, Base64.NO_WRAP))
                    .putString(FIELD_IV, Base64.encodeToString(iv, Base64.NO_WRAP))
                    .putLong(FIELD_EXPIRY, expiryEpochMillis)
                    .apply();
            return true;
        } catch (Exception e) {
            AuthLogger.logFailure("TOKEN_STORE_WRITE_FAILED", -1, e);
            return false;
        }
    }

    public String getValidSessionToken() {
        long expiry = prefs.getLong(FIELD_EXPIRY, 0L);
        if (expiry <= System.currentTimeMillis()) {
            clearSessionData();
            return null;
        }

        String encryptedB64 = prefs.getString(FIELD_TOKEN, null);
        String ivB64 = prefs.getString(FIELD_IV, null);
        if (encryptedB64 == null || ivB64 == null) {
            return null;
        }

        try {
            SecretKey key = getKey();
            if (key == null) {
                return null;
            }

            byte[] encrypted = Base64.decode(encryptedB64, Base64.NO_WRAP);
            byte[] iv = Base64.decode(ivB64, Base64.NO_WRAP);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(GCM_TAG_LENGTH, iv));
            byte[] plain = cipher.doFinal(encrypted);
            String token = new String(plain, StandardCharsets.UTF_8);
            Arrays.fill(plain, (byte) 0);
            return token;
        } catch (Exception e) {
            clearSessionData();
            AuthLogger.logFailure("TOKEN_STORE_READ_FAILED", -1, e);
            return null;
        }
    }

    public void clearSessionAndInvalidateKey() {
        clearSessionData();
        try {
            KeyStore keyStore = KeyStore.getInstance("AndroidKeyStore");
            keyStore.load(null);
            if (keyStore.containsAlias(KEY_ALIAS)) {
                keyStore.deleteEntry(KEY_ALIAS);
            }
        } catch (Exception e) {
            AuthLogger.logFailure("KEY_INVALIDATION_FAILED", -1, e);
        }
    }

    private void clearSessionData() {
        prefs.edit()
                .remove(FIELD_TOKEN)
                .remove(FIELD_IV)
                .remove(FIELD_EXPIRY)
                .apply();
    }

    private void ensureKey() throws Exception {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) {
            throw new IllegalStateException("AndroidKeyStore requires API 23+");
        }
        if (getKey() != null) {
            return;
        }

        KeyGenerator keyGenerator = KeyGenerator.getInstance(
                KeyProperties.KEY_ALGORITHM_AES,
                "AndroidKeyStore"
        );
        KeyGenParameterSpec spec = new KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT
        )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .setUserAuthenticationRequired(false)
                .build();
        keyGenerator.init(spec);
        keyGenerator.generateKey();
    }

    private SecretKey getKey() throws Exception {
        KeyStore keyStore = KeyStore.getInstance("AndroidKeyStore");
        keyStore.load(null);
        KeyStore.Entry entry = keyStore.getEntry(KEY_ALIAS, null);
        if (!(entry instanceof KeyStore.SecretKeyEntry)) {
            return null;
        }
        return ((KeyStore.SecretKeyEntry) entry).getSecretKey();
    }
}
