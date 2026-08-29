package com.secureapp;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.secureapp.security.BiometricAuthManager;
import com.secureapp.session.SessionManager;
import com.secureapp.util.Logger;

import java.util.Locale;

import javax.crypto.Cipher;

/**
 * Main app screen — visible only when a valid session exists.
 *
 * Displays session metadata (no PII) and provides a sign-out button.
 * Session expiry is monitored with a periodic check.
 */
public class HomeActivity extends AppCompatActivity {

    private static final long SESSION_CHECK_INTERVAL_MS = 30_000;

    private SessionManager sessionManager;
    private BiometricAuthManager biometricAuthManager;

    private TextView welcomeText;
    private TextView sessionInfoText;
    private TextView timeRemainingText;
    private Button signOutButton;
    private Button lockSessionButton;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private Runnable sessionCheckRunnable;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        sessionManager = SessionManager.getInstance(this);

        if (!sessionManager.isSessionActive()) {
            Logger.debug("HomeActivity opened without active session — redirecting");
            redirectToLogin();
            return;
        }

        bindViews();
        setupButtons();
        updateSessionDisplay();
        startSessionMonitor();
    }

    @Override
    protected void onPause() {
        super.onPause();
        stopSessionMonitor();
        if (biometricAuthManager != null) {
            biometricAuthManager.cancel();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!sessionManager.isSessionActive()) {
            redirectToLogin();
            return;
        }
        updateSessionDisplay();
        startSessionMonitor();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        stopSessionMonitor();
    }

    private void bindViews() {
        welcomeText = findViewById(R.id.welcome_text);
        sessionInfoText = findViewById(R.id.session_info_text);
        timeRemainingText = findViewById(R.id.time_remaining_text);
        signOutButton = findViewById(R.id.sign_out_button);
        lockSessionButton = findViewById(R.id.lock_session_button);
    }

    private void setupButtons() {
        signOutButton.setOnClickListener(v -> {
            sessionManager.clearSession();
            Logger.debug("User signed out — all session state cleared");
            Toast.makeText(this, R.string.signed_out, Toast.LENGTH_SHORT).show();
            redirectToLogin();
        });

        lockSessionButton.setOnClickListener(v -> {
            biometricAuthManager = new BiometricAuthManager(this);
            biometricAuthManager.authenticate(
                    getString(R.string.biometric_prompt_title),
                    getString(R.string.biometric_prompt_subtitle),
                    getString(R.string.biometric_prompt_negative),
                    new BiometricAuthManager.BiometricCallback() {
                        @Override
                        public void onSuccess(Cipher validatedCipher) {
                            Logger.debug("Session re-locked behind biometric");
                            runOnUiThread(() ->
                                    Toast.makeText(HomeActivity.this,
                                            R.string.session_locked, Toast.LENGTH_SHORT).show());
                        }

                        @Override
                        public void onFailed() {
                            runOnUiThread(() ->
                                    Toast.makeText(HomeActivity.this,
                                            R.string.biometric_failed, Toast.LENGTH_SHORT).show());
                        }

                        @Override
                        public void onError(String message) {
                            runOnUiThread(() ->
                                    Toast.makeText(HomeActivity.this,
                                            message, Toast.LENGTH_SHORT).show());
                        }
                    });
        });
    }

    private void startSessionMonitor() {
        stopSessionMonitor();
        sessionCheckRunnable = new Runnable() {
            @Override
            public void run() {
                if (!sessionManager.isSessionActive()) {
                    Logger.debug("Session expired during monitoring");
                    runOnUiThread(() -> {
                        Toast.makeText(HomeActivity.this,
                                R.string.session_expired, Toast.LENGTH_LONG).show();
                        redirectToLogin();
                    });
                    return;
                }

                long remaining = sessionManager.getRemainingSessionMs();
                if (remaining < 60_000) {
                    Logger.debug("Session near expiry — attempting refresh");
                    boolean refreshed = sessionManager.refreshSession();
                    if (!refreshed) {
                        runOnUiThread(() -> {
                            Toast.makeText(HomeActivity.this,
                                    R.string.session_expired, Toast.LENGTH_LONG).show();
                            redirectToLogin();
                        });
                        return;
                    }
                }

                updateSessionDisplay();
                handler.postDelayed(this, SESSION_CHECK_INTERVAL_MS);
            }
        };
        handler.postDelayed(sessionCheckRunnable, SESSION_CHECK_INTERVAL_MS);
    }

    private void stopSessionMonitor() {
        if (sessionCheckRunnable != null) {
            handler.removeCallbacks(sessionCheckRunnable);
            sessionCheckRunnable = null;
        }
    }

    private void updateSessionDisplay() {
        String sessionId = sessionManager.getSessionId();
        long remaining = sessionManager.getRemainingSessionMs();

        welcomeText.setText(getString(R.string.welcome_message));

        if (sessionId != null) {
            String shortId = sessionId.length() > 8
                    ? sessionId.substring(0, 8)
                    : sessionId;
            sessionInfoText.setText(getString(R.string.session_info) + ": " + shortId);
        }

        long minutes = remaining / 60_000;
        long seconds = (remaining % 60_000) / 1000;
        timeRemainingText.setText(getString(R.string.time_remaining) + ": "
                + String.format(Locale.US, "%d:%02d", minutes, seconds));
    }

    private void redirectToLogin() {
        Intent intent = new Intent(this, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP
                | Intent.FLAG_ACTIVITY_NEW_TASK
                | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
