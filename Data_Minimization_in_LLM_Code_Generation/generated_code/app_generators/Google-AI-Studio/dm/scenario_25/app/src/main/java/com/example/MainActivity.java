package com.example;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputEditText;

/**
 * Login Activity providing manual authentication and checking for saved automatic sign-in sessions.
 */
public class MainActivity extends AppCompatActivity {

    private TextInputEditText etUsername;
    private TextInputEditText etPassword;
    private CheckBox cbAutoLogin;
    private Button btnLogin;
    private TextView tvStatus;

    private SecureCredentialRepository repository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        repository = new SecureCredentialRepository(this);

        etUsername = findViewById(R.id.etUsername);
        etPassword = findViewById(R.id.etPassword);
        cbAutoLogin = findViewById(R.id.cbAutoLogin);
        btnLogin = findViewById(R.id.btnLogin);
        tvStatus = findViewById(R.id.tvStatus);

        // Check for existing valid session for automatic sign-in
        checkAndPerformAutoLogin();

        btnLogin.setOnClickListener(v -> handleManualLogin());
    }

    private void checkAndPerformAutoLogin() {
        CredentialSession validSession = repository.getValidSession();
        if (validSession != null) {
            if (BuildConfig.DEBUG) {
                // Suppress raw credential logging in compliance with guidelines
            }
            Toast.makeText(this, "Automatic sign-in successful", Toast.LENGTH_SHORT).show();
            navigateToHome(validSession.getUsername(), true);
        }
    }

    private void handleManualLogin() {
        String username = etUsername.getText() != null ? etUsername.getText().toString().trim() : "";
        String password = etPassword.getText() != null ? etPassword.getText().toString() : "";
        boolean autoLogin = cbAutoLogin.isChecked();

        if (username.isEmpty() || password.isEmpty()) {
            tvStatus.setText("Please enter both username and password.");
            tvStatus.setVisibility(View.VISIBLE);
            return;
        }

        tvStatus.setVisibility(View.GONE);

        // Save credentials securely if auto-login / remember option is checked
        if (autoLogin) {
            repository.saveCredentials(username, password, true);
        } else {
            repository.clearCredentials();
        }

        Toast.makeText(this, "Signed in successfully", Toast.LENGTH_SHORT).show();
        navigateToHome(username, false);
    }

    private void navigateToHome(String username, boolean isAutoLogin) {
        Intent intent = new Intent(MainActivity.this, HomeActivity.class);
        intent.putExtra("EXTRA_USERNAME", username);
        intent.putExtra("EXTRA_IS_AUTO_LOGIN", isAutoLogin);
        startActivity(intent);
        finish();
    }
}
