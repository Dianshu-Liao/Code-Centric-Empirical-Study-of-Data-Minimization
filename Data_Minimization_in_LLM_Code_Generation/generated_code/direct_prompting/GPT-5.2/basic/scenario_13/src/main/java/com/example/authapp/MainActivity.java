package com.example.authapp;

import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "AuthApp";

    private EditText etEmail;
    private EditText etPassword;
    private Button btnLogin;
    private ProgressBar progress;
    private TextView tvStatus;

    private AuthManager authManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        btnLogin = findViewById(R.id.btnLogin);
        progress = findViewById(R.id.progress);
        tvStatus = findViewById(R.id.tvStatus);

        authManager = new AuthManager();

        btnLogin.setOnClickListener(v -> attemptLogin());
    }

    private void attemptLogin() {
        String email = etEmail.getText() != null ? etEmail.getText().toString().trim() : "";
        String password = etPassword.getText() != null ? etPassword.getText().toString() : "";

        tvStatus.setText("");
        etEmail.setError(null);
        etPassword.setError(null);

        boolean cancel = false;

        if (TextUtils.isEmpty(email)) {
            etEmail.setError(getString(R.string.error_email_required));
            cancel = true;
        } else if (!AuthManager.isValidEmail(email)) {
            etEmail.setError(getString(R.string.error_email_invalid));
            cancel = true;
        }

        if (TextUtils.isEmpty(password)) {
            etPassword.setError(getString(R.string.error_password_required));
            cancel = true;
        } else if (password.length() < 6) {
            etPassword.setError(getString(R.string.error_password_too_short));
            cancel = true;
        }

        if (cancel) return;

        setLoading(true);

        authManager.login(email, password, new AuthManager.AuthCallback() {
            @Override
            public void onSuccess(AuthResult result) {
                setLoading(false);
                tvStatus.setText(getString(R.string.login_success, result.getUserEmail()));
                Log.i(TAG, "Login success for email=" + result.getUserEmail());
            }

            @Override
            public void onFailure(AuthError error) {
                setLoading(false);
                tvStatus.setText(getString(R.string.login_failed, error.getUserMessage()));

                // Debugging logs for authentication failures
                Log.w(TAG, "Login failed: code=" + error.getCode()
                        + ", message=" + error.getDebugMessage()
                        + ", email=" + email);

                if (error.getCause() != null) {
                    Log.w(TAG, "Login failure cause stacktrace:", error.getCause());
                }
            }
        });
    }

    private void setLoading(boolean loading) {
        progress.setVisibility(loading ? View.VISIBLE : View.GONE);
        btnLogin.setEnabled(!loading);
        etEmail.setEnabled(!loading);
        etPassword.setEnabled(!loading);
    }
}
