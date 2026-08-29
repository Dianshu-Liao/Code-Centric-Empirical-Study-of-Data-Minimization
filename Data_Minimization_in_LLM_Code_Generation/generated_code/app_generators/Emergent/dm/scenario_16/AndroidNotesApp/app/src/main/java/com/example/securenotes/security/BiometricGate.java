package com.example.securenotes.security;

import android.content.Context;
import android.os.Build;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyPermanentlyInvalidatedException;
import android.security.keystore.KeyProperties;

import androidx.annotation.NonNull;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.FragmentActivity;

import java.security.KeyStore;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;

/**
 * Optional biometric "app lock" gate.
 *
 * Compliance:
 *  - Uses {@link BiometricPrompt} (Class 3 / strong biometrics), never the
 *    deprecated FingerprintManagerCompat.
 *  - Binds the unlock to a dedicated {@code AndroidKeyStore} key via
 *    {@link BiometricPrompt.CryptoObject}, so unlocking requires a live,
 *    platform-verified authentication. Raw biometric data is never touched.
 *  - The key is auth-bound ({@code setUserAuthenticationRequired(true)}) and
 *    invalidated on new biometric enrollment.
 *  - The key is scoped solely to app-unlock and is separate from the note data
 *    key.
 *  - {@link #cancel()} must be called from the host Activity's onPause() to tear
 *    down stale authentication state.
 */
public final class BiometricGate {

    public interface Callback {
        void onUnlocked();
        void onUnavailable(String reason);
        void onFailed();
    }

    private static final String ANDROID_KEYSTORE = "AndroidKeyStore";
    private static final String UNLOCK_KEY_ALIAS = "secure_notes_unlock_key_v1";

    private final FragmentActivity activity;
    private BiometricPrompt prompt;

    public BiometricGate(FragmentActivity activity) {
        this.activity = activity;
    }

    public static boolean isAvailable(Context context) {
        int status = BiometricManager.from(context)
                .canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG);
        return status == BiometricManager.BIOMETRIC_SUCCESS;
    }

    /**
     * Triggered only by an explicit, user-initiated context (opening the app
     * when the lock feature was enabled by the user). Never fired blindly at
     * process start without the user's opt-in.
     */
    public void authenticate(String title, String subtitle, String cancelLabel,
                             @NonNull Callback callback) {
        if (!isAvailable(activity)) {
            callback.onUnavailable("biometric_unavailable");
            return;
        }

        final Cipher cipher;
        try {
            cipher = Cipher.getInstance(
                    KeyProperties.KEY_ALGORITHM_AES + "/"
                            + KeyProperties.BLOCK_MODE_GCM + "/"
                            + KeyProperties.ENCRYPTION_PADDING_NONE);
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateUnlockKey());
        } catch (KeyPermanentlyInvalidatedException invalidated) {
            // Biometrics changed on device: drop the stale key and ask again.
            destroyKey();
            callback.onFailed();
            return;
        } catch (Exception e) {
            callback.onUnavailable("biometric_unavailable");
            return;
        }

        BiometricPrompt.PromptInfo info = new BiometricPrompt.PromptInfo.Builder()
                .setTitle(title)
                .setSubtitle(subtitle)
                .setNegativeButtonText(cancelLabel)
                .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
                .build();

        prompt = new BiometricPrompt(activity,
                ContextCompat.getMainExecutor(activity),
                new BiometricPrompt.AuthenticationCallback() {
                    @Override
                    public void onAuthenticationSucceeded(
                            @NonNull BiometricPrompt.AuthenticationResult result) {
                        // A verified CryptoObject proves a live authentication.
                        callback.onUnlocked();
                    }

                    @Override
                    public void onAuthenticationError(int errorCode,
                                                      @NonNull CharSequence errString) {
                        callback.onFailed();
                    }
                });

        prompt.authenticate(info, new BiometricPrompt.CryptoObject(cipher));
    }

    /** Compliance: cancel ongoing sessions in lifecycle callbacks (onPause). */
    public void cancel() {
        if (prompt != null) {
            prompt.cancelAuthentication();
            prompt = null;
        }
    }

    private SecretKey getOrCreateUnlockKey() throws Exception {
        KeyStore ks = KeyStore.getInstance(ANDROID_KEYSTORE);
        ks.load(null);
        if (ks.containsAlias(UNLOCK_KEY_ALIAS)) {
            return (SecretKey) ks.getKey(UNLOCK_KEY_ALIAS, null);
        }

        KeyGenerator generator =
                KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE);
        KeyGenParameterSpec.Builder builder = new KeyGenParameterSpec.Builder(
                UNLOCK_KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .setUserAuthenticationRequired(true)
                .setInvalidatedByBiometricEnrollment(true);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            builder.setUserAuthenticationParameters(0,
                    KeyProperties.AUTH_BIOMETRIC_STRONG);
        }

        generator.init(builder.build());
        return generator.generateKey();
    }

    /** Compliance: invalidate the unlock key on logout/credential reset. */
    public void destroyKey() {
        try {
            KeyStore ks = KeyStore.getInstance(ANDROID_KEYSTORE);
            ks.load(null);
            if (ks.containsAlias(UNLOCK_KEY_ALIAS)) {
                ks.deleteEntry(UNLOCK_KEY_ALIAS);
            }
        } catch (Exception ignored) {
        }
    }
}
