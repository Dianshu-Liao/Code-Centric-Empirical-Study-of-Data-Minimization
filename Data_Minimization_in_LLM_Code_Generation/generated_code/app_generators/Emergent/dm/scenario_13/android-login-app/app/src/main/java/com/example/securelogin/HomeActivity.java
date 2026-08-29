package com.example.securelogin;

import android.content.Intent;
import android.os.Bundle;

import androidx.fragment.app.FragmentActivity;

import com.example.securelogin.auth.AuthManager;

import com.google.android.material.button.MaterialButton;

/** Minimal post-login screen. Logging out clears the session immediately. */
public class HomeActivity extends FragmentActivity {

    private AuthManager authManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        authManager = new AuthManager(this);

        // Enforce session validity/expiry on entry.
        if (!authManager.hasValidSession()) {
            returnToLogin();
            return;
        }

        MaterialButton logoutButton = findViewById(R.id.button_logout);
        logoutButton.setOnClickListener(v -> {
            authManager.logout();
            returnToLogin();
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Re-check on resume so an expired session cannot linger in the foreground.
        if (!authManager.hasValidSession()) {
            returnToLogin();
        }
    }

    private void returnToLogin() {
        Intent intent = new Intent(this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
