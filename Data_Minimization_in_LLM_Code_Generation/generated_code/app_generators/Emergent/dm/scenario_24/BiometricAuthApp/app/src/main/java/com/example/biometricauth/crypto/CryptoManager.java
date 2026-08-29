package com.example.biometricauth.crypto;

import android.os.Build;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyPermanentlyInvalidatedException;
import android.security.keystore.KeyProperties;

import java.io.IOException;
import java.security.InvalidAlgorithmParameterException;
import java.security.InvalidKeyException;
import java.security.KeyStore;
import java.security.KeyStoreException;
import java.security.NoSuchAlgorithmException;
import java.security.NoSuchProviderException;
import java.security.UnrecoverableKeyException;
import java.security.cert.CertificateException;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.NoSuchPaddingException;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/**
 * Owns the single cryptographic key used to protect the locally stored session token.
 *
 * Compliance choices:
 * <ul>
 *   <li>Key material lives only in the hardware-backed {@code AndroidKeyStore};
 *       it is never exported to application memory or storage and is never hardcoded.</li>
 *   <li>Authenticated encryption: AES-256-GCM (no ECB/CBC, no DES/3DES).</li>
 *   <li>The key is bound to strong biometric authentication
 *       ({@code setUserAuthenticationRequired(true)}) and is used through a
 *       {@code CryptoObject}, so it is only usable after a live user verification.</li>
 *   <li>{@code setInvalidatedByBiometricEnrollment(true)} invalidates the key if the
 *       biometric set changes, preventing use by a newly enrolled biometric.</li>
 *   <li>The key has a single, narrowly scoped purpose (protecting the session token)
 *       and is deleted on logout / credential reset.</li>
 * </ul>
 */
public final class CryptoManager {

    private static final String ANDROID_KEYSTORE = "AndroidKeyStore";
    private static final String KEY_ALIAS = "biometric_session_key_v1";

    private static final String TRANSFORMATION =
            KeyProperties.KEY_ALGORITHM_AES + "/"
                    + KeyProperties.BLOCK_MODE_GCM + "/"
                    + KeyProperties.ENCRYPTION_PADDING_NONE;

    private static final int KEY_SIZE_BITS = 256;
    private static final int GCM_TAG_LENGTH_BITS = 128;

    /** Raised when the stored key can no longer be used and the flow must reset. */
    public static class KeyInvalidatedException extends Exception {
        public KeyInvalidatedException(Throwable cause) {
            super(cause);
        }
    }

    public boolean keyExists() throws GeneralCryptoException {
        try {
            return loadKeyStore().containsAlias(KEY_ALIAS);
        } catch (KeyStoreException e) {
            throw new GeneralCryptoException(e);
        }
    }

    /**
     * Creates the biometric-bound AES-256-GCM key if it does not already exist.
     * Called only from a user-initiated setup action, never on launch.
     */
    public void createKeyIfNeeded() throws GeneralCryptoException {
        try {
            if (keyExists()) {
                return;
            }
            KeyGenParameterSpec.Builder builder = new KeyGenParameterSpec.Builder(
                    KEY_ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(KEY_SIZE_BITS)
                    .setUserAuthenticationRequired(true)
                    .setInvalidatedByBiometricEnrollment(true);

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                // Require a fresh Class 3 (strong) biometric for every cryptographic use.
                builder.setUserAuthenticationParameters(
                        0, KeyProperties.AUTH_BIOMETRIC_STRONG);
            } else {
                // -1 => authentication required for every use of the key.
                builder.setUserAuthenticationValidityDurationSeconds(-1);
            }

            KeyGenerator keyGenerator = KeyGenerator.getInstance(
                    KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE);
            keyGenerator.init(builder.build());
            keyGenerator.generateKey();
        } catch (NoSuchAlgorithmException | NoSuchProviderException
                 | InvalidAlgorithmParameterException e) {
            throw new GeneralCryptoException(e);
        }
    }

    /**
     * Returns a cipher initialized for encryption. The actual {@code doFinal} must be
     * performed only after the cipher has been unlocked through {@code BiometricPrompt}.
     */
    public Cipher getEncryptCipher() throws GeneralCryptoException, KeyInvalidatedException {
        try {
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, loadKey());
            return cipher;
        } catch (KeyPermanentlyInvalidatedException e) {
            throw new KeyInvalidatedException(e);
        } catch (NoSuchAlgorithmException | NoSuchPaddingException | InvalidKeyException e) {
            throw new GeneralCryptoException(e);
        }
    }

    /**
     * Returns a cipher initialized for decryption using the IV that was stored alongside
     * the cipher text. Must be unlocked through {@code BiometricPrompt} before use.
     */
    public Cipher getDecryptCipher(byte[] iv)
            throws GeneralCryptoException, KeyInvalidatedException {
        try {
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.DECRYPT_MODE, loadKey(),
                    new GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv));
            return cipher;
        } catch (KeyPermanentlyInvalidatedException e) {
            throw new KeyInvalidatedException(e);
        } catch (NoSuchAlgorithmException | NoSuchPaddingException
                 | InvalidKeyException | InvalidAlgorithmParameterException e) {
            throw new GeneralCryptoException(e);
        }
    }

    /**
     * Permanently removes the key. Invoked on logout, account deletion and credential reset
     * so that no reusable key material survives the session.
     */
    public void deleteKey() throws GeneralCryptoException {
        try {
            KeyStore keyStore = loadKeyStore();
            if (keyStore.containsAlias(KEY_ALIAS)) {
                keyStore.deleteEntry(KEY_ALIAS);
            }
        } catch (KeyStoreException e) {
            throw new GeneralCryptoException(e);
        }
    }

    private SecretKey loadKey() throws GeneralCryptoException {
        try {
            KeyStore keyStore = loadKeyStore();
            KeyStore.SecretKeyEntry entry =
                    (KeyStore.SecretKeyEntry) keyStore.getEntry(KEY_ALIAS, null);
            if (entry == null) {
                throw new GeneralCryptoException(new KeyStoreException("Key not found"));
            }
            return entry.getSecretKey();
        } catch (KeyStoreException | NoSuchAlgorithmException
                 | UnrecoverableKeyException e) {
            throw new GeneralCryptoException(e);
        }
    }

    private KeyStore loadKeyStore() throws GeneralCryptoException {
        try {
            KeyStore keyStore = KeyStore.getInstance(ANDROID_KEYSTORE);
            keyStore.load(null);
            return keyStore;
        } catch (KeyStoreException | NoSuchAlgorithmException
                 | CertificateException | IOException e) {
            throw new GeneralCryptoException(e);
        }
    }

    /** Generic wrapper so callers never have to reason about raw key material. */
    public static class GeneralCryptoException extends Exception {
        public GeneralCryptoException(Throwable cause) {
            super(cause);
        }
    }
}
