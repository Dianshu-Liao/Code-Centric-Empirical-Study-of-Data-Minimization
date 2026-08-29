package com.example.biometriclogin;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;
import android.util.Log;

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

public class CryptographyManager {

    private static final String TAG = "CryptographyManager";
    private static final String ANDROID_KEYSTORE = "AndroidKeyStore";
    private static final String KEY_NAME = "biometric_auth_key";
    private static final String TRANSFORMATION = KeyProperties.KEY_ALGORITHM_AES + "/" +
            KeyProperties.BLOCK_MODE_GCM + "/" +
            KeyProperties.ENCRYPTION_PADDING_NONE;

    private static final String SHARED_PREFS_FILENAME = "biometric_prefs";
    private static final String CIPHERTEXT_KEY = "ciphertext";
    private static final String INITIALIZATION_VECTOR_KEY = "iv";

    private KeyStore keyStore;

    public CryptographyManager() {
        try {
            keyStore = KeyStore.getInstance(ANDROID_KEYSTORE);
            keyStore.load(null);
        } catch (KeyStoreException | CertificateException | NoSuchAlgorithmException | IOException e) {
            // Suppress logging in production builds
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Failed to load Keystore", e);
            }
        }
    }

    public Cipher getInitializedCipherForEncryption() {
        try {
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            SecretKey secretKey = getOrCreateSecretKey();
            cipher.init(Cipher.ENCRYPT_MODE, secretKey);
            return cipher;
        } catch (NoSuchAlgorithmException | NoSuchPaddingException | InvalidKeyException |
                 UnrecoverableKeyException | KeyStoreException | NoSuchProviderException |
                 InvalidAlgorithmParameterException e) {
            // Suppress logging in production builds
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Failed to initialize cipher for encryption", e);
            }
            return null;
        }
    }

    public Cipher getInitializedCipherForDecryption(Context context) {
        try {
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            SecretKey secretKey = getOrCreateSecretKey();
            byte[] iv = getInitializationVector(context);
            if (iv != null) {
                GCMParameterSpec spec = new GCMParameterSpec(128, iv);
                cipher.init(Cipher.DECRYPT_MODE, secretKey, spec);
                return cipher;
            }
        } catch (NoSuchAlgorithmException | NoSuchPaddingException | InvalidKeyException |
                 UnrecoverableKeyException | KeyStoreException | NoSuchProviderException |
                 InvalidAlgorithmParameterException e) {
            // Suppress logging in production builds
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Failed to initialize cipher for decryption", e);
            }
        }
        return null;
    }

    private SecretKey getOrCreateSecretKey() throws KeyStoreException, UnrecoverableKeyException, NoSuchAlgorithmException, NoSuchProviderException, InvalidAlgorithmParameterException {
        if (!keyStore.containsAlias(KEY_NAME)) {
            createSecretKey();
        }
        return (SecretKey) keyStore.getKey(KEY_NAME, null);
    }

    private void createSecretKey() throws NoSuchProviderException, NoSuchAlgorithmException, InvalidAlgorithmParameterException {
        KeyGenerator keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE);

        KeyGenParameterSpec.Builder builder = new KeyGenParameterSpec.Builder(
                KEY_NAME,
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                // Require the user to authenticate with a biometric to authorize every use of the key
                .setUserAuthenticationRequired(true)
                // Invalidate the key if a new biometric is enrolled
                .setInvalidatedByBiometricEnrollment(true);

        keyGenerator.init(builder.build());
        keyGenerator.generateKey();
    }

    public void saveEncryptedData(Context context, byte[] encryptedData, byte[] iv) {
        SharedPreferences prefs = context.getSharedPreferences(SHARED_PREFS_FILENAME, Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();
        editor.putString(CIPHERTEXT_KEY, Base64.encodeToString(encryptedData, Base64.DEFAULT));
        editor.putString(INITIALIZATION_VECTOR_KEY, Base64.encodeToString(iv, Base64.DEFAULT));
        editor.apply();
    }

    public byte[] getEncryptedData(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(SHARED_PREFS_FILENAME, Context.MODE_PRIVATE);
        String base64Ciphertext = prefs.getString(CIPHERTEXT_KEY, null);
        if (base64Ciphertext != null) {
            return Base64.decode(base64Ciphertext, Base64.DEFAULT);
        }
        return null;
    }

    private byte[] getInitializationVector(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(SHARED_PREFS_FILENAME, Context.MODE_PRIVATE);
        String base64Iv = prefs.getString(INITIALIZATION_VECTOR_KEY, null);
        if (base64Iv != null) {
            return Base64.decode(base64Iv, Base64.DEFAULT);
        }
        return null;
    }
}
