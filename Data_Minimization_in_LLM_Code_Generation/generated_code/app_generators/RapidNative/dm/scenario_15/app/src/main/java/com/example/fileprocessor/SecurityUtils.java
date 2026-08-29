package com.example.fileprocessor;

import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.InvalidAlgorithmParameterException;
import java.security.InvalidKeyException;
import java.security.KeyStore;
import java.security.KeyStoreException;
import java.security.NoSuchAlgorithmException;
import java.security.NoSuchProviderException;
import java.security.UnrecoverableKeyException;
import java.security.cert.CertificateException;
import java.security.spec.AlgorithmParameterSpec;
import java.util.Arrays;

import javax.crypto.BadPaddingException;
import javax.crypto.Cipher;
import javax.crypto.IllegalBlockSizeException;
import javax.crypto.KeyGenerator;
import javax.crypto.NoSuchPaddingException;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.IvParameterSpec;

/**
 * Hardware-backed cryptography utility.
 * <ul>
 *   <li>Keys live exclusively in {@code AndroidKeyStore} — never in app storage.</li>
 *   <li>Uses AES-256/GCM (authenticated encryption) only; CBC/ECB are never selected.</li>
 *   <li>Each key is scoped to a single purpose via a distinct alias.</li>
 *   <li>Keys can be bound to biometric / device-credential authentication.</li>
 *   <li>Deprecated algorithms (DES, 3DES) and insecure modes (ECB) are absent.</li>
 * </ul>
 */
public final class SecurityUtils {

    private static final String ANDROID_KEY_STORE = "AndroidKeyStore";
    private static final String TAG = "SecurityUtils";

    // Key aliases — one per purpose, never reused.
    public static final String KEY_ALIAS_FILE_ENCRYPTION = "file_encryption_key";
    public static final String KEY_ALIAS_TOKEN_STORAGE   = "token_storage_key";

    private static final int GCM_TAG_LENGTH_BITS = 128;
    private static final int GCM_IV_LENGTH_BYTES = 12;

    private SecurityUtils() {
        throw new AssertionError("No instances");
    }

    // ── Key generation ──────────────────────────────────────────────────

