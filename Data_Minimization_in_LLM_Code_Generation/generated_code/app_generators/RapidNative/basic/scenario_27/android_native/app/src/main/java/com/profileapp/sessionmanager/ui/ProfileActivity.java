package com.profileapp.sessionmanager.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.profileapp.sessionmanager.R;
import com.profileapp.sessionmanager.models.AuthToken;
import com.profileapp.sessionmanager.models.UserProfile;
import com.profileapp.sessionmanager.storage.SessionManager;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class ProfileActivity extends AppCompatActivity {

    private TextView userIdText;
    private TextView displayNameText;
    private TextView emailText;
    private TextView phoneText;
    private TextView tokenStatusText;
    private TextView tokenExpiryText;
    private TextView lastSyncText;
    private Button logoutButton;
    private Button refreshTokenButton;
    private SessionManager sessionManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        sessionManager = SessionManager.getInstance(this);

        userIdText = findViewById(R.id.user_id_text);
        displayNameText = findViewById(R.id.display_name_text);
        emailText = findViewById(R.id.email_text);
        phoneText = findViewById(R.id.phone_text);
        tokenStatusText = findViewById(R.id.token_status_text);
        tokenExpiryText = findViewById(R.id.token_expiry_text);
        lastSyncText = findViewById(R.id.last_sync_text);
        logoutButton = findViewById(R.id.logout_button);
        refreshTokenButton = findViewById(R.id.refresh_token_button);

        loadProfileData();

        logoutButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                confirmLogout();
            }
        });

        refreshTokenButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                refreshToken();
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadProfileData();
    }

    private void loadProfileData() {
        UserProfile profile = sessionManager.getUserProfile();
        AuthToken token = sessionManager.getAuthToken();

        if (profile != null) {
            userIdText.setText(profile.getUserId());
            displayNameText.setText(profile.getDisplayName());
            emailText.setText(profile.getEmail());
            phoneText.setText(profile.getPhoneNumber() != null ? profile.getPhoneNumber() : "—");
        }

        if (token != null) {
            if (token.isExpired()) {
                tokenStatusText.setText("EXPIRED");
                tokenStatusText.setTextColor(getColor(android.R.color.holo_red_dark));
            } else {
                tokenStatusText.setText("VALID");
                tokenStatusText.setTextColor(getColor(android.R.color.holo_green_dark));
            }

            Date expiryDate = new Date(token.getIssuedAt() + (token.getExpiresIn() * 1000));
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US);
            tokenExpiryText.setText(sdf.format(expiryDate));
        } else {
            tokenStatusText.setText("NONE");
            tokenExpiryText.setText("—");
        }

        long lastSync = sessionManager.getLastSyncTime();
        if (lastSync > 0) {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US);
            lastSyncText.setText(sdf.format(new Date(lastSync)));
        } else {
            lastSyncText.setText("Never");
        }
    }

    private void confirmLogout() {
        new AlertDialog.Builder(this)
                .setTitle("Logout")
                .setMessage("This will clear all locally stored profile data and tokens. Continue?")
                .setPositiveButton("Logout", (dialog, which) -> {
                    sessionManager.logout();
                    startActivity(new Intent(ProfileActivity.this, LoginActivity.class));
                    finish();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void refreshToken() {
        AuthToken currentToken = sessionManager.getAuthToken();
        if (currentToken == null) {
            Toast.makeText(this, "No token to refresh", Toast.LENGTH_SHORT).show();
            return;
        }

        // Simulated token refresh — replace with real API call
        AuthToken newToken = new AuthToken(
                "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.refreshed...",
                currentToken.getRefreshToken(),
                "Bearer",
                3600
        );

        sessionManager.saveAuthToken(newToken);
        loadProfileData();
        Toast.makeText(this, "Token refreshed", Toast.LENGTH_SHORT).show();
    }
}
