package com.example.securesession;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.securesession.security.SecurityManager;

public class LoggedInActivity extends AppCompatActivity {

    private static final String TAG = "LoggedInActivity";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_logged_in);

        Button logoutButton = findViewById(R.id.logoutButton);
        Button viewSecretButton = findViewById(R.id.viewSecretButton);
        SessionManager sessionManager = new SessionManager(this);

        logoutButton.setOnClickListener(v -> {
            // GUIDELINE: Trigger credential and session cleanup on logout events.
            sessionManager.logout();

            // Navigate back to the main dispatcher activity
            Intent intent = new Intent(LoggedInActivity.this, MainActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
        });

        viewSecretButton.setOnClickListener(v -> {
            SecurityManager.log(TAG, "User initiated 'View Secret Token'.");
            sessionManager.getSessionToken(this, new SessionManager.TokenCallback() {
                @Override
                public void onTokenRetrieved(String token) {
                    // GUIDELINE: Avoid logging raw credentials or tokens.
                    // We show it in a Toast for demonstration, but never log it.
                    SecurityManager.log(TAG, "Token successfully retrieved.");
                    Toast.makeText(LoggedInActivity.this, "Secret Token: " + token, Toast.LENGTH_LONG).show();
                }

                @Override
                public void onError(String errorMessage) {
                    SecurityManager.log(TAG, "Failed to retrieve token: " + errorMessage);
                    Toast.makeText(LoggedInActivity.this, errorMessage, Toast.LENGTH_SHORT).show();
                }
            });
        });
    }
}
