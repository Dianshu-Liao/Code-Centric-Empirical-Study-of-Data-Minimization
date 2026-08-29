package com.example.secureprofile.crypto;

import android.os.Build;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;

import java.security.KeyStore;

import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;

/**
 * Generates and manages AES-256 keys inside the hardware-backed AndroidKeyStore.
 *
 * Compliance notes:
 *  - Key material never leaves the keystore; nothing is hardcoded or stored in
 *    application-accessible storage.
 *  - Each key has a single, narrowly-scoped purpose (profile-at-rest vs. token).
 *  - The token key is bound to user authentication (biometric / device credential)
 *    and is invalidated if biometric enrollment changes.
 *  - Keys are deleted on logout / credential reset (see deleteKey()).
 */
public final class KeystoreManager {

    private static final String ANDROID_KEYSTORE = "AndroidKeyStore";

    /** Protects profile fields at rest (no auth required to read profile). */
    public static final String KEY_ALIAS_PROFILE = "secureprofile.key.profile.v1";

    /** Protects auth tokens; usable only after live user verification. */
    public static final String KEY_ALIAS_TOKEN = "secureprofile.key.token.v1";

    private KeystoreManager() {
    }

    public static SecretKey getOrCreateProfileKey() throws Exception {
        return getOrCreateKey(KEY_ALIAS_PROFILE, false);
    }

    public static SecretKey getOrCreateTokenKey() throws Exception {
        return getOrCreateKey(KEY_ALIAS_TOKEN, true);
    }

    private static SecretKey getOrCreateKey(String alias, boolean requireUserAuth) throws Exception {
        KeyStore keyStore = KeyStore.getInstance(ANDROID_KEYSTORE);
        keyStore.load(null);

        if (keyStore.containsAlias(alias)) {
            KeyStore.SecretKeyEntry entry =
                    (KeyStore.SecretKeyEntry) keyStore.getEntry(alias, null);
            return entry.getSecretKey();
        }

        KeyGenerator keyGenerator =
                KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE);

        KeyGenParameterSpec.Builder builder = new KeyGenParameterSpec.Builder(
                alias,
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                // Authenticated encryption: AES-256-GCM with no padding.
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                // Force a fresh, random IV for every encryption operation.
                .setRandomizedEncryptionRequired(true);

        if (requireUserAuth) {
            builder.setUserAuthenticationRequired(true);
            // Invalidate the key if new biometrics are enrolled.
            builder.setInvalidatedByBiometricEnrollment(true);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                // Timeout 0 => authentication required for EVERY use (per-operation),
                // which is what a CryptoObject binding needs.
                builder.setUserAuthenticationParameters(
                        0, KeyProperties.AUTH_BIOMETRIC_STRONG);
            } else {
                // -1 => per-operation authentication on older API levels.
                builder.setUserAuthenticationValidityDurationSeconds(-1);
            }
        }

        keyGenerator.init(builder.build());
        return keyGenerator.generateKey();
    }

    /** Removes a key so it can no longer be used (logout / credential reset). */
    public static void deleteKey(String alias) throws Exception {
        KeyStore keyStore = KeyStore.getInstance(ANDROID_KEYSTORE);
        keyStore.load(null);
        if (keyStore.containsAlias(alias)) {
            keyStore.deleteEntry(alias);
        }
    }
}
