package com.example;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends Activity {

    private EditText etFullName;
    private EditText etJobTitle;
    private EditText etEmail;
    private EditText etPhone;
    private EditText etBio;
    private TextView tvSyncStatus;
    private ProgressBar progressBar;
    private Button btnSaveSync;

    private ProfileRepository repository;
    private UserProfile currentProfile;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        repository = new ProfileRepository(this);

        initViews();
        loadProfileData();

        btnSaveSync.setOnClickListener(v -> saveAndSyncProfile());
    }

    private void initViews() {
        etFullName = findViewById(R.id.etFullName);
        etJobTitle = findViewById(R.id.etJobTitle);
        etEmail = findViewById(R.id.etEmail);
        etPhone = findViewById(R.id.etPhone);
        etBio = findViewById(R.id.etBio);
        tvSyncStatus = findViewById(R.id.tvSyncStatus);
        progressBar = findViewById(R.id.progressBar);
        btnSaveSync = findViewById(R.id.btnSaveSync);
    }

    private void loadProfileData() {
        currentProfile = repository.getLocalProfile();
        etFullName.setText(currentProfile.getFullName());
        etJobTitle.setText(currentProfile.getJobTitle());
        etEmail.setText(currentProfile.getEmail());
        etPhone.setText(currentProfile.getPhoneNumber());
        etBio.setText(currentProfile.getBio());

        updateSyncStatusUI();
    }

    private void updateSyncStatusUI() {
        if (currentProfile.getLastSyncedTimestamp() > 0) {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());
            String formattedDate = sdf.format(new Date(currentProfile.getLastSyncedTimestamp()));
            tvSyncStatus.setText("Status: Synced at " + formattedDate);
        } else {
            tvSyncStatus.setText("Status: Not Synced Yet");
        }
    }

    private void saveAndSyncProfile() {
        String name = etFullName.getText().toString().trim();
        String email = etEmail.getText().toString().trim();

        if (name.isEmpty()) {
            etFullName.setError("Name is required");
            return;
        }

        if (email.isEmpty()) {
            etEmail.setError("Email is required");
            return;
        }

        currentProfile.setFullName(name);
        currentProfile.setJobTitle(etJobTitle.getText().toString().trim());
        currentProfile.setEmail(email);
        currentProfile.setPhoneNumber(etPhone.getText().toString().trim());
        currentProfile.setBio(etBio.getText().toString().trim());

        // Save locally first
        repository.saveLocalProfile(currentProfile);

        // UI progress feedback
        progressBar.setVisibility(View.VISIBLE);
        btnSaveSync.setEnabled(false);
        tvSyncStatus.setText("Status: Syncing with cloud server...");

        // Perform async cloud sync
        ApiService.syncProfile(currentProfile, new ApiService.SyncCallback() {
            @Override
            public void onSuccess(UserProfile updatedProfile) {
                runOnUiThread(() -> {
                    progressBar.setVisibility(View.GONE);
                    btnSaveSync.setEnabled(true);
                    currentProfile = updatedProfile;
                    repository.saveLocalProfile(currentProfile);
                    updateSyncStatusUI();
                    Toast.makeText(MainActivity.this, "Profile synced successfully!", Toast.LENGTH_SHORT).show();
                });
            }

            @Override
            public void onError(String errorMessage) {
                runOnUiThread(() -> {
                    progressBar.setVisibility(View.GONE);
                    btnSaveSync.setEnabled(true);
                    tvSyncStatus.setText("Status: Sync Failed - " + errorMessage);
                    Toast.makeText(MainActivity.this, "Sync failed: " + errorMessage, Toast.LENGTH_LONG).show();
                });
            }
        });
    }
}
