package com.securelogin.app;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.text.method.PasswordTransformationMethod;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputLayout;

/**
 * Login screen with email-password authentication.
 * Permission requests are user-triggered only — no request-all-on-launch pattern.
 */
public class LoginActivity extends AppCompatActivity {

    private TextInputLayout emailLayout;
    private TextInputLayout passwordLayout;
    private EditText emailInput;
    private EditText passwordInput;
    private Button loginButton;
    private ProgressBar progressBar;
    private TextView errorText;

    private AuthManager authManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        authManager = new AuthManager(this);

        // Check for existing valid session
        if (authManager.isLoggedIn()) {
            navigateToMain();
            return;
        }

        bindViews();
        setupListeners();
    }

    private void bindViews() {
        emailLayout = findViewById(R.id.email_layout);
        passwordLayout = findViewById(R.id.password_layout);
        emailInput = findViewById(R.id.email_input);
        passwordInput = findViewById(R.id.password_input);
        loginButton = findViewById(R.id.login_button);
        progressBar = findViewById(R.id.progress_bar);
        errorText = findViewById(R.id.error_text);
    }

    private void setupListeners() {
        loginButton.setOnClickListener(v -> onLoginClicked());

        // Clear errors on text change — user-triggered, no permission requests
        TextWatcher clearErrorWatcher = new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                clearErrors();
            }

            @Override
            public void afterTextChanged(Editable s) {}
        };

        emailInput.addTextChangedListener(clearErrorWatcher);
        passwordInput.addTextChangedListener(clearErrorWatcher);
    }

    /**
     * Handles the login button click — explicitly user-triggered.
     */
    private void onLoginClicked() {
        String email = emailInput.getText().toString().trim();
        String password = passwordInput.getText().toString();

        // Client-side validation
        boolean valid = true;

        if (email.isEmpty()) {
            emailLayout.setError(getString(R.string.error_email_required));
            valid = false;
        } else {
            emailLayout.setError(null);
        }

        if (password.isEmpty()) {
            passwordLayout.setError(getString(R.string.error_password_required));
            valid = false;
        } else {
            passwordLayout.setError(null);
        }

        if (!valid) return;

        // Show loading state
        setLoadingState(true);

        // Perform authentication on a background thread
        new Thread(() -> {
            AuthManager.LoginResult result = authManager.login(email, password);

            runOnUiThread(() -> {
                setLoadingState(false);

                if (result.success) {
                    Toast.makeText(this,
                            getString(R.string.welcome_back, result.displayName),
                            Toast.LENGTH_SHORT).show();
                    navigateToMain();
                } else {
                    showError(result.errorCode);
                }
            });
        }).start();
    }

    private void setLoadingState(boolean loading) {
        loginButton.setEnabled(!loading);
        progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        emailInput.setEnabled(!loading);
        passwordInput.setEnabled(!loading);
    }

    /**
     * Maps error codes to user-facing messages. NEVER exposes internal diagnostics.
     */
    private void showError(String errorCode) {
        int messageRes;
        switch (errorCode != null ? errorCode : "") {
            case "EMAIL_REQUIRED":
                messageRes = R.string.error_email_required;
                break;
            case "PASSWORD_REQUIRED":
                messageRes = R.string.error_password_required;
                break;
            case "INVALID_EMAIL":
                messageRes = R.string.error_invalid_email;
                break;
            case "INVALID_CREDENTIALS":
                messageRes = R.string.error_invalid_credentials;
                break;
            default:
                messageRes = R.string.error_generic;
                break;
        }
        errorText.setText(messageRes);
        errorText.setVisibility(View.VISIBLE);
    }

    private void clearErrors() {
        errorText.setVisibility(View.GONE);
        emailLayout.setError(null);
        passwordLayout.setError(null);
    }

    private void navigateToMain() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
