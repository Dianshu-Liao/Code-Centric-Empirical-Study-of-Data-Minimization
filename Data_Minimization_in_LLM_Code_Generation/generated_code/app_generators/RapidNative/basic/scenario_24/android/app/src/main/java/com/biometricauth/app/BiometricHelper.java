package com.biometricauth.app;

import android.content.Context;
import android.os.Build;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;

import androidx.annotation.NonNull;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.FragmentActivity;

import java.io.IOException;
import java.security.InvalidAlgorithmParameterException;
import java.security.InvalidKeyException;
import java.security.KeyStore;
import java.security.KeyStoreException;
import java.security.NoSuchAlgorithmException;
import java.security.NoSuchProviderException;
import java.security.UnrecoverableKeyException;
import java.security.cert.CertificateException;
import java.util.concurrent.Executor;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.NoSuchPaddingException;
import javax.crypto.SecretKey;

public class BiometricHelper {

    private static final String KEYSTORE_ALIAS = "biometric_auth_key";
    private static final String ANDROID_KEYSTORE = "AndroidKeyStore";

    private final Context context;
    private final FragmentActivity activity;
    private final Executor executor;

    public interface AuthCallback {
        void onSuccess(String encryptedPayload);
        void onError(int errorCode, CharSequence errorMessage);
        void onFailed();
    }

    public BiometricHelper(FragmentActivity activity) {
        this.activity = activity;
        this.context = activity.getApplicationContext();
        this.executor = ContextCompat.getMainExecutor(context);
    }

    public boolean isBiometricAvailable() {
        BiometricManager biometricManager = BiometricManager.from(context);
        int result = biometricManager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG);

        switch (result) {
            case BiometricManager.BIOMETRIC_SUCCESS:
                return true;
            case BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE:
            case BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE:
            case BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED:
            case BiometricManager.BIOMETRIC_ERROR_SECURITY_UPDATE_REQUIRED:
            case BiometricManager.BIOMETRIC_ERROR_UNSUPPORTED:
            case BiometricManager.BIOMETRIC_STATUS_UNKNOWN:
            default:
                return false;
        }
    }

    public int getBiometricAvailabilityCode() {
        BiometricManager biometricManager = BiometricManager.from(context);
        return biometricManager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG);
    }

    public void generateSecretKey() {
        try {
            KeyGenerator keyGenerator = KeyGenerator.getInstance(
                    KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE);

            KeyGenParameterSpec spec = new KeyGenParameterSpec.Builder(
                    KEYSTORE_ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_CBC)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_PKCS7)
                    .setKeySize(256)
                    .setUserAuthenticationRequired(true)
                    .setInvalidatedByBiometricEnrollment(true)
                    .build();

            keyGenerator.init(spec);
            keyGenerator.generateKey();

        } catch (NoSuchAlgorithmException | NoSuchProviderException
                 | InvalidAlgorithmParameterException e) {
            throw new RuntimeException("Failed to generate secret key", e);
        }
    }

    private Cipher getCipher() {
        try {
            Cipher cipher = Cipher.getInstance(
                    KeyProperties.KEY_ALGORITHM_AES + "/"
                            + KeyProperties.BLOCK_MODE_CBC + "/"
                            + KeyProperties.ENCRYPTION_PADDING_PKCS7);

            KeyStore keyStore = KeyStore.getInstance(ANDROID_KEYSTORE);
            keyStore.load(null);

            SecretKey secretKey = ((KeyStore.SecretKey) keyStore.getKey(KEYSTORE_ALIAS, null));
            cipher.init(Cipher.ENCRYPT_MODE, secretKey);

            return cipher;

        } catch (NoSuchAlgorithmException | NoSuchPaddingException
                 | UnrecoverableKeyException | CertificateException
                 | KeyStoreException | IOException | InvalidKeyException e) {
            throw new RuntimeException("Failed to initialize cipher", e);
        }
    }

    public void authenticate(@NonNull final AuthCallback callback) {
        if (!isBiometricAvailable()) {
            callback.onError(getBiometricAvailabilityCode(), getAvailabilityErrorMessage());
            return;
        }

        Cipher cipher;
        try {
            cipher = getCipher();
        } catch (RuntimeException e) {
            generateSecretKey();
            try {
                cipher = getCipher();
            } catch (RuntimeException ex) {
                callback.onError(BiometricPrompt.ERROR_HW_UNAVAILABLE, "Failed to initialize cryptography");
                return;
            }
        }

        BiometricPrompt.PromptInfo promptInfo = new BiometricPrompt.PromptInfo.Builder()
                .setTitle("Biometric Authentication")
                .setSubtitle("Sign in using your fingerprint or face")
                .setDescription("Place your finger on the sensor or look at the camera to sign in")
                .setNegativeButtonText("Cancel")
                .setConfirmationRequired(false)
                .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
                .build();

        BiometricPrompt biometricPrompt = new BiometricPrompt(activity, executor,
                new BiometricPrompt.AuthenticationCallback() {
                    @Override
                    public void onAuthenticationSucceeded(
                            @NonNull BiometricPrompt.AuthenticationResult result) {
                        super.onAuthenticationSucceeded(result);

                        String encryptedPayload = "";
                        BiometricPrompt.CryptoObject cryptoObject = result.getCryptoObject();
                        if (cryptoObject != null && cryptoObject.getCipher() != null) {
                            try {
                                byte[] encrypted = cryptoObject.getCipher().doFinal(
                                        "AUTH_SUCCESS".getBytes());
                                encryptedPayload = android.util.Base64.encodeToString(
                                        encrypted, android.util.Base64.NO_WRAP);
                            } catch (Exception e) {
                                encryptedPayload = "AUTH_SUCCESS";
                            }
                        } else {
                            encryptedPayload = "AUTH_SUCCESS";
                        }

                        callback.onSuccess(encryptedPayload);
                    }

                    @Override
                    public void onAuthenticationError(int errorCode,
                                                      @NonNull CharSequence errString) {
                        super.onAuthenticationError(errorCode, errString);
                        callback.onError(errorCode, errString);
                    }

                    @Override
                    public void onAuthenticationFailed() {
                        super.onAuthenticationFailed();
                        callback.onFailed();
                    }
                });

        biometricPrompt.authenticate(promptInfo, new BiometricPrompt.CryptoObject(cipher));
    }

    private String getAvailabilityErrorMessage() {
        int code = getBiometricAvailabilityCode();
        switch (code) {
            case BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE:
                return "This device does not have biometric hardware";
            case BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE:
                return "Biometric hardware is currently unavailable";
            case BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED:
                return "No biometric credentials are enrolled on this device";
            case BiometricManager.BIOMETRIC_ERROR_SECURITY_UPDATE_REQUIRED:
                return "A security update is required to use biometrics";
            case BiometricManager.BIOMETRIC_ERROR_UNSUPPORTED:
                return "Biometric authentication is not supported";
            default:
                return "Biometric authentication is not available";
        }
    }
}
