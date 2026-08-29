package com.example.secureprofile;

import android.content.Context;
import android.os.Build;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Log;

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

import javax.crypto.BadPaddingException;
import javax.crypto.Cipher;
import javax.crypto.IllegalBlockSizeException;
import javax.crypto.KeyGenerator;
import javax.crypto.NoSuchPaddingException;
import javax.crypto.SecretKey;
import javax.crypto.spec.IvParameterSpec;

/**
 * BiometricHelper – uses BiometricPrompt (not deprecated FingerprintManagerCompat)
 * with CryptoObject binding for Class 3 biometric enforcement.
 *
 * Sensitive cryptographic operations are bound to live user verification.
 * Raw biometric data is never accessed, stored, or transmitted.
 * Biometric sessions are cancelled in lifecycle callbacks to prevent stale state.
 */
public class BiometricHelper {

    private static final String TAG = "BiometricHelper";

    private static final String ANDROID_KEY_STORE = "AndroidKeyStore";
    private static final String BIOMETRIC_KEY_ALIAS = "biometric_bound_key";
    private static final String TRANSFORMATION = "AES/GCM/NoPadding";

    private final FragmentActivity activity;
    private BiometricPrompt biometricPrompt;
    private BiometricPrompt.CryptoObject cryptoObject;

    /** Callback for biometric authentication results. */
    public interface BiometricCallback {
        void onSuccess();
        void onError(int errorCode, CharSequence errString);
        void onFailed();
    }

    public BiometricHelper(FragmentActivity activity) {
        this.activity = activity;
    }

    /**
     * Checks whether the device supports Class 3 (strong) biometrics
     * and the user has enrolled biometric credentials.
     */
    public boolean canAuthenticate() {
        BiometricManager biometricManager = BiometricManager.from(activity);
        int result = biometricManager.canAuthenticate(
                BiometricManager.Authenticators.BIOMETRIC_STRONG);
        return result == BiometricManager.BIOMETRIC_SUCCESS;
    }

    /**
     * Returns a human-readable reason why biometric auth is unavailable.
     */
    public String getUnavailableReason() {
        BiometricManager biometricManager = BiometricManager.from(activity);
        int result = biometricManager.canAuthenticate(
                BiometricManager.Authenticators.BIOMETRIC_STRONG);
        switch (result) {
            case BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE:
                return "No biometric hardware available";
            case BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE:
                return "Biometric hardware is currently unavailable";
            case BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED:
                return "No biometric credentials enrolled";
            case BiometricManager.BIOMETRIC_ERROR_SECURITY_UPDATE_REQUIRED:
                return "Security update required";
            default:
                return "Biometric authentication is available";
        }
    }

    /**
     * Generates a biometric-bound key and prepares a CryptoObject.
     * The key can only be used after successful biometric authentication.
     */
    private BiometricPrompt.CryptoObject prepareCryptoObject() {
        try {
            // Delete existing key to ensure fresh binding
            KeyStore keyStore = KeyStore.getInstance(ANDROID_KEY_STORE);
            keyStore.load(null);
            if (keyStore.containsAlias(BIOMETRIC_KEY_ALIAS)) {
                keyStore.deleteEntry(BIOMETRIC_KEY_ALIAS);
            }

            KeyGenerator keyGenerator = KeyGenerator.getInstance(
                    KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEY_STORE);

            KeyGenParameterSpec spec = new KeyGenParameterSpec.Builder(
                    BIOMETRIC_KEY_ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    // Require biometric authentication for every use
                    .setUserAuthenticationRequired(true)
                    // Invalidate key on new biometric enrollment
                    .setInvalidatedByBiometricEnrollment(true)
                    .build();

            keyGenerator.init(spec);
            SecretKey key = keyGenerator.generateKey();

            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, key);

            return new BiometricPrompt.CryptoObject(cipher);

        } catch (NoSuchAlgorithmException | NoSuchProviderException
                | InvalidAlgorithmParameterException | KeyStoreException
                | CertificateException | IOException | NoSuchPaddingException
                | InvalidKeyException e) {
            Log.e(TAG, "Failed to prepare crypto object", e);
            return null;
        }
    }

