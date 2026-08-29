package com.example.authapp;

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

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

/**
 * Login / Registration screen with comprehensive debug logging.
 */
public class LoginActivity extends AppCompatActivity {

    private static final String TAG = "LOGIN_SCREEN";

    private TextInputLayout tilEmail;
    private TextInputLayout tilPassword;
    private TextInputLayout tilConfirmPassword;
    private TextInputEditText etEmail;
    private TextInputEditText etPassword;
    private TextInputEditText etConfirmPassword;
    private Button btnSubmit;
    private TextView tvToggleMode;
    private ProgressBar progressBar;

    private boolean isLoginMode = true;
    private AuthManager authManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Log.d(TAG, "onCreate() — initializing login screen");
        setContentView(R.layout.activity_login);

        authManager = AuthManager.getInstance();

        bindViews();

        btnSubmit.setOnClickListener(v -> {
            Log.d(TAG, "Submit button clicked — mode=" + (isLoginMode ? "LOGIN" : "REGISTER"));
            if (isLoginMode) {
                attemptLogin();
            } else {
                attemptRegister();
            }
        });

        tvToggleMode.setOnClickListener(v -> {
            Log.d(TAG, "Toggle mode clicked — switching from "
                    + (isLoginMode ? "LOGIN" : "REGISTER"));
            isLoginMode = !isLoginMode;
            updateUiForMode();
        });

