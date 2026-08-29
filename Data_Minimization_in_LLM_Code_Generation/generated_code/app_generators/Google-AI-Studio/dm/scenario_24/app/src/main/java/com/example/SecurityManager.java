package com.example;

import android.os.Build;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.io.IOException;
import java.security.InvalidAlgorithmParameterException;
import java.security.InvalidKeyException;
import java.security.KeyStore;
import java.security.KeyStoreException;
import java.security.NoSuchAlgorithmException;
import java.security.NoSuchProviderException;
import java.security.UnrecoverableKeyException;
import java.security.cert.CertificateException;

import javax.crypto.BadPaddingException;
import javax.crypto.Cipher;
import javax.crypto.IllegalBlockSizeException;
import javax.crypto.KeyGenerator;
import javax.crypto.NoSuchPaddingException;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/**
 * Manages hardware-backed cryptographic keys in AndroidKeyStore.
 * Enforces AES-256-GCM authenticated encryption and user biometric authentication requirement.
 */
public class SecurityManager {

    private static final String TAG = "SecurityManager";
    private static final String KEYSTORE_PROVIDER = "AndroidKeyStore";
    private static final String KEY_ALIAS = "BiometricAuthKeyAlias";
    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int GCM_TAG_LENGTH = 128;

    private KeyStore keyStore;

    public SecurityManager() {
        try {
            keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER);
            keyStore.load(null);
        } catch (KeyStoreException | CertificateException | NoSuchAlgorithmException | IOException e) {
            logError("Failed to initialize AndroidKeyStore", e);
        }
    }

    /**
     * Generates or retrieves an AES key bound to user biometric authentication.
     */
    @Nullable
    public SecretKey getOrCreateSecretKey() {
        try {
            if (keyStore.containsAlias(KEY_ALIAS)) {
                return (SecretKey) keyStore.getKey(KEY_ALIAS, null);
            } else {
                return generateSecretKey();
            }
        } catch (KeyStoreException | NoSuchAlgorithmException | UnrecoverableKeyException e) {
            logError("Error retrieving key from KeyStore", e);
            return null;
        }
    }

    private SecretKey generateSecretKey() {
        try {
            KeyGenerator keyGenerator = KeyGenerator.getInstance(
                    KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER);

            KeyGenParameterSpec.Builder builder = new KeyGenParameterSpec.Builder(
                    KEY_ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    // Requires user biometric authentication to unlock key material
                    .setUserAuthenticationRequired(true)
                    .setInvalidatedByBiometricEnrollment(true);

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                builder.setUserAuthenticationParameters(0, KeyProperties.AUTH_BIOMETRIC_STRONG);
            }

            keyGenerator.init(builder.build());
            return keyGenerator.generateKey();
        } catch (NoSuchAlgorithmException | NoSuchProviderException | InvalidAlgorithmParameterException e) {
            logError("Failed to generate hardware-backed AES key", e);
            return null;
        }
    }

    /**
     * Initializes Cipher for Encryption to wrap in BiometricPrompt.CryptoObject.
     */
    @Nullable
    public Cipher initCipherForEncryption() {
        SecretKey secretKey = getOrCreateSecretKey();
        if (secretKey == null) {
            return null;
        }
        try {
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, secretKey);
            return cipher;
        } catch (NoSuchAlgorithmException | NoSuchPaddingException | InvalidKeyException e) {
            logError("Error initializing Cipher for encryption", e);
            return null;
        }
    }

    /**
     * Initializes Cipher for Decryption using provided Initialization Vector (IV).
     */
    @Nullable
    public Cipher initCipherForDecryption(@NonNull byte[] iv) {
        SecretKey secretKey = getOrCreateSecretKey();
        if (secretKey == null) {
            return null;
        }
        try {
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            GCMParameterSpec spec = new GCMParameterSpec(GCM_TAG_LENGTH, iv);
            cipher.init(Cipher.DECRYPT_MODE, secretKey, spec);
            return cipher;
        } catch (NoSuchAlgorithmException | NoSuchPaddingException | InvalidKeyException | InvalidAlgorithmParameterException e) {
            logError("Error initializing Cipher for decryption", e);
            return null;
        }
    }

    /**
     * Encrypts plaintext using an authenticated Cipher.
     */
    @Nullable
    public byte[] encrypt(@NonNull String plaintext, @NonNull Cipher cipher) {
        try {
            return cipher.doFinal(plaintext.getBytes());
        } catch (BadPaddingException | IllegalBlockSizeException e) {
            logError("Encryption failed", e);
            return null;
        }
    }

    /**
     * Decrypts ciphertext using an authenticated Cipher.
     */
    @Nullable
    public String decrypt(@NonNull byte[] ciphertext, @NonNull Cipher cipher) {
        try {
            byte[] decryptedBytes = cipher.doFinal(ciphertext);
            return new String(decryptedBytes);
        } catch (BadPaddingException | IllegalBlockSizeException e) {
            logError("Decryption failed", e);
            return null;
        }
    }

    /**
     * Deletes the key from AndroidKeyStore on logout or credential reset.
     */
    public void clearKey() {
        try {
            if (keyStore.containsAlias(KEY_ALIAS)) {
                keyStore.deleteEntry(KEY_ALIAS);
                logDebug("Key successfully invalidated and deleted from AndroidKeyStore");
            }
        } catch (KeyStoreException e) {
            logError("Failed to clear key from AndroidKeyStore", e);
        }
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
