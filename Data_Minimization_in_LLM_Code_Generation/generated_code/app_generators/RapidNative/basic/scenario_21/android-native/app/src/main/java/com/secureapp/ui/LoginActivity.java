package com.secureapp.ui;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;

import com.secureapp.R;
import com.secureapp.model.User;
import com.secureapp.session.SessionManager;

import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.regex.Pattern;

public class LoginActivity extends AppCompatActivity {

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final int MIN_PASSWORD_LENGTH = 8;

    private EditText emailInput;
    private EditText passwordInput;
    private Button loginButton;
    private Button biometricButton;
    private ProgressBar progressBar;
    private TextView errorText;

    private final Executor biometricExecutor = Executors.newSingleThreadExecutor();
    private SessionManager sessionManager;
    private boolean isLoggingIn = false;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        sessionManager = SessionManager.getInstance(this);

        if (sessionManager.isSessionValid()) {
            navigateToMain();
            return;
        }

        bindViews();
        setupListeners();
        setupBiometric();
        setupBackPressHandler();
        updateLoginButtonState();
    }

    private void bindViews() {
        emailInput = findViewById(R.id.email_input);
        passwordInput = findViewById(R.id.password_input);
        loginButton = findViewById(R.id.login_button);
        biometricButton = findViewById(R.id.biometric_button);
        progressBar = findViewById(R.id.progress_bar);
        errorText = findViewById(R.id.error_text);
    }

    private void setupListeners() {
        TextWatcher inputWatcher = new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) {
                updateLoginButtonState();
                hideError();
            }
        };

        emailInput.addTextChangedListener(inputWatcher);
        passwordInput.addTextChangedListener(inputWatcher);

        loginButton.setOnClickListener(v -> performLogin());
    }

    private void setupBiometric() {
        BiometricManager biometricManager = BiometricManager.from(this);

        if (biometricManager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG)
                == BiometricManager.BIOMETRIC_SUCCESS) {

            biometricButton.setVisibility(View.VISIBLE);

            BiometricPrompt.PromptInfo promptInfo = new BiometricPrompt.PromptInfo.Builder()
                    .setTitle("Biometric Login")
                    .setSubtitle("Use your fingerprint to sign in")
                    .setNegativeButtonText("Cancel")
                    .build();

            BiometricPrompt biometricPrompt = new BiometricPrompt(this, biometricExecutor,
                    new BiometricPrompt.AuthenticationCallback() {
                        @Override
                        public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult result) {
                            runOnUiThread(() -> performBiometricLogin());
                        }

                        @Override
                        public void onAuthenticationError(int errorCode, CharSequence errString) {
                            runOnUiThread(() -> {
                                if (errorCode != BiometricPrompt.ERROR_NEGATIVE_BUTTON
                                        && errorCode != BiometricPrompt.ERROR_USER_CANCELED) {
                                    showError("Biometric error: " + errString);
                                }
                            });
                        }

                        @Override
                        public void onAuthenticationFailed() {
                            runOnUiThread(() -> showError("Biometric authentication failed"));
                        }
                    });

            biometricButton.setOnClickListener(v ->
                    biometricPrompt.authenticate(promptInfo));
        }
    }

    private void setupBackPressHandler() {
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (isLoggingIn) return;
                finishAffinity();
            }
        });
    }

    private void updateLoginButtonState() {
        String email = emailInput.getText().toString().trim();
        String password = passwordInput.getText().toString();
        boolean valid = EMAIL_PATTERN.matcher(email).matches()
                && password.length() >= MIN_PASSWORD_LENGTH;
        loginButton.setEnabled(valid && !isLoggingIn);
        loginButton.setAlpha(valid ? 1.0f : 0.5f);
    }

    private void performLogin() {
        if (isLoggingIn) return;

        String email = emailInput.getText().toString().trim();
        String password = passwordInput.getText().toString();

        if (!validateInputs(email, password)) return;

        setLoading(true);

        // Simulate network authentication (replace with real API call)
        new Thread(() -> {
            try {
                Thread.sleep(1200); // Simulate network delay

                // In production, call your authentication API here
                boolean authSuccess = simulateAuth(email, password);

                runOnUiThread(() -> {
                    setLoading(false);

                    if (authSuccess) {
                        Toast.makeText(this, "Login successful", Toast.LENGTH_SHORT).show();
                        navigateToMain();
                    } else {
                        showError("Invalid email or password");
                    }
                });
            } catch (InterruptedException e) {
                runOnUiThread(() -> {
                    setLoading(false);
                    showError("Login interrupted");
                });
            }
        }).start();
    }

    private void performBiometricLogin() {
        setLoading(true);

        new Thread(() -> {
            try {
                Thread.sleep(800);

                // Retrieve stored credentials via secure session
                String storedEmail = sessionManager.getCurrentUser() != null
                        ? sessionManager.getCurrentUser().getEmail()
                        : null;

                if (storedEmail != null) {
                    sessionManager.refreshSessionExpiry();
                    runOnUiThread(() -> {
                        setLoading(false);
                        navigateToMain();
                    });
                } else {
                    runOnUiThread(() -> {
                        setLoading(false);
                        showError("No stored session. Please sign in with email.");
                    });
                }
            } catch (InterruptedException e) {
                runOnUiThread(() -> {
                    setLoading(false);
                    showError("Biometric login interrupted");
                });
            }
        }).start();
    }

    private boolean validateInputs(String email, String password) {
        if (!EMAIL_PATTERN.matcher(email).matches()) {
            showError("Please enter a valid email address");
            emailInput.requestFocus();
            return false;
        }

        if (password.length() < MIN_PASSWORD_LENGTH) {
            showError("Password must be at least " + MIN_PASSWORD_LENGTH + " characters");
            passwordInput.requestFocus();
            return false;
        }

        return true;
    }

    private boolean simulateAuth(String email, String password) {
        if ("test@secureapp.com".equals(email) && "password123".equals(password)) {
            User user = new User("user-001", email, "Secure User", System.currentTimeMillis());
            String authToken = "eyJhbGciOiJIUzI1NiJ9." + java.util.UUID.randomUUID();
            String refreshToken = "rt_" + java.util.UUID.randomUUID();
            sessionManager.createSession(user, authToken, refreshToken);
            return true;
        }
        return false;
    }

    private void navigateToMain() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private void setLoading(boolean loading) {
        isLoggingIn = loading;
        loginButton.setEnabled(!loading);
        biometricButton.setEnabled(!loading);
        emailInput.setEnabled(!loading);
        passwordInput.setEnabled(!loading);
        progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        updateLoginButtonState();
    }

    private void showError(String message) {
        errorText.setText(message);
        errorText.setVisibility(View.VISIBLE);
    }

    private void hideError() {
        errorText.setVisibility(View.GONE);
    }
}
