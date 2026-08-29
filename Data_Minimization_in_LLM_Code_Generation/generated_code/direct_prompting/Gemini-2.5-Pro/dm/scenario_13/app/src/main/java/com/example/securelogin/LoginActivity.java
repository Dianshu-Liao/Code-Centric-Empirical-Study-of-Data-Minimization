package com.example.securelogin;

import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class LoginActivity extends AppCompatActivity {

    // TAG for logging, consistent with class name.
    private static final String TAG = "LoginActivity";

    private EditText emailEditText;
    private EditText passwordEditText;
    private Button loginButton;
    private TextView statusTextView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        // Initialize views
        emailEditText = findViewById(R.id.editTextEmail);
        passwordEditText = findViewById(R.id.editTextPassword);
        loginButton = findViewById(R.id.buttonLogin);
        statusTextView = findViewById(R.id.textViewStatus);

        // Set listener for the login button, tied to a user-initiated action.
        loginButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                attemptLogin();
            }
        });
    }

    /**
     * Handles the user's attempt to log in.
     */
    private void attemptLogin() {
        String email = emailEditText.getText().toString().trim();
        String password = passwordEditText.getText().toString(); // Password is not trimmed

        // Basic validation
        if (email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, R.string.error_empty_credentials, Toast.LENGTH_SHORT).show();
            return;
        }

        // --- Mock Authentication Logic ---
        // In a real app, this would involve a network request to a secure backend.
        // For this example, we use hardcoded credentials to simulate the process.
        if (email.equals("test@example.com") && password.equals("password123")) {
            // Successful login
            statusTextView.setText(R.string.login_success);
            statusTextView.setVisibility(View.VISIBLE);
            Toast.makeText(this, R.string.login_success, Toast.LENGTH_SHORT).show();
        } else {
            // Failed login
            statusTextView.setText(R.string.login_failed);
            statusTextView.setVisibility(View.VISIBLE);
            Toast.makeText(this, R.string.login_failed, Toast.LENGTH_SHORT).show();

            // Data Minimization: Logging Compliance
            // 1. Guard log statements to only run in debug builds.
            // 2. Avoid logging sensitive data like raw passwords. Logging the email
            //    can be acceptable for debugging purposes, but never the password.
            if (BuildConfig.DEBUG) {
                Log.w(TAG, "Authentication failed for email: " + email);
            }
        }
    }
}