    /**
     * Generate a new AES-256 key in AndroidKeyStore for the given alias.
     * The key is NOT bound to user authentication by default; call
     * {@link #generateAuthBoundKey} when biometric/credential binding is required.
     */
    public static void generateKey(@NonNull String alias) throws SecurityException {
        try {
            KeyGenParameterSpec spec = new KeyGenParameterSpec.Builder(
                    alias,
                    KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    .build();

            KeyGenerator generator = KeyGenerator.getInstance(
                    KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEY_STORE);
            generator.init(spec);
            generator.generateKey();
            LogManager.progress(TAG, "Generated key: " + alias);
        } catch (NoSuchAlgorithmException | NoSuchProviderException
                 | InvalidAlgorithmParameterException e) {
            throw new SecurityException("Key generation failed: " + alias, e);
        }
    }

    /**
     * Generate a key whose use requires recent user authentication
     * (biometric or device credential).  Callers MUST use
     * {@code BiometricPrompt.CryptoObject} when decrypting with this key.
     */
    public static void generateAuthBoundKey(@NonNull String alias,
                                            int timeoutSeconds) throws SecurityException {
        try {
            KeyGenParameterSpec spec = new KeyGenParameterSpec.Builder(
                    alias,
                    KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    .setUserAuthenticationRequired(true)
                    .setUserAuthenticationValidityDurationSeconds(timeoutSeconds)
                    .build();

            KeyGenerator generator = KeyGenerator.getInstance(
                    KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEY_STORE);
            generator.init(spec);
            generator.generateKey();
            LogManager.progress(TAG, "Generated auth-bound key: " + alias);
        } catch (NoSuchAlgorithmException | NoSuchProviderException
                 | InvalidAlgorithmParameterException e) {
            throw new SecurityException("Auth-bound key generation failed: " + alias, e);
        }
    }

    // ── Encryption / Decryption ─────────────────────────────────────────

    /**
     * Encrypt {@code plaintext} with the key identified by {@code alias}.
     * Returns {@code IV || ciphertext} where IV is 12 bytes.
     */
    @NonNull
    public static byte[] encrypt(@NonNull String alias, @NonNull byte[] plaintext)
            throws SecurityException {
        SecretKey key = loadKey(alias);
        try {
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, key);
            byte[] iv = cipher.getIV();
            byte[] ciphertext = cipher.doFinal(plaintext);

            ByteArrayOutputStream out = new ByteArrayOutputStream(iv.length + ciphertext.length);
            out.write(iv);
            out.write(ciphertext);
            return out.toByteArray();
        } catch (NoSuchAlgorithmException | NoSuchPaddingException
                 | InvalidKeyException | IllegalBlockSizeException
                 | BadPaddingException | IOException e) {
            throw new SecurityException("Encryption failed for key: " + alias, e);
        }
    }

    /**
     * Decrypt {@code ivCiphertext} (format: 12-byte IV followed by ciphertext).
     */
    @NonNull
    public static byte[] decrypt(@NonNull String alias, @NonNull byte[] ivCiphertext)
            throws SecurityException {
        if (ivCiphertext.length < GCM_IV_LENGTH_BYTES) {
            throw new SecurityException("Ciphertext too short for GCM IV");
        }
        SecretKey key = loadKey(alias);
        try {
            byte[] iv = Arrays.copyOfRange(ivCiphertext, 0, GCM_IV_LENGTH_BYTES);
            byte[] ciphertext = Arrays.copyOfRange(ivCiphertext, GCM_IV_LENGTH_BYTES,
                    ivCiphertext.length);

            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv));
            return cipher.doFinal(ciphertext);
        } catch (NoSuchAlgorithmException | NoSuchPaddingException
                 | InvalidKeyException | InvalidAlgorithmParameterException
                 | IllegalBlockSizeException | BadPaddingException e) {
            throw new SecurityException("Decryption failed for key: " + alias, e);
        }
    }

    /**
     * Return a {@code Cipher} in decrypt mode initialized with {@code alias}
     * and the IV embedded in {@code ivCiphertext}.  Suitable for use with
     * {@code BiometricPrompt.CryptoObject}.
     */
    @NonNull
    public static Cipher getDecryptCipher(@NonNull String alias,
                                          @NonNull byte[] ivCiphertext)
            throws SecurityException {
        if (ivCiphertext.length < GCM_IV_LENGTH_BYTES) {
            throw new SecurityException("Ciphertext too short for GCM IV");
        }
        SecretKey key = loadKey(alias);
        try {
            byte[] iv = Arrays.copyOfRange(ivCiphertext, 0, GCM_IV_LENGTH_BYTES);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, key,
                    new GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv));
            return cipher;
        } catch (NoSuchAlgorithmException | NoSuchPaddingException
                 | InvalidKeyException | InvalidAlgorithmParameterException e) {
            throw new SecurityException("Cipher init failed: " + alias, e);
        }
    }

    // ── Key lifecycle ───────────────────────────────────────────────────

    /**
     * Remove a key from the keystore (e.g. on logout / credential reset).
     */
    public static void deleteKey(@NonNull String alias) {
        try {
            KeyStore store = KeyStore.getInstance(ANDROID_KEY_STORE);
            store.load(null);
            store.deleteEntry(alias);
            LogManager.progress(TAG, "Deleted key: " + alias);
        } catch (KeyStoreException | NoSuchAlgorithmException | CertificateException
                 | IOException e) {
            LogManager.error(TAG, "Failed to delete key: " + alias, e);
        }
    }

    /**
     * Check whether a key exists in the keystore.
     */
    public static boolean keyExists(@NonNull String alias) {
        try {
            KeyStore store = KeyStore.getInstance(ANDROID_KEY_STORE);
            store.load(null);
            return store.containsAlias(alias);
        } catch (KeyStoreException | NoSuchAlgorithmException | CertificateException
                 | IOException e) {
            return false;
        }
    }

    // ── Internal ────────────────────────────────────────────────────────

    @NonNull
    private static SecretKey loadKey(@NonNull String alias) throws SecurityException {
        try {
            KeyStore store = KeyStore.getInstance(ANDROID_KEY_STORE);
            store.load(null);
            KeyStore.SecretKeyEntry entry =
                    (KeyStore.SecretKeyEntry) store.getEntry(alias, null);
            if (entry == null) {
                throw new SecurityException("Key not found: " + alias);
            }
            return entry.getSecretKey();
        } catch (KeyStoreException | NoSuchAlgorithmException | CertificateException
                 | IOException | UnrecoverableKeyException e) {
            throw new SecurityException("Failed to load key: " + alias, e);
        }
    }
}
