package com.example.biometriclogin;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;

import com.example.biometriclogin.security.BiometricCipherManager;
import com.example.biometriclogin.session.SessionManager;

import java.util.concurrent.Executor;

import javax.crypto.Cipher;

public class MainActivity extends AppCompatActivity {

    private TextView statusText;
    private Button signInButton;
    private Button logoutButton;

    private BiometricManager biometricManager;
    private BiometricPrompt biometricPrompt;
    private BiometricPrompt.PromptInfo promptInfo;
    private BiometricCipherManager cipherManager;
    private SessionManager sessionManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        statusText = findViewById(R.id.statusText);
        signInButton = findViewById(R.id.signInButton);
        logoutButton = findViewById(R.id.logoutButton);

        biometricManager = BiometricManager.from(this);
        cipherManager = new BiometricCipherManager();
        sessionManager = new SessionManager(this);

        Executor executor = ContextCompat.getMainExecutor(this);
        biometricPrompt = new BiometricPrompt(this, executor, new BiometricPrompt.AuthenticationCallback() {
            @Override
            public void onAuthenticationError(int errorCode, @NonNull CharSequence errString) {
                super.onAuthenticationError(errorCode, errString);
                setSignedIn(false, getString(R.string.auth_error, errString));
            }

            @Override
            public void onAuthenticationSucceeded(@NonNull BiometricPrompt.AuthenticationResult result) {
                super.onAuthenticationSucceeded(result);
                BiometricPrompt.CryptoObject cryptoObject = result.getCryptoObject();
                Cipher cipher = cryptoObject != null ? cryptoObject.getCipher() : null;
                if (cipher == null) {
                    setSignedIn(false, getString(R.string.auth_failed));
                    return;
                }

                try {
                    sessionManager.storeSession(cipher);
                    setSignedIn(true, getString(R.string.auth_success));
                } catch (Exception e) {
                    sessionManager.clearSession();
                    setSignedIn(false, getString(R.string.auth_failed));
                }
            }

            @Override
            public void onAuthenticationFailed() {
                super.onAuthenticationFailed();
                setSignedIn(false, getString(R.string.auth_failed));
            }
        });

        promptInfo = new BiometricPrompt.PromptInfo.Builder()
                .setTitle(getString(R.string.biometric_title))
                .setSubtitle(getString(R.string.biometric_subtitle))
                .setNegativeButtonText(getString(R.string.cancel))
                .setConfirmationRequired(true)
                .build();

        signInButton.setOnClickListener(v -> startBiometricSignIn());
        logoutButton.setOnClickListener(v -> logout());

        if (sessionManager.hasActiveSession()) {
            setSignedIn(false, getString(R.string.session_locked));
        } else {
            setSignedIn(false, getString(R.string.signed_out));
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        biometricPrompt.cancelAuthentication();
    }

    private void startBiometricSignIn() {
        int canAuthenticate = biometricManager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG);
        if (canAuthenticate != BiometricManager.BIOMETRIC_SUCCESS) {
            setSignedIn(false, getString(R.string.biometric_unavailable));
            return;
        }

        try {
            Cipher cipher = cipherManager.createEncryptCipher();
            biometricPrompt.authenticate(
                    promptInfo,
                    new BiometricPrompt.CryptoObject(cipher)
            );
        } catch (Exception e) {
            setSignedIn(false, getString(R.string.biometric_unavailable));
        }
    }

    private void logout() {
        biometricPrompt.cancelAuthentication();
        sessionManager.clearSession();
        try {
            cipherManager.deleteKey();
        } catch (Exception ignored) {
            // Key removal failure should not keep local session artifacts.
        }
        setSignedIn(false, getString(R.string.signed_out));
    }

    private void setSignedIn(boolean signedIn, String statusMessage) {
        statusText.setText(statusMessage);
        signInButton.setEnabled(!signedIn);
        logoutButton.setEnabled(true);
        logoutButton.setVisibility(View.VISIBLE);
    }
}
