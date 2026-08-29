package com.example.autologin.security;

import android.os.Build;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyPermanentlyInvalidatedException;
import android.security.keystore.KeyProperties;

import java.security.KeyStore;
import java.security.UnrecoverableKeyException;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/**
 * Manages the single AES-256/GCM key used to protect stored credentials.
 *
 * <p>Data minimization / cryptography guidelines applied:</p>
 * <ul>
 *   <li>Key material lives ONLY in the hardware-backed {@code AndroidKeyStore}
 *       and is never exported to application memory or storage. No key or
 *       password is ever hardcoded.</li>
 *   <li>Authenticated encryption ({@code AES/GCM/NoPadding}, 256-bit) is used
 *       — never ECB/CBC, never DES/3DES.</li>
 *   <li>The key is bound to strong biometric authentication
 *       ({@code setUserAuthenticationRequired(true)}), so it can only be used
 *       inside a live {@code BiometricPrompt} / {@code CryptoObject} session.</li>
 *   <li>The key has a single, narrowly scoped purpose (credential
 *       encrypt/decrypt) and is invalidated on logout / credential reset via
 *       {@link #deleteKey()}.</li>
 * </ul>
 */
public final class CredentialCryptoManager {

    private static final String KEYSTORE_PROVIDER = "AndroidKeyStore";
    private static final String KEY_ALIAS = "auto_login_credential_key_v1";
    private static final String TRANSFORMATION =
            KeyProperties.KEY_ALGORITHM_AES + "/"
                    + KeyProperties.BLOCK_MODE_GCM + "/"
                    + KeyProperties.ENCRYPTION_PADDING_NONE;
    private static final int KEY_SIZE_BITS = 256;
    private static final int GCM_TAG_LENGTH_BITS = 128;

    /**
     * Creates (or replaces) the credential key. Called only when the user
     * opts in to auto sign-in — never preemptively on launch.
     */
    public void createKey() throws Exception {
        KeyGenerator keyGenerator = KeyGenerator.getInstance(
                KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER);

        KeyGenParameterSpec.Builder builder = new KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(KEY_SIZE_BITS)
                // Randomized IV required per encryption -> we let the key store
                // generate the IV and read it back from the initialized cipher.
                .setRandomizedEncryptionRequired(true)
                // The key can only be used after a fresh user authentication.
                .setUserAuthenticationRequired(true)
                .setInvalidatedByBiometricEnrollment(true);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            // Per-use authentication with strong biometrics only (Class 3).
            builder.setUserAuthenticationParameters(
                    0, KeyProperties.AUTH_BIOMETRIC_STRONG);
        } else {
            // Legacy per-use auth: validity of -1 means "authenticate every use".
            builder.setUserAuthenticationValidityDurationSeconds(-1);
        }

        keyGenerator.init(builder.build());
        keyGenerator.generateKey();
    }

    public boolean keyExists() throws Exception {
        return loadKeyStore().containsAlias(KEY_ALIAS);
    }

    /**
     * Returns a cipher initialized for encryption. The randomized IV is only
     * available <em>after</em> {@code init}, so callers read it from
     * {@link Cipher#getIV()} once the biometric-unlocked operation completes.
     */
    public Cipher getEncryptCipher() throws Exception {
        Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        cipher.init(Cipher.ENCRYPT_MODE, getKey());
        return cipher;
    }

    /** Returns a cipher initialized for decryption using the stored IV. */
    public Cipher getDecryptCipher(byte[] iv) throws Exception {
        Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        cipher.init(Cipher.DECRYPT_MODE, getKey(),
                new GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv));
        return cipher;
    }

    /**
     * Removes the key from the keystore. Invoked on logout / credential reset
     * so the key never outlives its purpose.
     */
    public void deleteKey() throws Exception {
        KeyStore keyStore = loadKeyStore();
        if (keyStore.containsAlias(KEY_ALIAS)) {
            keyStore.deleteEntry(KEY_ALIAS);
        }
    }

    private SecretKey getKey() throws Exception {
        try {
            KeyStore keyStore = loadKeyStore();
            SecretKey key = (SecretKey) keyStore.getKey(KEY_ALIAS, null);
            if (key == null) {
                throw new IllegalStateException("Credential key missing");
            }
            return key;
        } catch (KeyPermanentlyInvalidatedException | UnrecoverableKeyException e) {
            // Biometric set changed / key invalidated: drop it so the caller
            // can fall back to a fresh manual login.
            deleteKey();
            throw e;
        }
    }

    private KeyStore loadKeyStore() throws Exception {
        KeyStore keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER);
        keyStore.load(null);
        return keyStore;
    }
}
