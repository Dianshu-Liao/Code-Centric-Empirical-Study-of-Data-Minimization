package com.example.securesession;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputEditText;

import java.util.UUID;

public class LoginActivity extends AppCompatActivity {

    private TextInputEditText usernameEditText;
    private TextInputEditText passwordEditText;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        usernameEditText = findViewById(R.id.usernameEditText);
        passwordEditText = findViewById(R.id.passwordEditText);
        Button loginButton = findViewById(R.id.loginButton);

        loginButton.setOnClickListener(v -> attemptLogin());
    }

    private void attemptLogin() {
        String username = usernameEditText.getText().toString().trim();
        String password = passwordEditText.getText().toString().trim();

        if (TextUtils.isEmpty(username) || TextUtils.isEmpty(password)) {
            Toast.makeText(this, "Username and password cannot be empty", Toast.LENGTH_SHORT).show();
            return;
        }

        // --- Mock Authentication ---
        // In a real app, you would make a network call to your server here.
        // For this example, we'll simulate a successful login for any non-empty credentials.
        simulateSuccessfulLogin();
    }

    private void simulateSuccessfulLogin() {
        // 1. Generate a mock authentication token (e.g., a JWT from your server)
        String fakeAuthToken = "token-" + UUID.randomUUID().toString();

        // 2. Securely store the authentication token
        AuthTokenManager.saveAuthToken(this, fakeAuthToken);

        // 3. Set the session state to logged in (non-sensitive flag)
        SessionManager.setLoggedIn(this, true);

        // 4. Navigate to the main part of the app
        navigateToHome();
    }

    private void navigateToHome() {
        Intent intent = new Intent(LoginActivity.this, HomeActivity.class);
        // Clear the activity stack to prevent user from going back to the login screen
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
