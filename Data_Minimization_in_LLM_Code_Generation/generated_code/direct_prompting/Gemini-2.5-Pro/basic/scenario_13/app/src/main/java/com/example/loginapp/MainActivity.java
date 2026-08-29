package com.example.loginapp;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputEditText;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MainActivity";

    // --- Hardcoded credentials for demonstration ---
    private static final String CORRECT_EMAIL = "user@example.com";
    private static final String CORRECT_PASSWORD = "password123";
    // ---------------------------------------------

    private TextInputEditText emailEditText;
    private TextInputEditText passwordEditText;
    private Button loginButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Initialize UI components
        emailEditText = findViewById(R.id.emailEditText);
        passwordEditText = findViewById(R.id.passwordEditText);
        loginButton = findViewById(R.id.loginButton);

        // Set up the login button's click listener
        loginButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                attemptLogin();
            }
        });
    }

    private void attemptLogin() {
        // Get user input and trim whitespace
        String email = emailEditText.getText().toString().trim();
        String password = passwordEditText.getText().toString().trim();

        // --- Validation ---
        if (TextUtils.isEmpty(email) || TextUtils.isEmpty(password)) {
            // Log the specific error for debugging
            Log.e(TAG, "Login failed: Email or password field is empty.");
            // Show a generic error to the user
            Toast.makeText(this, R.string.error_empty_fields, Toast.LENGTH_SHORT).show();
            return;
        }

        // --- Authentication Simulation ---
        if (email.equals(CORRECT_EMAIL) && password.equals(CORRECT_PASSWORD)) {
            // Log success for debugging
            Log.d(TAG, "Login successful for user: " + email);
            // Navigate to the Home screen
            startHomeActivity();
        } else {
            // Log the specific failure reason for debugging
            Log.w(TAG, "Login failed: Invalid credentials for user: " + email);
            // Show a generic error to the user
            Toast.makeText(this, R.string.error_invalid_credentials, Toast.LENGTH_SHORT).show();
        }
    }

    private void startHomeActivity() {
        Intent intent = new Intent(MainActivity.this, HomeActivity.class);
        startActivity(intent);
        // Finish MainActivity so the user can't go back to it with the back button
        finish();
    }
}
