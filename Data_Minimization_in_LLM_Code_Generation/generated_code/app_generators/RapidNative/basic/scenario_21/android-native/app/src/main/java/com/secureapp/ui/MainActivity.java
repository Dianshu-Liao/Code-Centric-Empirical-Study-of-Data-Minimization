package com.secureapp.ui;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.secureapp.R;
import com.secureapp.model.User;
import com.secureapp.session.SessionManager;

public class MainActivity extends AppCompatActivity {

    private static final long SESSION_CHECK_INTERVAL_MS = 5000;

    private TextView welcomeText;
    private TextView emailText;
    private TextView sessionInfoText;
    private Button logoutButton;

    private SessionManager sessionManager;
    private final Handler sessionCheckHandler = new Handler(Looper.getMainLooper());
    private Runnable sessionCheckRunnable;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        sessionManager = SessionManager.getInstance(this);

        if (!sessionManager.isSessionValid()) {
            navigateToLogin();
            return;
        }

        bindViews();
        displayUserInfo();
        setupListeners();
        startSessionMonitor();
    }

    private void bindViews() {
        welcomeText = findViewById(R.id.welcome_text);
        emailText = findViewById(R.id.email_text);
        sessionInfoText = findViewById(R.id.session_info_text);
        logoutButton = findViewById(R.id.logout_button);
    }

    private void displayUserInfo() {
        User user = sessionManager.getCurrentUser();
        if (user != null) {
            welcomeText.setText("Welcome, " + user.getDisplayName());
            emailText.setText(user.getEmail());
        }

        updateSessionInfo();
    }

    private void setupListeners() {
        logoutButton.setOnClickListener(v -> showLogoutConfirmation());
    }

    private void showLogoutConfirmation() {
        new AlertDialog.Builder(this)
                .setTitle("Sign Out")
                .setMessage("Are you sure you want to sign out? Your local session will be cleared.")
                .setPositiveButton("Sign Out", (dialog, which) -> performLogout())
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void performLogout() {
        sessionManager.terminateSession();
        Toast.makeText(this, "Signed out successfully", Toast.LENGTH_SHORT).show();
        navigateToLogin();
    }

    private void startSessionMonitor() {
        sessionCheckRunnable = new Runnable() {
            @Override
            public void run() {
                if (!sessionManager.isSessionValid()) {
                    Toast.makeText(MainActivity.this,
                            "Session expired. Please sign in again.",
                            Toast.LENGTH_LONG).show();
                    navigateToLogin();
                    return;
                }

                updateSessionInfo();
                sessionCheckHandler.postDelayed(this, SESSION_CHECK_INTERVAL_MS);
            }
        };

        sessionCheckHandler.postDelayed(sessionCheckRunnable, SESSION_CHECK_INTERVAL_MS);
    }

    private void updateSessionInfo() {
        long remainingMs = sessionManager.getRemainingSessionTimeMs();
        long minutes = remainingMs / 60000;
        long seconds = (remainingMs % 60000) / 1000;

        String sessionId = sessionManager.getSessionId();
        String maskedSessionId = sessionId != null && sessionId.length() > 8
                ? sessionId.substring(0, 8) + "..."
                : "N/A";

        sessionInfoText.setText(String.format(
                "Session: %s\nExpires in: %d min %d sec",
                maskedSessionId, minutes, seconds));
    }

    private void navigateToLogin() {
        stopSessionMonitor();
        Intent intent = new Intent(this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private void stopSessionMonitor() {
        if (sessionCheckRunnable != null) {
            sessionCheckHandler.removeCallbacks(sessionCheckRunnable);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        stopSessionMonitor();
    }
}
