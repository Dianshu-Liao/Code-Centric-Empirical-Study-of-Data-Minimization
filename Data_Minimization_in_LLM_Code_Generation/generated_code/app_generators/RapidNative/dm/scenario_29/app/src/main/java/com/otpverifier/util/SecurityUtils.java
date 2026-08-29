package com.otpverifier.util;

import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.otpverifier.BuildConfig;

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
import java.util.Arrays;

import javax.crypto.BadPaddingException;
import javax.crypto.Cipher;
import javax.crypto.IllegalBlockSizeException;
import javax.crypto.KeyGenerator;
import javax.crypto.NoSuchPaddingException;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/**
 * Minimal crypto utility for protecting verification codes at rest.
 *
 * Design decisions for compliance:
 *   - Keys live exclusively in {@code AndroidKeyStore} – never in app-accessible storage.
 *   - Authenticated encryption (AES-256-GCM) – confidentiality + integrity.
 *   - No hardcoded keys, no passwords, no key material in heap any longer than necessary.
 *   - No deprecated algorithms (DES, 3DES, ECB, CBC).
 *   - Every key is scoped to a single purpose ("otp_storage").
 *   - Key is destroyed / invalidated on logout via {@link #deleteKey()}.
 */
public final class SecurityUtils {

    private static final String TAG = "SecurityUtils";

    private static final String KEYSTORE_PROVIDER = "AndroidKeyStore";
    private static final String KEY_ALIAS         = "otp_storage_key";
    private static final String TRANSFORMATION    = "AES/GCM/NoPadding";
    private static final int    GCM_TAG_LENGTH    = 128; // bits

    private SecurityUtils() { /* utility – no instances */ }

    // -------------------------------------------------------------------------
    //  Key lifecycle
    // -------------------------------------------------------------------------

    /**
     * Generate a new AES-256 key inside AndroidKeyStore.
     *
     * Call once during first-launch or after {@link #deleteKey()}.
     */
    public static void generateKey() {
        try {
            KeyGenParameterSpec spec = new KeyGenParameterSpec.Builder(
                    KEY_ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                    .setKeySize(256)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setRandomizedEncryptionRequired(true)  // forces unique IV per operation
                    .build();

            KeyGenerator keyGen = KeyGenerator.getInstance(
                    KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER);
            keyGen.init(spec);
            keyGen.generateKey();

            if (BuildConfig.DEBUG) {
                Log.d(TAG, "AES-256 key generated in AndroidKeyStore");
            }
        } catch (NoSuchAlgorithmException | NoSuchProviderException
                 | InvalidAlgorithmParameterException e) {
            throw new RuntimeException("Failed to generate key", e);
        }
    }

    /**
     * Remove the encryption key from the keystore – invoked on logout / credential reset.
     */
    public static void deleteKey() {
        try {
            KeyStore keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER);
            keyStore.load(null);
            keyStore.deleteEntry(KEY_ALIAS);
            if (BuildConfig.DEBUG) {
                Log.d(TAG, "Key '" + KEY_ALIAS + "' deleted from AndroidKeyStore");
            }
        } catch (KeyStoreException | IOException | NoSuchAlgorithmException
                 | CertificateException e) {
            if (Log.isLoggable(TAG, Log.WARN)) {
                Log.w(TAG, "Failed to delete key (may not exist)", e);
            }
        }
    }

    // -------------------------------------------------------------------------
    //  Encrypt / Decrypt
    // -------------------------------------------------------------------------

    /**
     * Encrypt plaintext with AES-256-GCM.
     *
     * Returns {@code IV (12 bytes) || ciphertext || GCM tag} as a single byte array.
     */
    @Nullable
    public static byte[] encrypt(@NonNull byte[] plaintext) {
        try {
            SecretKey key = getKey();
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, key);

            byte[] iv       = cipher.getIV();          // 12 bytes for GCM
            byte[] ciphertext = cipher.doFinal(plaintext);

            // Prepend IV for later decryption.
            byte[] result = new byte[iv.length + ciphertext.length];
            System.arraycopy(iv, 0, result, 0, iv.length);
            System.arraycopy(ciphertext, 0, result, iv.length, ciphertext.length);

            // Zero-out plaintext copy in-place (best-effort defense-in-depth).
            Arrays.fill(plaintext, (byte) 0);

            return result;
        } catch (NoSuchAlgorithmException | NoSuchPaddingException | InvalidKeyException
                 | IllegalBlockSizeException | BadPaddingException e) {
            if (Log.isLoggable(TAG, Log.ERROR)) {
                Log.e(TAG, "Encryption failed", e);
            }
            return null;
        }
    }

    /**
     * Decrypt a blob produced by {@link #encrypt(byte[])}.
     */
    @Nullable
    public static byte[] decrypt(@NonNull byte[] cipherBlob) {
        try {
            if (cipherBlob.length < 12) {
                if (BuildConfig.DEBUG) {
                    Log.d(TAG, "Cipher blob too short – cannot contain IV");
                }
                return null;
            }

            // Split IV | ciphertext
            byte[] iv         = Arrays.copyOfRange(cipherBlob, 0, 12);
            byte[] ciphertext = Arrays.copyOfRange(cipherBlob, 12, cipherBlob.length);

            SecretKey key = getKey();
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            GCMParameterSpec spec = new GCMParameterSpec(GCM_TAG_LENGTH, iv);
            cipher.init(Cipher.DECRYPT_MODE, key, spec);

            return cipher.doFinal(ciphertext);
        } catch (NoSuchAlgorithmException | NoSuchPaddingException | InvalidKeyException
                 | InvalidAlgorithmParameterException | IllegalBlockSizeException
                 | BadPaddingException e) {
            if (Log.isLoggable(TAG, Log.ERROR)) {
                Log.e(TAG, "Decryption failed", e);
            }
            return null;
        }
    }

    /**
     * Convenience: encrypt a String.
     */
    @Nullable
    public static byte[] encryptString(@NonNull String plaintext) {
        return encrypt(plaintext.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * Convenience: decrypt to a String.
     */
    @Nullable
    public static String decryptString(@NonNull byte[] cipherBlob) {
        byte[] plain = decrypt(cipherBlob);
        if (plain == null) return null;
        String result = new String(plain, StandardCharsets.UTF_8);
        Arrays.fill(plain, (byte) 0);
        return result;
    }

    // -------------------------------------------------------------------------
    //  Internal
    // -------------------------------------------------------------------------

    @NonNull
    private static SecretKey getKey() {
        try {
            KeyStore keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER);
            keyStore.load(null);
            KeyStore.SecretKeyEntry entry =
                    (KeyStore.SecretKeyEntry) keyStore.getEntry(KEY_ALIAS, null);
            if (entry == null) {
                throw new IllegalStateException(
                        "Key '" + KEY_ALIAS + "' not found – call generateKey() first");
            }
            return entry.getSecretKey();
        } catch (KeyStoreException | IOException | NoSuchAlgorithmException
                 | CertificateException | UnrecoverableKeyException e) {
            throw new RuntimeException("Failed to retrieve key from KeyStore", e);
        }
    }
}
