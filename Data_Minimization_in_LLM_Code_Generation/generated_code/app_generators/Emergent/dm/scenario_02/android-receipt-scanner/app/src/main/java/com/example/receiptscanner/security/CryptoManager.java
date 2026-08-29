package com.example.receiptscanner.security;

import android.os.Build;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyPermanentlyInvalidatedException;
import android.security.keystore.KeyProperties;
import android.security.keystore.StrongBoxUnavailableException;
import android.util.Base64;

import com.example.receiptscanner.util.SecureLog;

import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.util.Arrays;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/**
 * At-rest field encryption for expense records.
 *
 * Compliance (cryptography):
 *  - AES-256 in GCM mode → authenticated encryption (confidentiality +
 *    integrity). No ECB/CBC/DES/3DES.
 *  - A fresh random IV is generated per operation and stored alongside the
 *    ciphertext (randomizedEncryptionRequired = true).
 *  - Key material is generated and kept inside AndroidKeyStore (StrongBox when
 *    available). It is non-exportable — never present in app memory/storage
 *    and never hardcoded.
 *  - The key is bound to user authentication (BIOMETRIC_STRONG or device
 *    credential) with a short validity window, so decryption requires recent
 *    verified user presence.
 *  - The key has a single, narrowly scoped purpose (ENCRYPT/DECRYPT of local
 *    expense fields) and can be invalidated on logout / data reset.
 */
public final class CryptoManager {

    private static final String KEYSTORE = "AndroidKeyStore";
    private static final String KEY_ALIAS = "receipt_field_key_v1";
    private static final String TRANSFORMATION =
            KeyProperties.KEY_ALGORITHM_AES + "/"
                    + KeyProperties.BLOCK_MODE_GCM + "/"
                    + KeyProperties.ENCRYPTION_PADDING_NONE;
    private static final int KEY_SIZE_BITS = 256;
    private static final int GCM_TAG_BITS = 128;
    private static final int IV_LENGTH = 12;
    private static final int AUTH_VALIDITY_SECONDS = 30;

    private CryptoManager() { }

    private static SecretKey getOrCreateKey() throws Exception {
        KeyStore ks = KeyStore.getInstance(KEYSTORE);
        ks.load(null);
        if (ks.containsAlias(KEY_ALIAS)) {
            return (SecretKey) ks.getKey(KEY_ALIAS, null);
        }
        return generateKey();
    }

    private static SecretKey generateKey() throws Exception {
        KeyGenerator kg = KeyGenerator.getInstance(
                KeyProperties.KEY_ALGORITHM_AES, KEYSTORE);

        KeyGenParameterSpec.Builder b = new KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(KEY_SIZE_BITS)
                .setRandomizedEncryptionRequired(true)
                .setUserAuthenticationRequired(true);

        // Bind key usage to recent biometric / device-credential authentication.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            b.setUserAuthenticationParameters(
                    AUTH_VALIDITY_SECONDS,
                    KeyProperties.AUTH_BIOMETRIC_STRONG
                            | KeyProperties.AUTH_DEVICE_CREDENTIAL);
        } else {
            b.setUserAuthenticationValidityDurationSeconds(AUTH_VALIDITY_SECONDS);
        }

        // Prefer a hardware security module (StrongBox) when the device has one.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            try {
                b.setIsStrongBoxBacked(true);
                kg.init(b.build());
                return kg.generateKey();
            } catch (StrongBoxUnavailableException e) {
                b.setIsStrongBoxBacked(false);
            }
        }
        kg.init(b.build());
        return kg.generateKey();
    }

    /** Encrypt a value; output is Base64(iv || ciphertext||tag). */
    public static String encrypt(String plaintext) {
        if (plaintext == null) plaintext = "";
        try {
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey());
            byte[] iv = cipher.getIV();
            byte[] ct = cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));
            byte[] out = new byte[iv.length + ct.length];
            System.arraycopy(iv, 0, out, 0, iv.length);
            System.arraycopy(ct, 0, out, iv.length, ct.length);
            return Base64.encodeToString(out, Base64.NO_WRAP);
        } catch (Exception e) {
            SecureLog.e("Encryption failed", e);
            throw new SecurityException("Unable to encrypt record");
        }
    }

    /** Decrypt a value previously produced by {@link #encrypt(String)}. */
    public static String decrypt(String stored) {
        if (stored == null) return null;
        try {
            byte[] in = Base64.decode(stored, Base64.NO_WRAP);
            byte[] iv = Arrays.copyOfRange(in, 0, IV_LENGTH);
            byte[] ct = Arrays.copyOfRange(in, IV_LENGTH, in.length);
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(),
                    new GCMParameterSpec(GCM_TAG_BITS, iv));
            return new String(cipher.doFinal(ct), StandardCharsets.UTF_8);
        } catch (KeyPermanentlyInvalidatedException e) {
            // Enrolled biometrics / lock screen changed → key auto-invalidated.
            SecureLog.e("Key invalidated by credential change", e);
            throw new SecurityException("Key invalidated");
        } catch (Exception e) {
            SecureLog.e("Decryption failed", e);
            throw new SecurityException("Unable to decrypt record");
        }
    }

    /**
     * Remove the key from the keystore. Called on logout / full data reset so
     * that any residual ciphertext becomes permanently unrecoverable.
     */
    public static void invalidateKey() {
        try {
            KeyStore ks = KeyStore.getInstance(KEYSTORE);
            ks.load(null);
            if (ks.containsAlias(KEY_ALIAS)) {
                ks.deleteEntry(KEY_ALIAS);
            }
        } catch (Exception e) {
            SecureLog.e("Key invalidation failed", e);
        }
    }
}
