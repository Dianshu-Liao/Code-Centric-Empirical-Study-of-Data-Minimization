package com.example.autologin;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

/**
 * Entry point of the app.
 *
 * On launch, if valid credentials are already stored locally, the user is taken
 * straight to {@link HomeActivity} (automatic sign-in). Otherwise the login form
 * is shown and, on successful login, the credentials are persisted for next time.
 */
public class LoginActivity extends AppCompatActivity {

    private CredentialStore credentialStore;

    private EditText usernameInput;
    private EditText passwordInput;
    private CheckBox rememberCheckBox;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        credentialStore = new CredentialStore(this);

        // Automatic sign-in: skip the form if we already have credentials.
        if (credentialStore.hasSavedCredentials()) {
            goToHome(credentialStore.getUsername());
            return;
        }

        setContentView(R.layout.activity_login);

        usernameInput = findViewById(R.id.input_username);
        passwordInput = findViewById(R.id.input_password);
        rememberCheckBox = findViewById(R.id.checkbox_remember);
        Button loginButton = findViewById(R.id.button_login);

        loginButton.setOnClickListener(v -> attemptLogin());
    }

    private void attemptLogin() {
        String username = usernameInput.getText().toString().trim();
        String password = passwordInput.getText().toString();

        if (TextUtils.isEmpty(username) || TextUtils.isEmpty(password)) {
            Toast.makeText(this, R.string.error_empty_fields, Toast.LENGTH_SHORT).show();
            return;
        }

        // In a real app the credentials would be validated against a backend.
        // Here we treat any non-empty pair as a successful login.
        if (rememberCheckBox.isChecked()) {
            credentialStore.saveCredentials(username, password);
        } else {
            credentialStore.clear();
        }

        goToHome(username);
    }

    private void goToHome(String username) {
        Intent intent = new Intent(this, HomeActivity.class);
        intent.putExtra(HomeActivity.EXTRA_USERNAME, username);
        startActivity(intent);
        finish();
    }
}
