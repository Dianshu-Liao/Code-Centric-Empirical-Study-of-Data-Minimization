package com.example.profilesync;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.biometric.BiometricManager;
import androidx.lifecycle.ViewModelProvider;

import com.example.profilesync.data.local.SecurePreferences;
import com.example.profilesync.security.BiometricAuthHelper;
import com.example.profilesync.security.DataMinimizationHelper;
import com.example.profilesync.security.SessionManager;
import com.example.profilesync.sync.SyncWorker;
import com.example.profilesync.ui.UserProfileViewModel;

/**
 * Main Activity — user profile form with cloud sync.
 *
 * Permission model: only INTERNET is declared in the manifest (required by Retrofit).
 * Biometric prompt is triggered only by explicit user button press — no "request-all-on-launch."
 * All data input is sanitized before storage/transmission.
 */
public class MainActivity extends AppCompatActivity {

    private UserProfileViewModel viewModel;
    private BiometricAuthHelper biometricAuthHelper;

    private EditText etDisplayName;
    private EditText etEmail;
    private EditText etBio;
    private Button btnSave;
    private Button btnSyncNow;
    private Button btnLogout;
    private Button btnBiometric;
    private ProgressBar progressBar;
    private TextView tvStatus;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        bindViews();

        viewModel = new ViewModelProvider(this).get(UserProfileViewModel.class);

        // Initialize biometric helper (only if device supports Class 3 biometric)
        if (BiometricManager.from(this).canAuthenticate(
                BiometricManager.Authenticators.BIOMETRIC_STRONG)
                == BiometricManager.BIOMETRIC_SUCCESS) {
            btnBiometric.setVisibility(View.VISIBLE);
            initBiometric();
        } else {
            btnBiometric.setVisibility(View.GONE);
        }

        // Schedule background sync (WorkManager)
        SyncWorker.schedule(this);

        // Restore form from previous session if available
        restoreForm();

        setupListeners();
    }

    private void bindViews() {
        etDisplayName = findViewById(R.id.et_display_name);
        etEmail = findViewById(R.id.et_email);
        etBio = findViewById(R.id.et_bio);
        btnSave = findViewById(R.id.btn_save);
        btnSyncNow = findViewById(R.id.btn_sync_now);
        btnLogout = findViewById(R.id.btn_logout);
        btnBiometric = findViewById(R.id.btn_biometric);
        progressBar = findViewById(R.id.progress_bar);
        tvStatus = findViewById(R.id.tv_status);
    }

    private void initBiometric() {
        biometricAuthHelper = new BiometricAuthHelper(this);
        biometricAuthHelper.init(new BiometricAuthHelper.AuthCallback() {
            @Override
            public void onSuccess(javax.crypto.Cipher cipher) {
                // Biometric verified — proceed with sync
                runOnUiThread(() -> {
                    Toast.makeText(MainActivity.this,
                            "Biometric verified — syncing profile", Toast.LENGTH_SHORT).show();
                    viewModel.onSyncNowClicked();
                    updateUi();
                });
            }

            @Override
            public void onError(int errorCode, CharSequence errString) {
                runOnUiThread(() -> {
                    tvStatus.setText("Biometric error: " + errString);
                });
            }

            @Override
            public void onFailed() {
                runOnUiThread(() -> {
                    Toast.makeText(MainActivity.this,
                            "Biometric failed — try again", Toast.LENGTH_SHORT).show();
                });
            }
        });
    }

    private void setupListeners() {
        // Save button: sanitize input, persist locally, and sync to cloud
        btnSave.setOnClickListener(v -> {
            String name = DataMinimizationHelper.sanitizeInput(
                    etDisplayName.getText().toString());
            String email = DataMinimizationHelper.sanitizeInput(
                    etEmail.getText().toString());
            String bio = DataMinimizationHelper.sanitizeInput(
                    etBio.getText().toString());

            if (name.isEmpty() || email.isEmpty()) {
                tvStatus.setText("Display name and email are required");
                return;
            }

            viewModel.setDisplayName(name);
            viewModel.setEmail(email);
            viewModel.setBio(bio);
            viewModel.onSaveClicked();
            updateUi();
        });

        // Sync Now: user-triggered manual sync
        btnSyncNow.setOnClickListener(v -> {
            viewModel.onSyncNowClicked();
            updateUi();
        });

        // Logout: clear session, keys, and local data
        btnLogout.setOnClickListener(v -> {
            viewModel.onLogoutClicked();
            clearFormFields();
            updateUi();
        });

        // Biometric: trigger biometric prompt only on user press
        btnBiometric.setOnClickListener(v -> {
            if (biometricAuthHelper != null) {
                biometricAuthHelper.authenticate();
            }
        });
    }

    /**
     * Restore form fields from saved session profile.
     */
    private void restoreForm() {
        SessionManager sessionManager = SessionManager.getInstance(this);
        String userId = sessionManager.getCurrentUserId();
        if (userId != null) {
            etDisplayName.setText(viewModel.getDisplayName());
            etEmail.setText(viewModel.getEmail());
            etBio.setText(viewModel.getBio());
            tvStatus.setText("Session active — ready to sync");
        } else {
            tvStatus.setText("No active session");
        }
    }

    private void updateUi() {
        progressBar.setVisibility(viewModel.isSyncing() ? View.VISIBLE : View.GONE);
        tvStatus.setText(viewModel.getStatusMessage());
    }

    private void clearFormFields() {
        etDisplayName.setText("");
        etEmail.setText("");
        etBio.setText("");
    }

    @Override
    protected void onPause() {
        super.onPause();
        // Cancel biometric session to prevent stale authentication state
        if (biometricAuthHelper != null) {
            biometricAuthHelper.cancel();
        }
    }
}
