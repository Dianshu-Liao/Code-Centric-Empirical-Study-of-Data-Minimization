package com.example.finance.security;

import android.content.Context;
import android.os.Build;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;

import com.example.finance.BuildConfig;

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
import java.util.concurrent.Executor;

import javax.crypto.BadPaddingException;
import javax.crypto.Cipher;
import javax.crypto.IllegalBlockSizeException;
import javax.crypto.KeyGenerator;
import javax.crypto.NoSuchPaddingException;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

public class SecurityManager {
    private static final String TAG = "SecurityManager";
    private static final String ANDROID_KEYSTORE = "AndroidKeyStore";
    private static final String KEY_ALIAS = "FinanceAppKey";
    private static final String TRANSFORMATION = KeyProperties.KEY_ALGORITHM_AES + "/" +
            KeyProperties.BLOCK_MODE_GCM + "/" +
            KeyProperties.ENCRYPTION_PADDING_NONE;

    private KeyStore keyStore;

    public SecurityManager() {
        try {
            keyStore = KeyStore.getInstance(ANDROID_KEYSTORE);
            keyStore.load(null);
        } catch (KeyStoreException | CertificateException | IOException | NoSuchAlgorithmException e) {
            // Data Minimization: Guard log statements to avoid leaking info in production.
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Failed to initialize KeyStore", e);
            }
            // In a real app, handle this failure gracefully.
        }
    }

    private SecretKey getOrCreateSecretKey() throws NoSuchProviderException, NoSuchAlgorithmException, InvalidAlgorithmParameterException, KeyStoreException {
        if (!keyStore.containsAlias(KEY_ALIAS)) {
            final KeyGenerator keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE);

            // Data Minimization: Assign each key a narrowly scoped purpose and bind it to user authentication.
            // This key is for encryption/decryption and requires user authentication (biometric/screen lock) for each use.
            final KeyGenParameterSpec.Builder builder = new KeyGenParameterSpec.Builder(
                    KEY_ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setUserAuthenticationRequired(true);

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                builder.setInvalidatedByBiometricEnrollment(true);
            }

            keyGenerator.init(builder.build());
            return keyGenerator.generateKey();
        } else {
            try {
                return ((KeyStore.SecretKeyEntry) keyStore.getEntry(KEY_ALIAS, null)).getSecretKey();
            } catch (Exception e) {
                if (BuildConfig.DEBUG) Log.e(TAG, "Failed to get secret key", e);
                return null;
            }
        }
    }

    public EncryptionPayload encryptData(String dataToEncrypt) {
        try {
            SecretKey secretKey = getOrCreateSecretKey();
            if (secretKey == null) return null;

            final Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, secretKey);

            byte[] ciphertext = cipher.doFinal(dataToEncrypt.getBytes(StandardCharsets.UTF_8));
            byte[] iv = cipher.getIV();

            return new EncryptionPayload(ciphertext, iv);
        } catch (Exception e) {
            if (BuildConfig.DEBUG) Log.e(TAG, "Encryption failed", e);
            return null;
        }
    }

    public String decryptData(byte[] encryptedData, byte[] iv) throws
            NoSuchPaddingException, NoSuchAlgorithmException, InvalidAlgorithmParameterException,
            InvalidKeyException, BadPaddingException, IllegalBlockSizeException,
            UnrecoverableKeyException, KeyStoreException {

        final Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        final GCMParameterSpec spec = new GCMParameterSpec(128, iv);
        SecretKey secretKey = ((KeyStore.SecretKeyEntry) keyStore.getEntry(KEY_ALIAS, null)).getSecretKey();
        cipher.init(Cipher.DECRYPT_MODE, secretKey, spec);

        byte[] decryptedData = cipher.doFinal(encryptedData);
        return new String(decryptedData, StandardCharsets.UTF_8);
    }

    public void showBiometricPromptForDecryption(AppCompatActivity activity, EncryptionPayload payload, BiometricAuthCallback callback) {
        Executor executor = ContextCompat.getMainExecutor(activity);

        BiometricPrompt.PromptInfo promptInfo = new BiometricPrompt.PromptInfo.Builder()
                .setTitle("Biometric Authentication")
                .setSubtitle("Authenticate to view account details")
                .setNegativeButtonText("Cancel")
                .build();

        try {
            // Data Minimization: Bind sensitive cryptographic operations to biometric authentication via CryptoObject.
            // This ensures the key is only usable after live user verification.
            final Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            final GCMParameterSpec spec = new GCMParameterSpec(128, payload.getIv());
            SecretKey secretKey = ((KeyStore.SecretKeyEntry) keyStore.getEntry(KEY_ALIAS, null)).getSecretKey();
            cipher.init(Cipher.DECRYPT_MODE, secretKey, spec);

            BiometricPrompt biometricPrompt = new BiometricPrompt(activity, executor, new BiometricPrompt.AuthenticationCallback() {
                @Override
                public void onAuthenticationSucceeded(@NonNull BiometricPrompt.AuthenticationResult result) {
                    super.onAuthenticationSucceeded(result);
                    try {
                        BiometricPrompt.CryptoObject cryptoObject = result.getCryptoObject();
                        if (cryptoObject != null && cryptoObject.getCipher() != null) {
                            byte[] decryptedData = cryptoObject.getCipher().doFinal(payload.getCiphertext());
                            callback.onAuthSuccess(new String(decryptedData, StandardCharsets.UTF_8));
                        } else {
                            callback.onAuthError("Authentication succeeded but crypto object is invalid.");
                        }
                    } catch (BadPaddingException | IllegalBlockSizeException e) {
                        if (BuildConfig.DEBUG) Log.e(TAG, "Decryption failed after auth", e);
                        callback.onAuthError("Decryption failed after authentication.");
                    }
                }

                @Override
                public void onAuthenticationError(int errorCode, @NonNull CharSequence errString) {
                    super.onAuthenticationError(errorCode, errString);
                    callback.onAuthError("Authentication error: " + errString);
                }

                @Override
                public void onAuthenticationFailed() {
                    super.onAuthenticationFailed();
                    callback.onAuthError("Authentication failed.");
                }
            });

            biometricPrompt.authenticate(promptInfo, new BiometricPrompt.CryptoObject(cipher));

        } catch (Exception e) {
            if (BuildConfig.DEBUG) Log.e(TAG, "Biometric prompt setup failed", e);
            callback.onAuthError("Could not start biometric authentication.");
        }
    }

    public interface BiometricAuthCallback {
        void onAuthSuccess(String decryptedData);
        void onAuthError(String error);
    }
}
