package com.example;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;
import android.util.Log;

import java.security.KeyStore;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

public class SecureStorageManager {

    private static final String TAG = "SecureStorageManager";
    private static final String KEYSTORE_PROVIDER = "AndroidKeyStore";
    private static final String KEY_ALIAS = "SessionSecretMasterKey";
    private static final String PREF_NAME = "SecureAuthPrefs";
    private static final String AES_GCM_NO_PADDING = "AES/GCM/NoPadding";
    private static final int GCM_TAG_LENGTH_BITS = 128;

    private Context context;

    public SecureStorageManager(Context context) {
        this.context = context.getApplicationContext();
        initKeyStoreKey();
    }

    private void initKeyStoreKey() {
        try {
            KeyStore keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER);
            keyStore.load(null);

            if (!keyStore.containsAlias(KEY_ALIAS)) {
                KeyGenerator keyGenerator = KeyGenerator.getInstance(
                        KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER);

                KeyGenParameterSpec keySpec = new KeyGenParameterSpec.Builder(
                        KEY_ALIAS,
                        KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                        .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                        .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                        .setKeySize(256)
                        .build();

                keyGenerator.init(keySpec);
                keyGenerator.generateKey();
                Log.d(TAG, "New master key generated in Android KeyStore.");
            }
        } catch (Exception e) {
            Log.e(TAG, "Error initializing KeyStore: " + e.getMessage(), e);
        }
    }

    private SecretKey getSecretKey() throws Exception {
        KeyStore keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER);
        keyStore.load(null);
        KeyStore.SecretKeyEntry entry = (KeyStore.SecretKeyEntry) keyStore.getEntry(KEY_ALIAS, null);
        return entry != null ? entry.getSecretKey() : null;
    }

    public boolean saveEncryptedSecret(String key, String plainTextSecret) {
        try {
            SecretKey secretKey = getSecretKey();
            if (secretKey == null) return false;

            Cipher cipher = Cipher.getInstance(AES_GCM_NO_PADDING);
            cipher.init(Cipher.ENCRYPT_MODE, secretKey);

            byte[] iv = cipher.getIV();
            byte[] encryptedBytes = cipher.doFinal(plainTextSecret.getBytes("UTF-8"));

            String encryptedBase64 = Base64.encodeToString(encryptedBytes, Base64.DEFAULT);
            String ivBase64 = Base64.encodeToString(iv, Base64.DEFAULT);

            SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
            prefs.edit()
                    .putString(key + "_enc", encryptedBase64)
                    .putString(key + "_iv", ivBase64)
                    .apply();

            return true;
        } catch (Exception e) {
            Log.e(TAG, "Error encrypting secret: " + e.getMessage(), e);
            return false;
        }
    }

    public String getDecryptedSecret(String key) {
        try {
            SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
            String encryptedBase64 = prefs.getString(key + "_enc", null);
            String ivBase64 = prefs.getString(key + "_iv", null);

            if (encryptedBase64 == null || ivBase64 == null) {
                return null;
            }

            byte[] encryptedBytes = Base64.decode(encryptedBase64, Base64.DEFAULT);
            byte[] iv = Base64.decode(ivBase64, Base64.DEFAULT);

            SecretKey secretKey = getSecretKey();
            if (secretKey == null) return null;

            Cipher cipher = Cipher.getInstance(AES_GCM_NO_PADDING);
            GCMParameterSpec spec = new GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv);
            cipher.init(Cipher.DECRYPT_MODE, secretKey, spec);

            byte[] decryptedBytes = cipher.doFinal(encryptedBytes);
            return new String(decryptedBytes, "UTF-8");
        } catch (Exception e) {
            Log.e(TAG, "Error decrypting secret: " + e.getMessage(), e);
            return null;
        }
    }

    public void removeSecret(String key) {
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        prefs.edit()
                .remove(key + "_enc")
                .remove(key + "_iv")
                .apply();
    }

    public void clearAllSecrets() {
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        prefs.edit().clear().apply();
    }
}
