package com.example.bookmarks.data;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Base64;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.bookmarks.BuildConfig;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyStore;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/**
 * Stores a short-lived bearer token encrypted at rest using AndroidKeyStore.
 * Data minimization: token only; no PII, no device identifiers.
 */
public final class TokenStore {

    private static final String PREFS = "secure_prefs";
    private static final String KEY_TOKEN_BLOB = "token_blob";
    private static final String KEY_TOKEN_EXPIRY_EPOCH_MS = "token_expiry_ms";

    private static final String ANDROID_KEYSTORE = "AndroidKeyStore";
    private static final String KEY_ALIAS = "bookmark_token_key";
    private static final String AES_MODE = "AES/GCM/NoPadding";
    private static final int GCM_TAG_BITS = 128;
    private static final int IV_BYTES = 12;

    private final SharedPreferences prefs;

    public TokenStore(@NonNull Context context) {
        this.prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public synchronized void saveToken(@NonNull String token, long expiresAtEpochMs) {
        try {
            SecretKey key = getOrCreateKey();
            byte[] iv = CryptoUtil.randomBytes(IV_BYTES);

            Cipher cipher = Cipher.getInstance(AES_MODE);
            cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(GCM_TAG_BITS, iv));
            byte[] ciphertext = cipher.doFinal(token.getBytes(StandardCharsets.UTF_8));

            byte[] blob = CryptoUtil.concat(iv, ciphertext);
            String b64 = Base64.encodeToString(blob, Base64.NO_WRAP);

            prefs.edit()
                    .putString(KEY_TOKEN_BLOB, b64)
                    .putLong(KEY_TOKEN_EXPIRY_EPOCH_MS, expiresAtEpochMs)
                    .apply();
        } catch (Exception e) {
            // Fail closed: do not store plaintext token.
            if (BuildConfig.DEBUG) {
                android.util.Log.w("TokenStore", "Failed to save token", e);
            }
            clear();
        }
    }

    @Nullable
    public synchronized String getValidTokenOrNull() {
        long expiry = prefs.getLong(KEY_TOKEN_EXPIRY_EPOCH_MS, 0L);
        if (expiry <= System.currentTimeMillis()) {
            clear();
            return null;
        }

        String b64 = prefs.getString(KEY_TOKEN_BLOB, null);
        if (b64 == null) return null;

        try {
            byte[] blob = Base64.decode(b64, Base64.NO_WRAP);
            if (blob.length <= IV_BYTES) return null;

            byte[] iv = new byte[IV_BYTES];
            System.arraycopy(blob, 0, iv, 0, IV_BYTES);
            byte[] ciphertext = new byte[blob.length - IV_BYTES];
            System.arraycopy(blob, IV_BYTES, ciphertext, 0, ciphertext.length);

            SecretKey key = getOrCreateKey();
            Cipher cipher = Cipher.getInstance(AES_MODE);
            cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(GCM_TAG_BITS, iv));
            byte[] plaintext = cipher.doFinal(ciphertext);
            return new String(plaintext, StandardCharsets.UTF_8);
        } catch (Exception e) {
            if (BuildConfig.DEBUG) {
                android.util.Log.w("TokenStore", "Failed to decrypt token", e);
            }
            clear();
            return null;
        }
    }

    public synchronized void clear() {
        prefs.edit()
                .remove(KEY_TOKEN_BLOB)
                .remove(KEY_TOKEN_EXPIRY_EPOCH_MS)
                .apply();
    }

    private static SecretKey getOrCreateKey() throws GeneralSecurityException {
        try {
            KeyStore ks = KeyStore.getInstance(ANDROID_KEYSTORE);
            ks.load(null);

            if (ks.containsAlias(KEY_ALIAS)) {
                SecretKey existing = (SecretKey) ks.getKey(KEY_ALIAS, null);
                if (existing != null) return existing;
            }

            KeyGenerator keyGenerator = KeyGenerator.getInstance(
                    android.security.keystore.KeyProperties.KEY_ALGORITHM_AES,
                    ANDROID_KEYSTORE
            );

            android.security.keystore.KeyGenParameterSpec spec =
                    new android.security.keystore.KeyGenParameterSpec.Builder(
                            KEY_ALIAS,
                            android.security.keystore.KeyProperties.PURPOSE_ENCRYPT
                                    | android.security.keystore.KeyProperties.PURPOSE_DECRYPT
                    )
                            .setBlockModes(android.security.keystore.KeyProperties.BLOCK_MODE_GCM)
                            .setEncryptionPaddings(android.security.keystore.KeyProperties.ENCRYPTION_PADDING_NONE)
                            .setKeySize(256)
                            .build();

            keyGenerator.init(spec);
            return keyGenerator.generateKey();
        } catch (GeneralSecurityException gse) {
            throw gse;
        } catch (Exception e) {
            throw new GeneralSecurityException(e);
        }
    }
}
