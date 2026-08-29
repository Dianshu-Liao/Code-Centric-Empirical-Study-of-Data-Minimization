package com.example.secureautologin;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputEditText;

/**
 * Handles user authentication.
 * If the user chooses "Remember Me", credentials are saved securely for future sessions.
 */
public class LoginActivity extends AppCompatActivity {

    private TextInputEditText editTextUsername;
    private TextInputEditText editTextPassword;
    private CheckBox checkboxRememberMe;
    private CredentialsManager credentialsManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        credentialsManager = new CredentialsManager(getApplicationContext());

        editTextUsername = findViewById(R.id.editTextUsername);
        editTextPassword = findViewById(R.id.editTextPassword);
        checkboxRememberMe = findViewById(R.id.checkboxRememberMe);
        Button buttonLogin = findViewById(R.id.buttonLogin);

        buttonLogin.setOnClickListener(v -> attemptLogin());
    }

    private void attemptLogin() {
        // Avoid logging raw user input.
        String username = editTextUsername.getText().toString().trim();
        String password = editTextPassword.getText().toString().trim();

        // Simple validation. In a real app, this would involve a network request.
        if (TextUtils.isEmpty(username) || TextUtils.isEmpty(password)) {
            Toast.makeText(this, getString(R.string.login_failed), Toast.LENGTH_SHORT).show();
            return;
        }

        // --- SIMULATED SUCCESSFUL LOGIN ---

        // If "Remember Me" is checked, save credentials.
        // This action is explicitly tied to a user-initiated feature.
        if (checkboxRememberMe.isChecked()) {
            // Transmit only data strictly required by the feature.
            credentialsManager.saveCredentials(username, password);
        }

        // Navigate to the main activity.
        navigateToMain(username);
    }

    private void navigateToMain(String username) {
        Intent intent = new Intent(LoginActivity.this, MainActivity.class);
        intent.putExtra("USERNAME", username);
        startActivity(intent);
        finish(); // Prevent user from navigating back to the login screen.
    }
}
