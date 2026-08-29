package com.example.sessionguard.crypto;

import android.os.Build;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;

import java.security.KeyStore;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/**
 * Manages the single AES-256-GCM session key inside the hardware-backed AndroidKeyStore.
 *
 * Compliance:
 *  - Key material lives only in the AndroidKeyStore; it is never exported to app memory
 *    or app-accessible storage, and there are no hardcoded keys or passwords.
 *  - Authenticated encryption (AES/GCM/NoPadding, 256-bit) provides confidentiality and
 *    integrity; unauthenticated/legacy modes (ECB, CBC, DES, 3DES) are not used.
 *  - The key is bound to user authentication (Class 3 biometric / device credential) and
 *    requires per-use verification, so it is only usable via a live {@code CryptoObject}.
 *  - The key has a single, narrowly scoped purpose (session-secret protection) and is
 *    invalidated on logout / credential reset via {@link #deleteKey()}.
 */
public final class KeystoreManager {

    private static final String ANDROID_KEYSTORE = "AndroidKeyStore";
    private static final String KEY_ALIAS = "session_secret_key_v1";
    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int GCM_TAG_LENGTH_BITS = 128;

    private KeystoreManager() {
        // no instances
    }

    private static SecretKey getOrCreateKey() throws Exception {
        KeyStore keyStore = KeyStore.getInstance(ANDROID_KEYSTORE);
        keyStore.load(null);
        if (keyStore.containsAlias(KEY_ALIAS)) {
            KeyStore.Entry entry = keyStore.getEntry(KEY_ALIAS, null);
            return ((KeyStore.SecretKeyEntry) entry).getSecretKey();
        }
        return createKey();
    }

    private static SecretKey createKey() throws Exception {
        KeyGenerator generator =
                KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE);

        KeyGenParameterSpec.Builder builder = new KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                // Randomized encryption: the system generates a fresh IV per operation.
                .setRandomizedEncryptionRequired(true)
                // Require user authentication for every use of the key.
                .setUserAuthenticationRequired(true);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            // Timeout 0 => authenticate per operation via CryptoObject; Class 3 biometric only.
            builder.setUserAuthenticationParameters(
                    0, KeyProperties.AUTH_BIOMETRIC_STRONG);
        } else {
            // Legacy per-use binding (CryptoObject required for every operation).
            builder.setUserAuthenticationValidityDurationSeconds(-1);
        }

        generator.init(builder.build());
        return generator.generateKey();
    }

    /** Cipher initialized for encryption; caller must authorize it via BiometricPrompt CryptoObject. */
    public static Cipher getEncryptCipher() throws Exception {
        Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey());
        return cipher;
    }

    /** Cipher initialized for decryption with the stored IV; authorize via CryptoObject before use. */
    public static Cipher getDecryptCipher(byte[] iv) throws Exception {
        Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(),
                new GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv));
        return cipher;
    }

    /** Invalidate the key on logout / credential reset so stored ciphertext is unrecoverable. */
    public static void deleteKey() throws Exception {
        KeyStore keyStore = KeyStore.getInstance(ANDROID_KEYSTORE);
        keyStore.load(null);
        if (keyStore.containsAlias(KEY_ALIAS)) {
            keyStore.deleteEntry(KEY_ALIAS);
        }
    }
}