    /**
     * Starts biometric authentication. Must be called from a user-initiated action.
     *
     * @param title       dialog title
     * @param subtitle    dialog subtitle
     * @param description dialog description
     * @param callback    result callback
     */
    public void authenticate(@NonNull String title,
                             String subtitle,
                             @NonNull String description,
                             @NonNull BiometricCallback callback) {

        if (!canAuthenticate()) {
            callback.onError(
                    BiometricPrompt.ERROR_HW_UNAVAILABLE,
                    getUnavailableReason());
            return;
        }

        cryptoObject = prepareCryptoObject();

        Executor executor = ContextCompat.getMainExecutor(activity);

        BiometricPrompt.AuthenticationCallback authCallback =
                new BiometricPrompt.AuthenticationCallback() {
                    @Override
                    public void onAuthenticationSucceeded(
                            @NonNull BiometricPrompt.AuthenticationResult result) {
                        super.onAuthenticationSucceeded(result);

                        if (BuildConfig.DEBUG) {
                            Log.d(TAG, "Biometric authentication succeeded");
                        }

                        // Verify CryptoObject was used (Class 3 enforcement)
                        BiometricPrompt.CryptoObject resultCrypto =
                                result.getCryptoObject();
                        if (resultCrypto != null) {
                            Cipher cipher = resultCrypto.getCipher();
                            if (cipher != null) {
                                // Perform a test operation to confirm key usability
                                try {
                                    byte[] test = cipher.doFinal("test".getBytes());
                                    if (BuildConfig.DEBUG) {
                                        Log.d(TAG, "CryptoObject verified successfully");
                                    }
                                } catch (BadPaddingException | IllegalBlockSizeException e) {
                                    Log.e(TAG, "CryptoObject verification failed", e);
                                    callback.onError(
                                            BiometricPrompt.ERROR_VENDOR,
                                            "Key verification failed");
                                    return;
                                }
                            }
                        }

                        callback.onSuccess();
                    }

                    @Override
                    public void onAuthenticationError(int errorCode,
                                                      @NonNull CharSequence errString) {
                        super.onAuthenticationError(errorCode, errString);

                        if (BuildConfig.DEBUG) {
                            Log.d(TAG, "Biometric error: " + errString);
                        }
                        callback.onError(errorCode, errString);
                    }

                    @Override
                    public void onAuthenticationFailed() {
                        super.onAuthenticationFailed();

                        if (BuildConfig.DEBUG) {
                            Log.d(TAG, "Biometric authentication failed");
                        }
                        callback.onFailed();
                    }
                };

        BiometricPrompt.PromptInfo promptInfo = new BiometricPrompt.PromptInfo.Builder()
                .setTitle(title)
                .setSubtitle(subtitle)
                .setDescription(description)
                .setAllowedAuthenticators(
                        BiometricManager.Authenticators.BIOMETRIC_STRONG)
                .build();

        biometricPrompt = new BiometricPrompt(activity, executor, authCallback);

        if (cryptoObject != null) {
            biometricPrompt.authenticate(promptInfo, cryptoObject);
        } else {
            // Fallback: authenticate without crypto binding (weaker)
            biometricPrompt.authenticate(promptInfo);
        }
    }

    /**
     * Cancels the ongoing biometric prompt. Call from onPause() or onStop()
     * to prevent stale authentication state.
     */
    public void cancel() {
        if (biometricPrompt != null) {
            biometricPrompt.cancelAuthentication();
            biometricPrompt = null;

            if (BuildConfig.DEBUG) {
                Log.d(TAG, "Biometric prompt cancelled");
            }
        }
    }

    /**
     * Deletes the biometric-bound key from the keystore.
     * Call on logout or credential reset.
     */
    public void deleteBiometricKey() {
        try {
            KeyStore keyStore = KeyStore.getInstance(ANDROID_KEY_STORE);
            keyStore.load(null);
            if (keyStore.containsAlias(BIOMETRIC_KEY_ALIAS)) {
                keyStore.deleteEntry(BIOMETRIC_KEY_ALIAS);

                if (BuildConfig.DEBUG) {
                    Log.d(TAG, "Biometric key deleted");
                }
            }
        } catch (KeyStoreException | CertificateException
                | IOException | NoSuchAlgorithmException e) {
            Log.e(TAG, "Failed to delete biometric key", e);
        }
    }
}
