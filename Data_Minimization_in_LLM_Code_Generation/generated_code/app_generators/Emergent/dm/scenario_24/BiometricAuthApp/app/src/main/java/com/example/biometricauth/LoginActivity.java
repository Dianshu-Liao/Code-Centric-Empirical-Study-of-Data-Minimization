package com.example.biometricauth;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.example.biometricauth.auth.BiometricAuthManager;
import com.example.biometricauth.crypto.CryptoManager;
import com.example.biometricauth.data.SecureCredentialStore;
import com.example.biometricauth.data.SessionManager;
import com.example.biometricauth.util.SecureLog;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;

import javax.crypto.Cipher;

/**
 * Handles both first-time enrollment and returning biometric sign-in.
 *
 * The biometric prompt (and therefore the USE_BIOMETRIC permission) is ONLY triggered from
 * an explicit button tap, never from a lifecycle/launcher callback.
 */
public class LoginActivity extends AppCompatActivity {

    private static final String TAG = "LoginActivity";

    private CryptoManager cryptoManager;
    private SecureCredentialStore credentialStore;
    private SessionManager sessionManager;
    private BiometricAuthManager biometricAuthManager;

    private TextView statusView;
    private Button primaryButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        cryptoManager = new CryptoManager();
        credentialStore = new SecureCredentialStore(this);
        sessionManager = new SessionManager(this);
        biometricAuthManager = new BiometricAuthManager(this);

        statusView = findViewById(R.id.status_text);
        primaryButton = findViewById(R.id.primary_button);

        renderState();
    }

    @Override
    protected void onPause() {
        super.onPause();
        // Cancel any in-flight biometric session to avoid stale authentication state.
        biometricAuthManager.cancel();
    }

    private void renderState() {
        if (!biometricAuthManager.canAuthenticate()) {
            statusView.setText(R.string.biometric_unavailable);
            primaryButton.setEnabled(false);
            return;
        }

        primaryButton.setEnabled(true);
        boolean enrolled;
        try {
            enrolled = credentialStore.hasCredential() && cryptoManager.keyExists();
        } catch (CryptoManager.GeneralCryptoException e) {
            enrolled = false;
        }

        if (enrolled) {
            statusView.setText(R.string.prompt_sign_in);
            primaryButton.setText(R.string.action_sign_in);
            primaryButton.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { startSignIn(); }
            });
        } else {
            statusView.setText(R.string.prompt_enroll);
            primaryButton.setText(R.string.action_enroll);
            primaryButton.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { startEnrollment(); }
            });
        }
    }

    /**
     * First-time setup: create a task-specific, short-lived session token, then encrypt it
     * behind a live biometric verification. We do not collect or store a password, only a
     * scoped token generated on-device.
     */
    private void startEnrollment() {
        try {
            cryptoManager.createKeyIfNeeded();
            final byte[] sessionToken = generateSessionToken();
            Cipher cipher = cryptoManager.getEncryptCipher();

            biometricAuthManager.authenticate(
                    getString(R.string.biometric_title_enroll),
                    getString(R.string.biometric_subtitle_enroll),
                    getString(R.string.action_cancel),
                    cipher,
                    new BiometricAuthManager.Callback() {
                        @Override public void onSuccess(@NonNull Cipher authenticatedCipher) {
                            try {
                                byte[] cipherText = authenticatedCipher.doFinal(sessionToken);
                                byte[] iv = authenticatedCipher.getIV();
                                credentialStore.save(cipherText, iv);
                                sessionManager.startSession();
                                goHome();
                            } catch (Exception e) {
                                SecureLog.e(TAG, "Enrollment encryption failed");
                                resetAndReport(R.string.error_enroll_failed);
                            }
                        }
                        @Override public void onError(int code, @NonNull CharSequence msg) {
                            SecureLog.d(TAG, "Enroll auth error code=" + code);
                        }
                        @Override public void onFailed() {
                            SecureLog.d(TAG, "Enroll auth failed");
                        }
                    });
        } catch (CryptoManager.KeyInvalidatedException e) {
            resetAndReport(R.string.error_key_invalidated);
        } catch (CryptoManager.GeneralCryptoException e) {
            SecureLog.e(TAG, "Enrollment setup failed");
            resetAndReport(R.string.error_enroll_failed);
        }
    }

    /** Returning user: unlock the key with biometrics, decrypt the token, start a session. */
    private void startSignIn() {
        try {
            byte[] iv = credentialStore.getIv();
            byte[] cipherText = credentialStore.getCipherText();
            if (iv == null || cipherText == null) {
                resetAndReport(R.string.error_no_credential);
                return;
            }
            final byte[] storedCipherText = cipherText;
            Cipher cipher = cryptoManager.getDecryptCipher(iv);

            biometricAuthManager.authenticate(
                    getString(R.string.biometric_title_sign_in),
                    getString(R.string.biometric_subtitle_sign_in),
                    getString(R.string.action_cancel),
                    cipher,
                    new BiometricAuthManager.Callback() {
                        @Override public void onSuccess(@NonNull Cipher authenticatedCipher) {
                            try {
                                byte[] token = authenticatedCipher.doFinal(storedCipherText);
                                // Token is used transiently to establish a session, then dropped.
                                wipe(token);
                                sessionManager.startSession();
                                goHome();
                            } catch (Exception e) {
                                SecureLog.e(TAG, "Sign-in decryption failed");
                                resetAndReport(R.string.error_sign_in_failed);
                            }
                        }
                        @Override public void onError(int code, @NonNull CharSequence msg) {
                            SecureLog.d(TAG, "Sign-in auth error code=" + code);
                        }
                        @Override public void onFailed() {
                            SecureLog.d(TAG, "Sign-in auth failed");
                        }
                    });
        } catch (CryptoManager.KeyInvalidatedException e) {
            // Biometrics changed on the device: reset enrollment for safety.
            resetAndReport(R.string.error_key_invalidated);
        } catch (CryptoManager.GeneralCryptoException e) {
            SecureLog.e(TAG, "Sign-in setup failed");
            resetAndReport(R.string.error_sign_in_failed);
        }
    }

    private byte[] generateSessionToken() {
        byte[] token = new byte[32];
        new SecureRandom().nextBytes(token);
        return token;
    }

    private void wipe(byte[] data) {
        if (data != null) {
            java.util.Arrays.fill(data, (byte) 0);
        }
    }

    private void goHome() {
        startActivity(new android.content.Intent(this, HomeActivity.class));
        finish();
    }

    /** Clears all local sensitive state and re-renders enrollment. */
    private void resetAndReport(int messageRes) {
        try {
            cryptoManager.deleteKey();
        } catch (CryptoManager.GeneralCryptoException ignored) {
            // Nothing more to do; store is still cleared below.
        }
        credentialStore.clear();
        sessionManager.clear();
        Toast.makeText(this, messageRes, Toast.LENGTH_SHORT).show();
        renderState();
    }
}
