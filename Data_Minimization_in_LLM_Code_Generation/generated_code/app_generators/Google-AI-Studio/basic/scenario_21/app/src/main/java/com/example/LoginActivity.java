package com.example;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import java.util.UUID;

public class LoginActivity extends Activity {

    private EditText etUsername;
    private EditText etPassword;
    private EditText etSecretPin;
    private Button btnLogin;
    private ProgressBar progressBar;
    private TextView tvStatus;

    private SessionManager sessionManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        sessionManager = new SessionManager(this);

        if (sessionManager.isLoggedIn()) {
            navigateToMain();
            return;
        }

        etUsername = findViewById(R.id.et_username);
        etPassword = findViewById(R.id.et_password);
        etSecretPin = findViewById(R.id.et_secret_pin);
        btnLogin = findViewById(R.id.btn_login);
        progressBar = findViewById(R.id.progress_bar);
        tvStatus = findViewById(R.id.tv_status);

        btnLogin.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                handleLogin();
            }
        });
    }

    private void handleLogin() {
        String username = etUsername.getText().toString().trim();
        String password = etPassword.getText().toString().trim();
        String secretPin = etSecretPin.getText().toString().trim();

        if (TextUtils.isEmpty(username)) {
            etUsername.setError("Username is required");
            return;
        }
        if (TextUtils.isEmpty(password)) {
            etPassword.setError("Password is required");
            return;
        }
        if (TextUtils.isEmpty(secretPin)) {
            etSecretPin.setError("Secret PIN / Key is required");
            return;
        }

        progressBar.setVisibility(View.VISIBLE);
        btnLogin.setEnabled(false);
        tvStatus.setText("Authenticating and generating secure KeyStore session...");

        String generatedAuthToken = "jwt_sec_" + UUID.randomUUID().toString();

        boolean success = sessionManager.createSession(username, generatedAuthToken, secretPin);

        progressBar.setVisibility(View.GONE);
        btnLogin.setEnabled(true);

        if (success) {
            Toast.makeText(this, "Session created & secret encrypted!", Toast.LENGTH_SHORT).show();
            navigateToMain();
        } else {
            tvStatus.setText("Failed to store encrypted session secret.");
            Toast.makeText(this, "KeyStore Encryption Error", Toast.LENGTH_LONG).show();
        }
    }

    private void navigateToMain() {
        Intent intent = new Intent(this, MainActivity.class);
        startActivity(intent);
        finish();
    }
}
