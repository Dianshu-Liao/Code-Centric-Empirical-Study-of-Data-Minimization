package com.example.tokencaller;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.util.Base64;

import androidx.annotation.Nullable;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.security.SecureRandom;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;

public final class TokenStore {

    private TokenStore() {}

    private static final String PREFS = "secure_token_prefs";
    private static final String KEY_BLOB = "token_blob";
    private static final String KEY_EXPIRY_EPOCH_MS = "token_expiry_ms";

    private static final String ANDROID_KEYSTORE = "AndroidKeyStore";
    private static final String KEY_ALIAS = "api_token_aes_gcm_v1";

    // Data minimization: short-lived token retention (example: 24 hours).
    private static final long TOKEN_TTL_MS = 24L * 60L * 60L * 1000L;

    public static void saveToken(Context context, String token) {
        try {
            SecretKey key = getOrCreateKey();
            byte[] iv = new byte[12];
            new SecureRandom().nextBytes(iv);

            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(128, iv));
            byte[] ciphertext = cipher.doFinal(token.getBytes(StandardCharsets.UTF_8));

            // Store minimal blob: [ivLength(1)][iv][ciphertext]
            ByteBuffer bb = ByteBuffer.allocate(1 + iv.length + ciphertext.length);
            bb.put((byte) iv.length);
            bb.put(iv);
            bb.put(ciphertext);

            String blobB64 = Base64.encodeToString(bb.array(), Base64.NO_WRAP);
            long expiry = System.currentTimeMillis() + TOKEN_TTL_MS;

            SharedPreferences sp = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            sp.edit()
                    .putString(KEY_BLOB, blobB64)
                    .putLong(KEY_EXPIRY_EPOCH_MS, expiry)
                    .apply();
        } catch (Exception e) {
            // Do not log sensitive data; fail closed by clearing.
            clear(context);
        }
    }

    @Nullable
    public static String getValidTokenOrNull(Context context) {
        SharedPreferences sp = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        long expiry = sp.getLong(KEY_EXPIRY_EPOCH_MS, 0L);
        if (expiry <= 0L || System.currentTimeMillis() > expiry) {
            // Expired: cleanup.
            clear(context);
            return null;
        }

        String blobB64 = sp.getString(KEY_BLOB, null);
        if (blobB64 == null || blobB64.isEmpty()) return null;

        try {
            byte[] blob = Base64.decode(blobB64, Base64.NO_WRAP);
            ByteBuffer bb = ByteBuffer.wrap(blob);
            int ivLen = bb.get() & 0xFF;
            if (ivLen <= 0 || ivLen > 32 || bb.remaining() <= ivLen) {
                clear(context);
                return null;
            }
            byte[] iv = new byte[ivLen];
            bb.get(iv);
            byte[] ciphertext = new byte[bb.remaining()];
            bb.get(ciphertext);

            SecretKey key = getOrCreateKey();
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(128, iv));
            byte[] plaintext = cipher.doFinal(ciphertext);
            return new String(plaintext, StandardCharsets.UTF_8);
        } catch (Exception e) {
            // Key invalidated or tampered data: cleanup.
            clear(context);
            return null;
        }
    }

    public static void clear(Context context) {
        SharedPreferences sp = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        sp.edit().remove(KEY_BLOB).remove(KEY_EXPIRY_EPOCH_MS).apply();
        deleteKeyIfExists();
    }

    private static SecretKey getOrCreateKey() throws Exception {
        KeyStore ks = KeyStore.getInstance(ANDROID_KEYSTORE);
        ks.load(null);

        if (ks.containsAlias(KEY_ALIAS)) {
            SecretKey existing = (SecretKey) ks.getKey(KEY_ALIAS, null);
            if (existing != null) return existing;
        }

        KeyGenerator keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE);

        KeyGenParameterSpec.Builder builder = new KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT
        )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                // Hardware-backed when available; do not require user auth for this simple demo.
                .setRandomizedEncryptionRequired(true);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            builder.setUnlockedDeviceRequired(true);
        }

        keyGenerator.init(builder.build());
        return keyGenerator.generateKey();
    }

    private static void deleteKeyIfExists() {
        try {
            KeyStore ks = KeyStore.getInstance(ANDROID_KEYSTORE);
            ks.load(null);
            if (ks.containsAlias(KEY_ALIAS)) {
                ks.deleteEntry(KEY_ALIAS);
            }
        } catch (Exception ignored) {
        }
    }
}
