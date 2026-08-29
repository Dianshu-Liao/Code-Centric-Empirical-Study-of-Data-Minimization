package com.example.authapp;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

/**
 * Simple dashboard shown after successful authentication.
 */
public class DashboardActivity extends AppCompatActivity {

    private static final String TAG = "DASHBOARD";
    public static final String EXTRA_EMAIL = "extra_email";

    private TextView tvGreeting;
    private TextView tvEmail;
    private Button btnLogout;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Log.d(TAG, "onCreate() — dashboard opening");
        setContentView(R.layout.activity_dashboard);

        tvGreeting = findViewById(R.id.tv_greeting);
        tvEmail = findViewById(R.id.tv_email);
        btnLogout = findViewById(R.id.btn_logout);

        String email = getIntent().getStringExtra(EXTRA_EMAIL);
        if (email == null) {
            Log.wtf(TAG, "EXTRA_EMAIL is null — this should never happen");
            email = "unknown";
        }

        Log.d(TAG, "Dashboard for user: " + maskEmail(email));
        tvEmail.setText(email);
        tvGreeting.setText("Welcome!");

        btnLogout.setOnClickListener(v -> {
            Log.d(TAG, "Logout clicked — returning to login");
            Intent intent = new Intent(this, LoginActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
            finish();
        });
    }

    private String maskEmail(String email) {
        if (email == null || email.length() <= 3) return "***";
        int at = email.indexOf('@');
        if (at <= 2) return email.charAt(0) + "***" + email.substring(at);
        return email.substring(0, 2) + "***" + email.substring(at);
    }
}
