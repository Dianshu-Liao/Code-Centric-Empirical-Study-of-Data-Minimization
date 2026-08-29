package com.example.taskmanager.security;

import android.os.Build;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyPermanentlyInvalidatedException;
import android.security.keystore.KeyProperties;

import java.io.IOException;
import java.security.GeneralSecurityException;
import java.security.KeyStore;
import java.security.UnrecoverableKeyException;
import java.security.spec.AlgorithmParameterSpec;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/**
 * Manages the single, device-bound master key used to wrap the data-encryption
 * key (DEK). The key lives in the AndroidKeyStore and its raw material is never
 * exposed to application memory or storage.
 *
 * Compliance highlights:
 *  - AES-256-GCM (authenticated encryption); no ECB/CBC, no DES/3DES.
 *  - {@code setUserAuthenticationRequired(true)} with every-use authentication,
 *    so the key is only usable after a live biometric verification bound via a
 *    {@link Cipher} wrapped in a {@code BiometricPrompt.CryptoObject}.
 *  - {@code setInvalidatedByBiometricEnrollment(true)} so enrolling a new
 *    fingerprint/face invalidates the key.
 *  - Narrowly scoped: this key's ONLY purpose is wrapping/unwrapping the DEK.
 */
public final class CryptoManager {

    private static final String KEYSTORE = "AndroidKeyStore";
    private static final String KEY_ALIAS = "tm_master_key";
    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int GCM_TAG_BITS = 128;
    private static final int KEY_SIZE_BITS = 256;

    private CryptoManager() {}

    public static boolean hasKey() throws GeneralSecurityException, IOException {
        KeyStore ks = KeyStore.getInstance(KEYSTORE);
        ks.load(null);
        return ks.containsAlias(KEY_ALIAS);
    }

    /** Creates the master key. Key creation itself requires no authentication. */
    public static void createKey() throws GeneralSecurityException {
        KeyGenerator generator =
                KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE);

        KeyGenParameterSpec.Builder builder = new KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(KEY_SIZE_BITS)
                .setUserAuthenticationRequired(true)
                .setInvalidatedByBiometricEnrollment(true);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            // Timeout 0 => authentication is required for every cryptographic use.
            builder.setUserAuthenticationParameters(0, KeyProperties.AUTH_BIOMETRIC_STRONG);
        } else {
            // -1 => every use requires authentication via a CryptoObject.
            builder.setUserAuthenticationValidityDurationSeconds(-1);
        }

        generator.init(builder.build());
        generator.generateKey();
    }

    /** Permanently removes the master key (logout / reset / credential reset). */
    public static void deleteKey() throws GeneralSecurityException, IOException {
        KeyStore ks = KeyStore.getInstance(KEYSTORE);
        ks.load(null);
        if (ks.containsAlias(KEY_ALIAS)) {
            ks.deleteEntry(KEY_ALIAS);
        }
    }

    /**
     * Returns an ENCRYPT-mode cipher that must be authorized through a
     * BiometricPrompt CryptoObject before {@code doFinal} may be called.
     */
    public static Cipher getEncryptCipher() throws GeneralSecurityException, IOException {
        Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        cipher.init(Cipher.ENCRYPT_MODE, loadKey());
        return cipher;
    }

    /**
     * Returns a DECRYPT-mode cipher (initialized with the wrapping IV) that must
     * be authorized through a BiometricPrompt CryptoObject before use.
     */
    public static Cipher getDecryptCipher(byte[] iv) throws GeneralSecurityException, IOException {
        Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        AlgorithmParameterSpec spec = new GCMParameterSpec(GCM_TAG_BITS, iv);
        cipher.init(Cipher.DECRYPT_MODE, loadKey(), spec);
        return cipher;
    }

    private static SecretKey loadKey()
            throws GeneralSecurityException, IOException {
        KeyStore ks = KeyStore.getInstance(KEYSTORE);
        ks.load(null);
        SecretKey key;
        try {
            key = (SecretKey) ks.getKey(KEY_ALIAS, null);
        } catch (UnrecoverableKeyException e) {
            // Treated by callers as an invalidated key -> re-provision.
            throw new KeyPermanentlyInvalidatedException();
        }
        if (key == null) {
            throw new KeyPermanentlyInvalidatedException();
        }
        return key;
    }
}
