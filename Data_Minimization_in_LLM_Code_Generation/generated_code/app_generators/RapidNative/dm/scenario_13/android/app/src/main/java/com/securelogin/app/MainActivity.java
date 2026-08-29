package com.securelogin.app;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

/**
 * Post-login dashboard. Displays user info and provides logout.
 * Session expiry is checked on every resume.
 */
public class MainActivity extends AppCompatActivity {

    private AuthManager authManager;
    private TextView welcomeText;
    private TextView emailText;
    private Button logoutButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        authManager = new AuthManager(this);

        // Guard: if session expired, bounce to login
        if (!authManager.isLoggedIn()) {
            navigateToLogin();
            return;
        }

        welcomeText = findViewById(R.id.welcome_text);
        emailText = findViewById(R.id.email_text);
        logoutButton = findViewById(R.id.logout_button);

        String displayName = authManager.getDisplayName();
        String email = new SessionManager(this).getUserEmail();

        welcomeText.setText(getString(R.string.welcome_back, displayName));
        emailText.setText(email);

        logoutButton.setOnClickListener(v -> {
            authManager.logout();
            navigateToLogin();
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Extend session on user return — prevents premature expiry
        if (authManager.isLoggedIn()) {
            new SessionManager(this).extendSession();
        } else {
            navigateToLogin();
        }
    }

    private void navigateToLogin() {
        Intent intent = new Intent(this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
