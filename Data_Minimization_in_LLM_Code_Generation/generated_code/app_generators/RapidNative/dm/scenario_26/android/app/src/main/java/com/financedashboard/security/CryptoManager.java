package com.financedashboard.security;

import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;

import com.financedashboard.util.Logger;

import java.nio.charset.StandardCharsets;
import java.security.KeyStore;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/**
 * Cryptography manager using hardware-backed AndroidKeyStore.
 *
 * Compliance highlights:
 * - Keys stored in AndroidKeyStore — never in app-accessible storage.
 * - Uses AES-256/GCM (authenticated encryption) — no deprecated algorithms.
 * - Each key is assigned a single, narrowly scoped purpose.
 * - Keys are invalidated on logout/credential reset.
 */
public class CryptoManager {

    private static final String KEYSTORE_PROVIDER = "AndroidKeyStore";
    private static final String DB_ENCRYPTION_KEY_ALIAS = "finance_db_encryption_key";
    private static final String TOKEN_ENCRYPTION_KEY_ALIAS = "finance_token_encryption_key";
    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int GCM_TAG_LENGTH_BITS = 128;
    private static final int GCM_IV_LENGTH_BYTES = 12;

    public CryptoManager() {
        ensureKeysExist();
    }

    // ── Key Generation ────────────────────────────────────────────────

    private void ensureKeysExist() {
        try {
            KeyStore keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER);
            keyStore.load(null);
            if (!keyStore.containsAlias(DB_ENCRYPTION_KEY_ALIAS)) {
                generateKey(DB_ENCRYPTION_KEY_ALIAS);
            }
            if (!keyStore.containsAlias(TOKEN_ENCRYPTION_KEY_ALIAS)) {
                generateKey(TOKEN_ENCRYPTION_KEY_ALIAS);
            }
        } catch (Exception e) {
            Logger.e(Logger.TAG, "Failed to ensure keys exist", e);
            throw new SecurityException("Keystore initialization failed", e);
        }
    }

    private void generateKey(String alias) throws Exception {
        KeyGenerator keyGenerator = KeyGenerator.getInstance(
                KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER);

        KeyGenParameterSpec spec = new KeyGenParameterSpec.Builder(
                alias,
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .setRandomizedEncryptionRequired(true)
                .build();

        keyGenerator.init(spec);
        keyGenerator.generateKey();

        Logger.d(Logger.TAG, "Key generated: " + alias);
    }

    // ── Encryption / Decryption ───────────────────────────────────────

    /**
     * Encrypts plaintext using AES-256-GCM with a random IV.
     * Returns IV (12 bytes) concatenated with ciphertext.
     */
    public byte[] encrypt(String alias, String plaintext) {
        try {
            SecretKey key = getKey(alias);
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, key);

            byte[] iv = cipher.getIV();
            byte[] ciphertext = cipher.doFinal(
                    plaintext.getBytes(StandardCharsets.UTF_8));

            // Prepend IV to ciphertext
            byte[] result = new byte[GCM_IV_LENGTH_BYTES + ciphertext.length];
            System.arraycopy(iv, 0, result, 0, GCM_IV_LENGTH_BYTES);
            System.arraycopy(ciphertext, 0, result, GCM_IV_LENGTH_BYTES, ciphertext.length);
            return result;

        } catch (Exception e) {
            Logger.e(Logger.TAG, "Encryption failed for alias: " + alias, e);
            throw new SecurityException("Encryption failed", e);
        }
    }

    /**
     * Decrypts data produced by {@link #encrypt(String, String)}.
     */
    public String decrypt(String alias, byte[] encryptedData) {
        try {
            SecretKey key = getKey(alias);

            byte[] iv = new byte[GCM_IV_LENGTH_BYTES];
            byte[] ciphertext = new byte[encryptedData.length - GCM_IV_LENGTH_BYTES];
            System.arraycopy(encryptedData, 0, iv, 0, GCM_IV_LENGTH_BYTES);
            System.arraycopy(encryptedData, GCM_IV_LENGTH_BYTES,
                    ciphertext, 0, ciphertext.length);

            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.DECRYPT_MODE, key,
                    new GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv));

            byte[] plaintext = cipher.doFinal(ciphertext);
            return new String(plaintext, StandardCharsets.UTF_8);

        } catch (Exception e) {
            Logger.e(Logger.TAG, "Decryption failed for alias: " + alias, e);
            throw new SecurityException("Decryption failed", e);
        }
    }

    // ── Key Retrieval ─────────────────────────────────────────────────

    private SecretKey getKey(String alias) throws Exception {
        KeyStore keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER);
        keyStore.load(null);
        return (SecretKey) keyStore.getKey(alias, null);
    }

    // ── Key Lifecycle ─────────────────────────────────────────────────

    /**
     * Invalidates encryption keys on logout or credential reset.
     * New keys are generated on next use.
     */
    public void invalidateKeys() {
        try {
            KeyStore keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER);
            keyStore.load(null);
            deleteKeyIfExists(keyStore, DB_ENCRYPTION_KEY_ALIAS);
            deleteKeyIfExists(keyStore, TOKEN_ENCRYPTION_KEY_ALIAS);
            ensureKeysExist();
            Logger.d(Logger.TAG, "Keys invalidated and regenerated");
        } catch (Exception e) {
            Logger.e(Logger.TAG, "Key invalidation failed", e);
        }
    }

    private void deleteKeyIfExists(KeyStore keyStore, String alias)
            throws Exception {
        if (keyStore.containsAlias(alias)) {
            keyStore.deleteEntry(alias);
        }
    }

    // ── Convenience Methods ───────────────────────────────────────────

    public String encryptForDatabase(String plaintext) {
        byte[] encrypted = encrypt(DB_ENCRYPTION_KEY_ALIAS, plaintext);
        return android.util.Base64.encodeToString(encrypted, android.util.Base64.NO_WRAP);
    }

    public String decryptFromDatabase(String base64Encrypted) {
        byte[] encrypted = android.util.Base64.decode(base64Encrypted, android.util.Base64.NO_WRAP);
        return decrypt(DB_ENCRYPTION_KEY_ALIAS, encrypted);
    }

    public String encryptToken(String plaintext) {
        byte[] encrypted = encrypt(TOKEN_ENCRYPTION_KEY_ALIAS, plaintext);
        return android.util.Base64.encodeToString(encrypted, android.util.Base64.NO_WRAP);
    }

    public String decryptToken(String base64Encrypted) {
        byte[] encrypted = android.util.Base64.decode(base64Encrypted, android.util.Base64.NO_WRAP);
        return decrypt(TOKEN_ENCRYPTION_KEY_ALIAS, encrypted);
    }
}
