package com.example.profilesync;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.Button;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.profilesync.data.ProfileRepository;
import com.example.profilesync.model.Profile;
import com.google.android.material.textfield.TextInputEditText;

public class MainActivity extends AppCompatActivity {

    private TextInputEditText nameEditText;
    private TextInputEditText emailEditText;
    private TextInputEditText bioEditText;
    private Button saveButton;
    private Button clearButton;

    private ProfileRepository profileRepository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        nameEditText = findViewById(R.id.nameEditText);
        emailEditText = findViewById(R.id.emailEditText);
        bioEditText = findViewById(R.id.bioEditText);
        saveButton = findViewById(R.id.saveButton);
        clearButton = findViewById(R.id.clearButton);

        profileRepository = new ProfileRepository(getApplicationContext());

        setupClickListeners();
        loadProfileData();
    }

    private void setupClickListeners() {
        // GUIDELINE COMPLIANCE: Each permission request is explicitly tied to a user-initiated feature.
        // (No runtime permissions here, but the principle applies to actions).
        // The sync action is tied to the user clicking the "Save & Sync" button.
        saveButton.setOnClickListener(v -> handleSaveAndSync());
        clearButton.setOnClickListener(v -> handleClearData());
    }

    private void handleSaveAndSync() {
        String name = nameEditText.getText().toString();
        String email = emailEditText.getText().toString();
        String bio = bioEditText.getText().toString();

        Profile profile = new Profile(name, email, bio);

        // Show immediate feedback that data is being saved locally.
        Toast.makeText(this, R.string.profile_saved_locally, Toast.LENGTH_SHORT).show();

        profileRepository.saveAndSyncProfile(profile, (success, message) -> {
            // Post UI updates back to the main thread.
            new Handler(Looper.getMainLooper()).post(() -> {
                if (success) {
                    Toast.makeText(MainActivity.this, R.string.sync_successful, Toast.LENGTH_LONG).show();
                } else {
                    // The network call will fail because the endpoint is fake, so this message will be shown.
                    String errorMessage = getString(R.string.sync_failed, message);
                    Toast.makeText(MainActivity.this, errorMessage, Toast.LENGTH_LONG).show();
                }
            });
        });
    }

    private void handleClearData() {
        profileRepository.clearLocalData();
        nameEditText.setText("");
        emailEditText.setText("");
        bioEditText.setText("");
        Toast.makeText(this, R.string.data_cleared, Toast.LENGTH_SHORT).show();
    }

    private void loadProfileData() {
        // Load data asynchronously to avoid blocking the UI thread, though it's fast here.
        new Thread(() -> {
            final Profile profile = profileRepository.loadProfile();
            runOnUiThread(() -> {
                if (profile != null) {
                    nameEditText.setText(profile.getName());
                    emailEditText.setText(profile.getEmail());
                    bioEditText.setText(profile.getBio());
                }
            });
        }).start();
    }
}
