package com.example;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends Activity {

    private TextView tvWelcome;
    private TextView tvUserId;
    private TextView tvLoginTime;
    private TextView tvAuthToken;
    private TextView tvSecretPin;
    private TextView tvSessionCountdown;

    private Button btnToggleSecret;
    private Button btnRefreshSession;
    private Button btnLogout;

    private SessionManager sessionManager;
    private boolean isSecretVisible = false;
    private CountDownTimer timer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        sessionManager = new SessionManager(this);

        if (!sessionManager.isLoggedIn()) {
            navigateToLogin();
            return;
        }

        tvWelcome = findViewById(R.id.tv_welcome);
        tvUserId = findViewById(R.id.tv_user_id);
        tvLoginTime = findViewById(R.id.tv_login_time);
        tvAuthToken = findViewById(R.id.tv_auth_token);
        tvSecretPin = findViewById(R.id.tv_secret_pin);
        tvSessionCountdown = findViewById(R.id.tv_session_countdown);

        btnToggleSecret = findViewById(R.id.btn_toggle_secret);
        btnRefreshSession = findViewById(R.id.btn_refresh_session);
        btnLogout = findViewById(R.id.btn_logout);

        displaySessionData();

        btnToggleSecret.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                isSecretVisible = !isSecretVisible;
                updateSecretVisibility();
            }
        });

        btnRefreshSession.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                sessionManager.refreshSessionTime();
                Toast.makeText(MainActivity.this, "Session extended by 30 minutes", Toast.LENGTH_SHORT).show();
                displaySessionData();
            }
        });

        btnLogout.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                sessionManager.clearSession();
                Toast.makeText(MainActivity.this, "Logged out and secrets wiped", Toast.LENGTH_SHORT).show();
                navigateToLogin();
            }
        });
    }

    private void displaySessionData() {
        UserSession session = sessionManager.getCurrentSession();
        if (session == null) {
            navigateToLogin();
            return;
        }

        tvWelcome.setText("Welcome back, " + session.getUsername() + "!");
        tvUserId.setText("User ID: " + session.getUserId());

        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());
        tvLoginTime.setText("Session Started: " + sdf.format(new Date(session.getLoginTimestamp())));

        tvAuthToken.setText(session.getAuthToken());

        updateSecretVisibility();
        startSessionCountdown(session);
    }

    private void updateSecretVisibility() {
        if (isSecretVisible) {
            String secretPin = sessionManager.getProtectedSecretPin();
            tvSecretPin.setText(secretPin != null ? secretPin : "[Decryption Error]");
            btnToggleSecret.setText("Hide Secret PIN");
        } else {
            tvSecretPin.setText("•••••••• (Encrypted in KeyStore)");
            btnToggleSecret.setText("Decrypt & Reveal Secret");
        }
    }

    private void startSessionCountdown(UserSession session) {
        if (timer != null) {
            timer.cancel();
        }

        long remainingMillis = (session.getLoginTimestamp() + 30 * 60 * 1000) - System.currentTimeMillis();
        if (remainingMillis <= 0) {
            sessionManager.clearSession();
            navigateToLogin();
            return;
        }

        timer = new CountDownTimer(remainingMillis, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                long minutes = millisUntilFinished / 1000 / 60;
                long seconds = (millisUntilFinished / 1000) % 60;
                tvSessionCountdown.setText(String.format(Locale.getDefault(), "Session expires in: %02d:%02d", minutes, seconds));
            }

            @Override
            public void onFinish() {
                sessionManager.clearSession();
                Toast.makeText(MainActivity.this, "Session timed out", Toast.LENGTH_LONG).show();
                navigateToLogin();
            }
        };
        timer.start();
    }

    private void navigateToLogin() {
        if (timer != null) {
            timer.cancel();
        }
        Intent intent = new Intent(this, LoginActivity.class);
        startActivity(intent);
        finish();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (timer != null) {
            timer.cancel();
        }
    }
}
