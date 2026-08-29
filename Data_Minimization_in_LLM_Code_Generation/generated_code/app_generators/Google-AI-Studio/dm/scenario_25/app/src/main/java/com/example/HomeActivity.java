package com.example;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.Locale;

/**
 * Main authenticated dashboard displaying active session details and complying with credential cleanup on logout.
 */
public class HomeActivity extends AppCompatActivity {

    private TextView tvWelcomeUser;
    private TextView tvAuthType;
    private TextView tvSessionExpiry;
    private Button btnLogout;

    private SecureCredentialRepository repository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        repository = new SecureCredentialRepository(this);

        tvWelcomeUser = findViewById(R.id.tvWelcomeUser);
        tvAuthType = findViewById(R.id.tvAuthType);
        tvSessionExpiry = findViewById(R.id.tvSessionExpiry);
        btnLogout = findViewById(R.id.btnLogout);

        String username = getIntent().getStringExtra("EXTRA_USERNAME");
        boolean isAutoLogin = getIntent().getBooleanExtra("EXTRA_IS_AUTO_LOGIN", false);

        if (username != null && !username.isEmpty()) {
            tvWelcomeUser.setText(String.format("Welcome, %s!", username));
        } else {
            tvWelcomeUser.setText("Welcome!");
        }

        if (isAutoLogin) {
            tvAuthType.setText("Signed in automatically via AES-256 encrypted local session");
        } else {
            tvAuthType.setText("Signed in manually (Credentials stored securely)");
        }

        long remainingMs = repository.getRemainingSessionTimeMs();
        long remainingHours = remainingMs / (1000 * 60 * 60);
        long remainingMins = (remainingMs % (1000 * 60 * 60)) / (1000 * 60);

        tvSessionExpiry.setText(String.format(Locale.US,
                "Session Lifetime Remaining: %d hrs %d mins (24h Policy)",
                remainingHours, remainingMins));

        btnLogout.setOnClickListener(v -> handleLogout());
    }

    private void handleLogout() {
        // Clear local credentials, tokens, and invalidate keys upon user-initiated logout
        repository.clearCredentials();

        Toast.makeText(this, "Signed out and local credentials purged", Toast.LENGTH_SHORT).show();

        Intent intent = new Intent(HomeActivity.class.getName());
        intent.setClass(this, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