        updateUiForMode();
        Log.d(TAG, "Login screen ready — mode=" + (isLoginMode ? "LOGIN" : "REGISTER"));
    }

    // ── View binding ────────────────────────────────────────────────────

    private void bindViews() {
        tilEmail = findViewById(R.id.til_email);
        tilPassword = findViewById(R.id.til_password);
        tilConfirmPassword = findViewById(R.id.til_confirm_password);
        etEmail = findViewById(R.id.et_email);
        etPassword = findViewById(R.id.et_password);
        etConfirmPassword = findViewById(R.id.et_confirm_password);
        btnSubmit = findViewById(R.id.btn_submit);
        tvToggleMode = findViewById(R.id.tv_toggle_mode);
        progressBar = findViewById(R.id.progress_bar);
    }

    // ── Mode switching ──────────────────────────────────────────────────

    private void updateUiForMode() {
        Log.d(TAG, "Updating UI for mode=" + (isLoginMode ? "LOGIN" : "REGISTER"));

        if (isLoginMode) {
            tilConfirmPassword.setVisibility(View.GONE);
            btnSubmit.setText(R.string.btn_login);
            tvToggleMode.setText(R.string.link_register);
        } else {
            tilConfirmPassword.setVisibility(View.VISIBLE);
            btnSubmit.setText(R.string.btn_register);
            tvToggleMode.setText(R.string.link_login);
        }
    }

    // ── Login flow ──────────────────────────────────────────────────────

    private void attemptLogin() {
        String email = getEmail();
        String password = getPassword();

        Log.d(TAG, "attemptLogin() called");
        Log.d(TAG, "  Email present: " + !TextUtils.isEmpty(email));
        Log.d(TAG, "  Password present: " + !TextUtils.isEmpty(password));

        // Client-side validation (quick checks before hitting AuthManager)
        if (TextUtils.isEmpty(email)) {
            Log.w(TAG, "  Client validation: email empty, setting error");
            tilEmail.setError("Email is required");
            return;
        }

        if (TextUtils.isEmpty(password)) {
            Log.w(TAG, "  Client validation: password empty, setting error");
            tilPassword.setError("Password is required");
            return;
        }

        // Clear any previous errors
        tilEmail.setError(null);
        tilPassword.setError(null);

        setLoading(true);

        // Simulate network latency so ProgressBar is visible
        new android.os.Handler(getMainLooper()).postDelayed(() -> {
            String error = authManager.login(email, password);

            setLoading(false);

            if (error == null) {
                Log.i(TAG, "Login SUCCESS — navigating to Dashboard");
                Toast.makeText(this, "Welcome back!", Toast.LENGTH_SHORT).show();
                navigateToDashboard(email);
            } else {
                Log.w(TAG, "Login FAILED — reason: " + error);
                Toast.makeText(this, error, Toast.LENGTH_LONG).show();
                highlightError(error);
            }
        }, 800);
    }

    // ── Registration flow ───────────────────────────────────────────────

    private void attemptRegister() {
        String email = getEmail();
        String password = getPassword();
        String confirmPassword = etConfirmPassword.getText() != null
                ? etConfirmPassword.getText().toString().trim()
                : "";

        Log.d(TAG, "attemptRegister() called");
        Log.d(TAG, "  Email present: " + !TextUtils.isEmpty(email));
        Log.d(TAG, "  Password length: " + password.length());
        Log.d(TAG, "  Confirm password length: " + confirmPassword.length());

        // Client-side validation
        if (TextUtils.isEmpty(email)) {
            Log.w(TAG, "  Client validation: email empty");
            tilEmail.setError("Email is required");
            return;
        }

        if (TextUtils.isEmpty(password)) {
            Log.w(TAG, "  Client validation: password empty");
            tilPassword.setError("Password is required");
            return;
        }

        if (TextUtils.isEmpty(confirmPassword)) {
            Log.w(TAG, "  Client validation: confirm password empty");
            tilConfirmPassword.setError("Please confirm your password");
            return;
        }

        // Clear previous errors
        tilEmail.setError(null);
        tilPassword.setError(null);
        tilConfirmPassword.setError(null);

        setLoading(true);

        new android.os.Handler(getMainLooper()).postDelayed(() -> {
            String error = authManager.register(email, password, confirmPassword);

            setLoading(false);

            if (error == null) {
                Log.i(TAG, "Registration SUCCESS — navigating to Dashboard");
                Toast.makeText(this, "Account created!", Toast.LENGTH_SHORT).show();
                navigateToDashboard(email);
            } else {
                Log.w(TAG, "Registration FAILED — reason: " + error);
                Toast.makeText(this, error, Toast.LENGTH_LONG).show();
                highlightError(error);
            }
        }, 800);
    }

    // ── Helpers ─────────────────────────────────────────────────────────

    private String getEmail() {
        return etEmail.getText() != null
                ? etEmail.getText().toString().trim()
                : "";
    }

    private String getPassword() {
        return etPassword.getText() != null
                ? etPassword.getText().toString()
                : "";
    }

    private void setLoading(boolean loading) {
        btnSubmit.setEnabled(!loading);
        progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        etEmail.setEnabled(!loading);
        etPassword.setEnabled(!loading);
        etConfirmPassword.setEnabled(!loading);
        tvToggleMode.setEnabled(!loading);

        Log.d(TAG, "Loading state: " + loading);
    }

    private void highlightError(String errorMessage) {
        if (errorMessage == null) return;

        String lower = errorMessage.toLowerCase();
        if (lower.contains("email")) {
            tilEmail.setError(errorMessage);
        } else if (lower.contains("password") && lower.contains("match")) {
            tilConfirmPassword.setError(errorMessage);
        } else if (lower.contains("password")) {
            tilPassword.setError(errorMessage);
        }
    }

    private void navigateToDashboard(String email) {
        Log.d(TAG, "navigateToDashboard() — email=" + maskEmail(email));
        Intent intent = new Intent(this, DashboardActivity.class);
        intent.putExtra(DashboardActivity.EXTRA_EMAIL, email);
        startActivity(intent);
        finish();
    }

    private String maskEmail(String email) {
        if (email == null || email.length() <= 3) return "***";
        int at = email.indexOf('@');
        if (at <= 2) return email.charAt(0) + "***" + email.substring(at);
        return email.substring(0, 2) + "***" + email.substring(at);
    }
}
