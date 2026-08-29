package com.example.profilesync.security;

import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Log;

import com.example.profilesync.BuildConfig;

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
 * Hardware-backed keystore manager.
 * - Keys stored in AndroidKeyStore — never in application-accessible storage.
 * - Uses AES-256-GCM (authenticated encryption).
 * - Each key has a narrowly scoped purpose — no key reuse across features.
 * - Keys are removed on logout / credential reset.
 */
public class KeystoreManager {

    private static final String TAG = "KeystoreManager";
    private static final String ANDROID_KEYSTORE = "AndroidKeyStore";
    private static final String KEY_ALIAS_PROFILE_SYNC = "profile_sync_encryption_key";
    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int GCM_TAG_LENGTH = 128;
    private static final int GCM_IV_LENGTH = 12;

    private static volatile KeystoreManager INSTANCE;

    private KeystoreManager() {
        generateKeyIfNeeded();
    }

    public static KeystoreManager getInstance() {
        if (INSTANCE == null) {
            synchronized (KeystoreManager.class) {
                if (INSTANCE == null) {
                    INSTANCE = new KeystoreManager();
                }
            }
        }
        return INSTANCE;
    }

    /**
     * Generate AES-256 key in AndroidKeyStore.
     * Narrowly scoped: only for profile sync data encryption.
     */
    private void generateKeyIfNeeded() {
        try {
            KeyStore keyStore = KeyStore.getInstance(ANDROID_KEYSTORE);
            keyStore.load(null);

            if (!keyStore.containsAlias(KEY_ALIAS_PROFILE_SYNC)) {
                KeyGenParameterSpec spec = new KeyGenParameterSpec.Builder(
                        KEY_ALIAS_PROFILE_SYNC,
                        KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT
                )
                        .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                        .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                        .setKeySize(256)
                        // Require user authentication for key use (biometric or device credential)
                        .setUserAuthenticationRequired(false) // Set true if biometric binding needed
                        .build();

                KeyGenerator keyGenerator = KeyGenerator.getInstance(
                        KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE);
                keyGenerator.init(spec);
                keyGenerator.generateKey();

                if (BuildConfig.ENABLE_LOGS && Log.isLoggable(TAG, Log.DEBUG)) {
                    Log.d(TAG, "AES-256-GCM key generated in AndroidKeyStore");
                }
            }
        } catch (KeyStoreException | NoSuchAlgorithmException | NoSuchProviderException
                | InvalidAlgorithmParameterException | CertificateException | IOException e) {
            if (BuildConfig.ENABLE_LOGS) {
                Log.e(TAG, "Key generation failed", e);
            }
        }
    }

    /**
     * Encrypt data using AES-256-GCM.
     * Returns IV prepended to ciphertext: [IV (12 bytes)][ciphertext].
     */
    public byte[] encrypt(byte[] plaintext) {
        try {
            KeyStore keyStore = KeyStore.getInstance(ANDROID_KEYSTORE);
            keyStore.load(null);
            SecretKey key = (SecretKey) keyStore.getKey(KEY_ALIAS_PROFILE_SYNC, null);

            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, key);

            byte[] iv = cipher.getIV();
            byte[] ciphertext = cipher.doFinal(plaintext);

            // Prepend IV to ciphertext
            byte[] result = new byte[iv.length + ciphertext.length];
            System.arraycopy(iv, 0, result, 0, iv.length);
            System.arraycopy(ciphertext, 0, result, iv.length, ciphertext.length);
            return result;

        } catch (KeyStoreException | NoSuchAlgorithmException | UnrecoverableKeyException
                | NoSuchPaddingException | InvalidKeyException | BadPaddingException
                | IllegalBlockSizeException | CertificateException | IOException e) {
            if (BuildConfig.ENABLE_LOGS) {
                Log.e(TAG, "Encryption failed", e);
            }
            return null;
        }
    }

    /**
     * Decrypt data encrypted with encrypt().
     * Expects [IV (12 bytes)][ciphertext].
     */
    public byte[] decrypt(byte[] encryptedData) {
        try {
            KeyStore keyStore = KeyStore.getInstance(ANDROID_KEYSTORE);
            keyStore.load(null);
            SecretKey key = (SecretKey) keyStore.getKey(KEY_ALIAS_PROFILE_SYNC, null);

            Cipher cipher = Cipher.getInstance(TRANSFORMATION);

            byte[] iv = new byte[GCM_IV_LENGTH];
            byte[] ciphertext = new byte[encryptedData.length - GCM_IV_LENGTH];
            System.arraycopy(encryptedData, 0, iv, 0, GCM_IV_LENGTH);
            System.arraycopy(encryptedData, GCM_IV_LENGTH, ciphertext, 0, ciphertext.length);

            GCMParameterSpec spec = new GCMParameterSpec(GCM_TAG_LENGTH, iv);
            cipher.init(Cipher.DECRYPT_MODE, key, spec);

            return cipher.doFinal(ciphertext);

        } catch (KeyStoreException | NoSuchAlgorithmException | UnrecoverableKeyException
                | NoSuchPaddingException | InvalidKeyException | BadPaddingException
                | IllegalBlockSizeException | InvalidAlgorithmParameterException
                | CertificateException | IOException e) {
            if (BuildConfig.ENABLE_LOGS) {
                Log.e(TAG, "Decryption failed", e);
            }
            return null;
        }
    }

    /**
     * Remove the key from AndroidKeyStore — called on logout/credential reset.
     */
    public void invalidateKey() {
        try {
            KeyStore keyStore = KeyStore.getInstance(ANDROID_KEYSTORE);
            keyStore.load(null);
            if (keyStore.containsAlias(KEY_ALIAS_PROFILE_SYNC)) {
                keyStore.deleteEntry(KEY_ALIAS_PROFILE_SYNC);
                if (BuildConfig.ENABLE_LOGS && Log.isLoggable(TAG, Log.DEBUG)) {
                    Log.d(TAG, "Key invalidated: " + KEY_ALIAS_PROFILE_SYNC);
                }
            }
        } catch (KeyStoreException | NoSuchAlgorithmException | CertificateException | IOException e) {
            if (BuildConfig.ENABLE_LOGS) {
                Log.e(TAG, "Key invalidation failed", e);
            }
        }
    }
}
