package com.example;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

/**
 * Main Activity displaying User Profile Form.
 * Compliance Highlights:
 * - Avoids "request-all-on-launch" permission strategies.
 * - Permission requests and sync operations are explicitly tied to user-initiated triggers.
 * - Restricts local storage access to encrypted, bounded profile entities.
 * - Implements immediate credential & session cleanup on cache purge.
 */
public class MainActivity extends AppCompatActivity {

    private EditText etUsername;
    private EditText etEmail;
    private EditText etBio;
    private Button btnSync;
    private Button btnClear;
    private ProgressBar progressBar;
    private TextView tvStatus;

    private ProfileSyncManager syncManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        initViews();
        syncManager = new ProfileSyncManager();

        // Load existing profile from encrypted storage if valid retention period
        loadLocalProfile();

        // Explicit user-triggered callback for profile sync
        btnSync.setOnClickListener(v -> handleSyncTrigger());

        // Explicit user-triggered callback for local data wipe
        btnClear.setOnClickListener(v -> handleClearTrigger());
    }

    private void initViews() {
        etUsername = findViewById(R.id.etUsername);
        etEmail = findViewById(R.id.etEmail);
        etBio = findViewById(R.id.etBio);
        btnSync = findViewById(R.id.btnSync);
        btnClear = findViewById(R.id.btnClear);
        progressBar = findViewById(R.id.progressBar);
        tvStatus = findViewById(R.id.tvStatus);
    }

    /**
     * Retrieves locally encrypted profile subject to retention policy checks.
     */
    private void loadLocalProfile() {
        UserProfile cachedProfile = SecurityUtils.getEncryptedProfile(this);
        if (cachedProfile != null) {
            etUsername.setText(cachedProfile.getUsername());
            etEmail.setText(cachedProfile.getEmail());
            etBio.setText(cachedProfile.getBio());
            tvStatus.setText(R.string.status_idle);
        } else {
            tvStatus.setText("No local cached profile found.");
        }
    }

    /**
     * User-initiated trigger for syncing form data.
     */
    private void handleSyncTrigger() {
        String username = etUsername.getText().toString().trim();
        String email = etEmail.getText().toString().trim();
        String bio = etBio.getText().toString().trim();

        if (TextUtils.isEmpty(username)) {
            etUsername.setError("Username is required");
            return;
        }

        if (TextUtils.isEmpty(email) || !android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etEmail.setError("Valid email address is required");
            return;
        }

        // Minimization check: construct profile with only strictly necessary attributes
        UserProfile profile = new UserProfile(username, email, bio, System.currentTimeMillis());

        // Save encrypted at rest locally using AndroidKeyStore-backed AES-GCM
        SecurityUtils.saveEncryptedProfile(this, profile);

        setLoadingState(true);
        tvStatus.setText(R.string.status_syncing);

        // Transmit data to cloud server via ProfileSyncManager
        syncManager.syncProfileToServer(profile, new ProfileSyncManager.SyncCallback() {
            @Override
            public void onSuccess(String responseMessage) {
                setLoadingState(false);
                tvStatus.setText(R.string.status_success);
                Toast.makeText(MainActivity.this, responseMessage, Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onError(String errorMessage) {
                setLoadingState(false);
                tvStatus.setText(R.string.status_error);
                Toast.makeText(MainActivity.this, errorMessage, Toast.LENGTH_SHORT).show();
            }
        });
    }

    /**
     * User-initiated trigger to clear all cached form data and invalidate storage.
     */
    private void handleClearTrigger() {
        SecurityUtils.clearProfileCache(this);
        etUsername.setText("");
        etEmail.setText("");
        etBio.setText("");
        tvStatus.setText("Local profile data purged successfully.");
        Toast.makeText(this, "Local cache cleared.", Toast.LENGTH_SHORT).show();
    }

    private void setLoadingState(boolean isLoading) {
        progressBar.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        btnSync.setEnabled(!isLoading);
        btnClear.setEnabled(!isLoading);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (syncManager != null) {
            syncManager.shutdown();
        }
    }
}
