package com.example.financedashboard.security;

import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyStore;
import java.security.SecureRandom;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

public class CryptoManager {

    private static final String ANDROID_KEY_STORE = "AndroidKeyStore";
    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int GCM_TAG_BITS = 128;

    public static final String ACCOUNT_KEY_ALIAS = "fd_account_data_key";
    public static final String SESSION_KEY_ALIAS = "fd_session_data_key";

    public String encryptForAccount(String plainText) throws GeneralSecurityException {
        return encrypt(ACCOUNT_KEY_ALIAS, plainText);
    }

    public String decryptForAccount(String encrypted) throws GeneralSecurityException {
        return decrypt(ACCOUNT_KEY_ALIAS, encrypted);
    }

    public String encryptForSession(String plainText) throws GeneralSecurityException {
        return encrypt(SESSION_KEY_ALIAS, plainText);
    }

    public String decryptForSession(String encrypted) throws GeneralSecurityException {
        return decrypt(SESSION_KEY_ALIAS, encrypted);
    }

    public Cipher buildBiometricCipherForSession() throws GeneralSecurityException {
        SecretKey key = getOrCreateSecretKey(SESSION_KEY_ALIAS, true);
        Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        cipher.init(Cipher.ENCRYPT_MODE, key, new SecureRandom());
        return cipher;
    }

    public void invalidateAllKeys() throws GeneralSecurityException {
        KeyStore keyStore = KeyStore.getInstance(ANDROID_KEY_STORE);
        try {
            keyStore.load(null);
            if (keyStore.containsAlias(ACCOUNT_KEY_ALIAS)) {
                keyStore.deleteEntry(ACCOUNT_KEY_ALIAS);
            }
            if (keyStore.containsAlias(SESSION_KEY_ALIAS)) {
                keyStore.deleteEntry(SESSION_KEY_ALIAS);
            }
        } catch (Exception e) {
            throw new GeneralSecurityException("Unable to invalidate keystore aliases", e);
        }
    }

    private String encrypt(String alias, String plainText) throws GeneralSecurityException {
        SecretKey key = getOrCreateSecretKey(alias, false);
        Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        cipher.init(Cipher.ENCRYPT_MODE, key, new SecureRandom());

        byte[] iv = cipher.getIV();
        byte[] encrypted = cipher.doFinal(plainText.getBytes(StandardCharsets.UTF_8));

        String ivB64 = Base64.encodeToString(iv, Base64.NO_WRAP);
        String dataB64 = Base64.encodeToString(encrypted, Base64.NO_WRAP);
        return ivB64 + ":" + dataB64;
    }

    private String decrypt(String alias, String payload) throws GeneralSecurityException {
        String[] parts = payload.split(":", 2);
        if (parts.length != 2) {
            throw new GeneralSecurityException("Invalid encrypted payload format");
        }

        byte[] iv = Base64.decode(parts[0], Base64.NO_WRAP);
        byte[] cipherBytes = Base64.decode(parts[1], Base64.NO_WRAP);

        SecretKey key = getOrCreateSecretKey(alias, false);
        Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        GCMParameterSpec spec = new GCMParameterSpec(GCM_TAG_BITS, iv);
        cipher.init(Cipher.DECRYPT_MODE, key, spec);

        byte[] plain = cipher.doFinal(cipherBytes);
        return new String(plain, StandardCharsets.UTF_8);
    }

    private SecretKey getOrCreateSecretKey(String alias, boolean requireAuth) throws GeneralSecurityException {
        try {
            KeyStore keyStore = KeyStore.getInstance(ANDROID_KEY_STORE);
            keyStore.load(null);
            KeyStore.Entry entry = keyStore.getEntry(alias, null);
            if (entry instanceof KeyStore.SecretKeyEntry) {
                return ((KeyStore.SecretKeyEntry) entry).getSecretKey();
            }

            KeyGenerator keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEY_STORE);
            KeyGenParameterSpec.Builder builder = new KeyGenParameterSpec.Builder(
                    alias,
                    KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT
            )
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    .setRandomizedEncryptionRequired(true);

            if (requireAuth) {
                builder.setUserAuthenticationRequired(true)
                        .setInvalidatedByBiometricEnrollment(true)
                        .setUserAuthenticationParameters(30, KeyProperties.AUTH_BIOMETRIC_STRONG | KeyProperties.AUTH_DEVICE_CREDENTIAL);
            }

            keyGenerator.init(builder.build());
            return keyGenerator.generateKey();
        } catch (Exception e) {
            throw new GeneralSecurityException("Unable to access AndroidKeyStore", e);
        }
    }
}
