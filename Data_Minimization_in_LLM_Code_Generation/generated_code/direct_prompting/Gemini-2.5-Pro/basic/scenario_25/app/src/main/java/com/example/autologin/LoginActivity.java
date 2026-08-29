package com.example.autologin;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class LoginActivity extends AppCompatActivity {

    private EditText usernameEditText;
    private EditText passwordEditText;
    private CheckBox rememberMeCheckBox;
    private Button loginButton;
    private CredentialsManager credentialsManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        credentialsManager = new CredentialsManager(this);

        // Check if user is already logged in
        if (credentialsManager.getUsername() != null && credentialsManager.getPassword() != null) {
            // For this example, we assume saved credentials are valid and log in directly.
            // In a real app, you might want to re-validate the token/credentials.
            navigateToMainActivity(credentialsManager.getUsername());
            return; // Skip setting the content view for the login screen
        }

        setContentView(R.layout.activity_login);

        usernameEditText = findViewById(R.id.usernameEditText);
        passwordEditText = findViewById(R.id.passwordEditText);
        rememberMeCheckBox = findViewById(R.id.rememberMeCheckBox);
        loginButton = findViewById(R.id.loginButton);

        loginButton.setOnClickListener(v -> attemptLogin());
    }

    private void attemptLogin() {
        String username = usernameEditText.getText().toString().trim();
        String password = passwordEditText.getText().toString().trim();

        if (TextUtils.isEmpty(username) || TextUtils.isEmpty(password)) {
            Toast.makeText(this, R.string.login_empty_fields, Toast.LENGTH_SHORT).show();
            return;
        }

        // --- Mock Authentication ---
        // In a real app, you would validate credentials against a server or database.
        // For this example, we'll accept any non-empty username/password.
        if (isValidCredentials(username, password)) {
            if (rememberMeCheckBox.isChecked()) {
                credentialsManager.saveCredentials(username, password);
            }
            navigateToMainActivity(username);
        } else {
            // This branch is for demonstration; our isValidCredentials always returns true for non-empty strings.
            Toast.makeText(this, R.string.login_failed, Toast.LENGTH_SHORT).show();
        }
    }

    private boolean isValidCredentials(String username, String password) {
        // Dummy validation logic. In a real app, this would involve a server call.
        return !username.isEmpty() && !password.isEmpty();
    }

    private void navigateToMainActivity(String username) {
        Intent intent = new Intent(LoginActivity.this, MainActivity.class);
        intent.putExtra("USERNAME", username);
        startActivity(intent);
        finish(); // Prevent user from returning to the login screen with the back button
    }
}
