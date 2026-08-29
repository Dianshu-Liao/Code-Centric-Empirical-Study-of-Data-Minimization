package com.example.sessionguard;

import android.os.Bundle;
import android.os.SystemClock;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;

import java.util.concurrent.Executor;

public class MainActivity extends AppCompatActivity {

    private TextView statusText;
    private TextView sessionText;
    private Button loginButton;
    private Button showTokenButton;
    private Button logoutButton;

    private SessionManager sessionManager;
    private BiometricPrompt biometricPrompt;
    private BiometricPrompt.PromptInfo promptInfo;

    private static final long SESSION_TTL_MS = 10 * 60 * 1000L; // 10 minutes

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        statusText = findViewById(R.id.statusText);
        sessionText = findViewById(R.id.sessionText);
        loginButton = findViewById(R.id.loginButton);
        showTokenButton = findViewById(R.id.showTokenButton);
        logoutButton = findViewById(R.id.logoutButton);

        sessionManager = new SessionManager(getApplicationContext(), SESSION_TTL_MS);

        Executor executor = ContextCompat.getMainExecutor(this);
        biometricPrompt = new BiometricPrompt(this, executor, new BiometricPrompt.AuthenticationCallback() {
            @Override
            public void onAuthenticationError(int errorCode, @NonNull CharSequence errString) {
                statusText.setText("Auth error: " + errString);
                refreshUi();
            }

            @Override
            public void onAuthenticationSucceeded(@NonNull BiometricPrompt.AuthenticationResult result) {
                statusText.setText("Authenticated");
                // No CryptoObject used here because we are not performing a cryptographic operation
                // gated by biometric. We only gate access to decrypting the token by user presence.
                // The token itself is encrypted with AndroidKeyStore and never logged.
                refreshUi();
            }

            @Override
            public void onAuthenticationFailed() {
                statusText.setText("Authentication failed");
                refreshUi();
            }
        });

        promptInfo = new BiometricPrompt.PromptInfo.Builder()
                .setTitle("Unlock session")
                .setSubtitle("Authenticate to access the session token")
                .setAllowedAuthenticators(
                        androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
                                | androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
                )
                .build();

        loginButton.setOnClickListener(v -> onLoginClicked());
        showTokenButton.setOnClickListener(v -> onShowTokenClicked());
        logoutButton.setOnClickListener(v -> onLogoutClicked());

        refreshUi();
    }

    @Override
    protected void onResume() {
        super.onResume();
        sessionManager.cleanupIfExpired();
        refreshUi();
    }

    @Override
    protected void onPause() {
        super.onPause();
        // Cancel any ongoing biometric session to prevent stale auth state.
        biometricPrompt.cancelAuthentication();
    }

    private void onLoginClicked() {
        // User-initiated action: create a new short-lived session token and store it encrypted.
        String token = TokenGenerator.newSessionToken();
        long now = SystemClock.elapsedRealtime();
        sessionManager.startSession(token, now);
        statusText.setText("Session started");
        refreshUi();
    }

    private void onShowTokenClicked() {
        // User-initiated action: require biometric/device credential before revealing token.
        if (!sessionManager.hasActiveSession()) {
            statusText.setText("No active session");
            refreshUi();
            return;
        }
        sessionManager.cleanupIfExpired();
        if (!sessionManager.hasActiveSession()) {
            statusText.setText("Session expired");
            refreshUi();
            return;
        }

        biometricPrompt.authenticate(promptInfo);
        // Token will be shown only after successful auth; we fetch it after auth by checking
        // last auth state is not persisted. Instead, we show it immediately after auth callback
        // by re-checking session and decrypting.
        // For simplicity, we decrypt after auth by posting a runnable in the success callback.
        // Here we just update UI; actual reveal happens in refreshUi() when status is "Authenticated".
    }

    private void onLogoutClicked() {
        // User-initiated action: clear all session state and invalidate stored secrets.
        sessionManager.logout();
        statusText.setText("Logged out");
        refreshUi();
    }

    private void refreshUi() {
        sessionManager.cleanupIfExpired();

        boolean active = sessionManager.hasActiveSession();
        loginButton.setEnabled(true);
        showTokenButton.setEnabled(active);
        logoutButton.setEnabled(active);

        if (!active) {
            sessionText.setText("Session: none");
            return;
        }

        long remainingMs = sessionManager.remainingTtlMs();
        sessionText.setText("Session: active (" + (remainingMs / 1000) + "s remaining)");

        // Only reveal token if the last status indicates successful authentication.
        // This avoids persisting any "authenticated" flag; it is purely UI state.
        CharSequence status = statusText.getText();
        if (status != null && "Authenticated".contentEquals(status)) {
            String token = sessionManager.getDecryptedTokenOrNull();
            if (token != null) {
                sessionText.setText(sessionText.getText() + "\nToken: " + token);
            } else {
                sessionText.setText(sessionText.getText() + "\nToken: (unavailable)");
            }
            // Reset status so token isn't re-shown without a new auth.
            statusText.setText("Session unlocked (one-time)");
        }
    }
}
