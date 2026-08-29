package com.example.securenotes.crypto;

import android.util.Base64;

import java.nio.charset.StandardCharsets;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/**
 * Encrypts and decrypts note content using AES-256 in GCM mode.
 *
 * GCM provides both confidentiality and integrity (authentication tag), so a
 * tampered ciphertext will fail to decrypt. A fresh random IV is generated for
 * every encryption and stored alongside the ciphertext.
 */
public final class CryptoManager {

    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int GCM_TAG_LENGTH_BITS = 128;

    private final KeystoreManager keystoreManager = new KeystoreManager();

    public EncryptedData encrypt(String plainText) throws Exception {
        SecretKey key = keystoreManager.getOrCreateKey();

        Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        cipher.init(Cipher.ENCRYPT_MODE, key);

        byte[] iv = cipher.getIV();
        byte[] cipherBytes = cipher.doFinal(plainText.getBytes(StandardCharsets.UTF_8));

        String cipherTextB64 = Base64.encodeToString(cipherBytes, Base64.NO_WRAP);
        String ivB64 = Base64.encodeToString(iv, Base64.NO_WRAP);

        return new EncryptedData(cipherTextB64, ivB64);
    }

    public String decrypt(EncryptedData data) throws Exception {
        SecretKey key = keystoreManager.getOrCreateKey();

        byte[] iv = Base64.decode(data.getIv(), Base64.NO_WRAP);
        byte[] cipherBytes = Base64.decode(data.getCipherText(), Base64.NO_WRAP);

        Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        GCMParameterSpec spec = new GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv);
        cipher.init(Cipher.DECRYPT_MODE, key, spec);

        byte[] plainBytes = cipher.doFinal(cipherBytes);
        return new String(plainBytes, StandardCharsets.UTF_8);
    }
}
