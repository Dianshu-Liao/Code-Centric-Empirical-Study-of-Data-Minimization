package com.example.secureprofile;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.biometric.BiometricPrompt;

import org.json.JSONObject;

/**
 * MainActivity – login screen.
 *
 * Supports:
 * - Email/password login (demo simulation)
 * - Biometric unlock for returning users with an active session
 *
 * Data minimization compliance:
 * - Biometric prompt is only shown upon explicit user tap (not on launch).
 * - Credentials are never logged in any form.
 * - Session tokens are encrypted at rest via hardware-backed keys.
 */
public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MainActivity";

    private EditText emailInput;
    private EditText passwordInput;
    private Button loginButton;
    private Button biometricButton;
    private ProgressBar progressBar;
    private TextView statusText;

    private SessionManager sessionManager;
    private BiometricHelper biometricHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        sessionManager = App.getInstance().getSessionManager();
        biometricHelper = new BiometricHelper(this);

        bindViews();

        // If a valid session already exists, offer biometric unlock
        if (sessionManager.isSessionActive() && biometricHelper.canAuthenticate()) {
            biometricButton.setVisibility(View.VISIBLE);

            if (BuildConfig.DEBUG) {
                Log.d(TAG, "Existing session found – biometric unlock available");
            }
        }

        loginButton.setOnClickListener(v -> performLogin());
        biometricButton.setOnClickListener(v -> startBiometricUnlock());
    }

    @Override
    protected void onPause() {
        super.onPause();
        // Cancel any ongoing biometric prompt to prevent stale state
        if (biometricHelper != null) {
            biometricHelper.cancel();
        }
    }

    private void bindViews() {
        emailInput = findViewById(R.id.email_input);
        passwordInput = findViewById(R.id.password_input);
        loginButton = findViewById(R.id.login_button);
        biometricButton = findViewById(R.id.biometric_button);
        progressBar = findViewById(R.id.progress_bar);
        statusText = findViewById(R.id.status_text);
    }

    /**
     * Simulates a login request. In a production app, this would call a server API.
     *
     * Credentials are never logged. The password is cleared from memory after use.
     */
    private void performLogin() {
        String email = emailInput.getText().toString().trim();
        String password = passwordInput.getText().toString();

        // Validate inputs
        if (TextUtils.isEmpty(email)) {
            emailInput.setError("Email is required");
            return;
        }
        if (TextUtils.isEmpty(password)) {
            passwordInput.setError("Password is required");
            return;
        }

        setLoading(true);

        // Simulate network authentication (replace with real API call)
        simulateLogin(email, password);
    }

    private void simulateLogin(String email, String password) {
        // Demo: simulate a successful login after a brief delay
        // In production, this would be an actual API call over HTTPS.
        // The password is used only for this request and then discarded.

        new android.os.Handler(getMainLooper()).postDelayed(() -> {
            try {
                // Create a demo session with encrypted token storage
                String accessToken = "demo_access_" + java.util.UUID.randomUUID().toString();
                String refreshToken = "demo_refresh_" + java.util.UUID.randomUUID().toString();
                String tokenType = "Bearer";
                long expiresIn = 3600; // 1 hour
                String scope = "profile:read";

                String userId = "user_" + email.hashCode();
                String displayName = email.split("@")[0];

                sessionManager.createSession(
                        accessToken, refreshToken, tokenType, expiresIn, scope,
                        userId, displayName, email, null);

                // Clear password from memory
                passwordInput.setText("");

                if (BuildConfig.DEBUG) {
                    Log.d(TAG, "Login successful – session created");
                }

                navigateToProfile();

            } catch (Exception e) {
                Log.e(TAG, "Login failed", e);
                Toast.makeText(MainActivity.this,
                        "Login failed: " + e.getMessage(),
                        Toast.LENGTH_SHORT).show();
                setLoading(false);
            }
        }, 800);
    }

    /**
     * Starts biometric authentication – only from user tap, never on launch.
     */
    private void startBiometricUnlock() {
        if (!biometricHelper.canAuthenticate()) {
            Toast.makeText(this,
                    biometricHelper.getUnavailableReason(),
                    Toast.LENGTH_LONG).show();
            return;
        }

        biometricHelper.authenticate(
                "Unlock SecureProfile",
                "Verify your identity to continue",
                "Use your biometric credential to unlock the app",
                new BiometricHelper.BiometricCallback() {
                    @Override
                    public void onSuccess() {
                        runOnUiThread(() -> {
                            if (BuildConfig.DEBUG) {
                                Log.d(TAG, "Biometric unlock successful");
                            }
                            navigateToProfile();
                        });
                    }

                    @Override
                    public void onError(int errorCode, CharSequence errString) {
                        runOnUiThread(() -> {
                            // Don't show error for user cancellation
                            if (errorCode != BiometricPrompt.ERROR_NEGATIVE_BUTTON
                                    && errorCode != BiometricPrompt.ERROR_USER_CANCELED) {
                                Toast.makeText(MainActivity.this,
                                        "Authentication error: " + errString,
                                        Toast.LENGTH_SHORT).show();
                            }
                        });
                    }

                    @Override
                    public void onFailed() {
                        runOnUiThread(() -> {
                            Toast.makeText(MainActivity.this,
                                    "Biometric verification failed – try again",
                                    Toast.LENGTH_SHORT).show();
                        });
                    }
                });
    }

    private void navigateToProfile() {
        Intent intent = new Intent(MainActivity.this, ProfileActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private void setLoading(boolean loading) {
        progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        loginButton.setEnabled(!loading);
        emailInput.setEnabled(!loading);
        passwordInput.setEnabled(!loading);
    }
}
