package com.example.bugreporter;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.json.JSONException;
import org.json.JSONObject;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyStore;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

public class SecureLocalStore {

    private static final String KEYSTORE_ALIAS = "bug_report_cache_key";
    private static final String PREF_NAME = "secure_store";
    private static final String FIELD_PAYLOAD = "pending_payload";
    private static final String FIELD_EXPIRES_AT = "pending_expires_at";

    private final SharedPreferences preferences;

    public SecureLocalStore(@NonNull Context context) {
        this.preferences = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public void savePendingReport(@NonNull BugReportRequest request, long ttlMs) throws GeneralSecurityException, JSONException {
        long expiresAt = System.currentTimeMillis() + Math.max(60_000L, ttlMs);
        String plain = request.toJsonString();
        String encrypted = encrypt(plain);

        preferences.edit()
                .putString(FIELD_PAYLOAD, encrypted)
                .putLong(FIELD_EXPIRES_AT, expiresAt)
                .apply();
    }

    @Nullable
    public BugReportRequest loadPendingReport() throws GeneralSecurityException, JSONException {
        long expiresAt = preferences.getLong(FIELD_EXPIRES_AT, 0L);
        if (expiresAt == 0L || System.currentTimeMillis() > expiresAt) {
            clearPendingReport();
            return null;
        }

        String encrypted = preferences.getString(FIELD_PAYLOAD, null);
        if (encrypted == null || encrypted.isEmpty()) {
            return null;
        }

        String plain = decrypt(encrypted);
        return BugReportRequest.fromJsonString(plain);
    }

    public void clearPendingReport() {
        preferences.edit()
                .remove(FIELD_PAYLOAD)
                .remove(FIELD_EXPIRES_AT)
                .apply();
    }

    @NonNull
    private String encrypt(@NonNull String plaintext) throws GeneralSecurityException {
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey());

        byte[] iv = cipher.getIV();
        byte[] encrypted = cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));

        JSONObject root = new JSONObject();
        try {
            root.put("iv", Base64.encodeToString(iv, Base64.NO_WRAP));
            root.put("data", Base64.encodeToString(encrypted, Base64.NO_WRAP));
        } catch (JSONException e) {
            throw new GeneralSecurityException("json_failed", e);
        }
        return root.toString();
    }

    @NonNull
    private String decrypt(@NonNull String encryptedPayload) throws GeneralSecurityException {
        try {
            JSONObject root = new JSONObject(encryptedPayload);
            byte[] iv = Base64.decode(root.getString("iv"), Base64.NO_WRAP);
            byte[] data = Base64.decode(root.getString("data"), Base64.NO_WRAP);

            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            GCMParameterSpec spec = new GCMParameterSpec(128, iv);
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateSecretKey(), spec);

            byte[] plain = cipher.doFinal(data);
            return new String(plain, StandardCharsets.UTF_8);
        } catch (JSONException e) {
            throw new GeneralSecurityException("json_parse_failed", e);
        }
    }

    @NonNull
    private SecretKey getOrCreateSecretKey() throws GeneralSecurityException {
        KeyStore keyStore = KeyStore.getInstance("AndroidKeyStore");
        try {
            keyStore.load(null);
        } catch (Exception e) {
            throw new GeneralSecurityException("keystore_load_failed", e);
        }

        KeyStore.Entry entry;
        try {
            entry = keyStore.getEntry(KEYSTORE_ALIAS, null);
        } catch (Exception e) {
            throw new GeneralSecurityException("keystore_entry_failed", e);
        }

        if (entry instanceof KeyStore.SecretKeyEntry) {
            return ((KeyStore.SecretKeyEntry) entry).getSecretKey();
        }

        KeyGenerator keyGenerator = KeyGenerator.getInstance(
                KeyProperties.KEY_ALGORITHM_AES,
                "AndroidKeyStore"
        );
        KeyGenParameterSpec spec = new KeyGenParameterSpec.Builder(
                KEYSTORE_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT
        )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .setUserAuthenticationRequired(false)
                .build();

        keyGenerator.init(spec);
        return keyGenerator.generateKey();
    }
}
