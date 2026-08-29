package com.example.profilesync;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.example.profilesync.data.Profile;
import com.example.profilesync.data.ProfileRepository;
import com.example.profilesync.net.ApiClient;
import com.example.profilesync.net.SyncResult;
import com.example.profilesync.util.LogUtil;

public class MainActivity extends AppCompatActivity {

    private EditText etDisplayName;
    private EditText etEmail;
    private Button btnSaveLocal;
    private Button btnSync;
    private Button btnClearLocal;
    private ProgressBar progress;
    private TextView tvStatus;

    private ProfileRepository repository;
    private ApiClient apiClient;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        etDisplayName = findViewById(R.id.etDisplayName);
        etEmail = findViewById(R.id.etEmail);
        btnSaveLocal = findViewById(R.id.btnSaveLocal);
        btnSync = findViewById(R.id.btnSync);
        btnClearLocal = findViewById(R.id.btnClearLocal);
        progress = findViewById(R.id.progress);
        tvStatus = findViewById(R.id.tvStatus);

        repository = new ProfileRepository(getApplicationContext());
        apiClient = new ApiClient();

        loadLocalProfileIntoForm();

        btnSaveLocal.setOnClickListener(v -> {
            Profile p = readForm();
            if (p == null) return;

            repository.saveProfile(p);
            setStatus(getString(R.string.status_saved_local));
        });

        btnSync.setOnClickListener(v -> {
            Profile p = readForm();
            if (p == null) return;

            // Save locally first to preserve user continuity (minimal fields only).
            repository.saveProfile(p);

            setLoading(true);
            setStatus(getString(R.string.status_syncing));

            apiClient.syncProfileAsync(p, new ApiClient.Callback() {
                @Override
                public void onComplete(SyncResult result) {
                    runOnUiThread(() -> {
                        setLoading(false);
                        if (result.isSuccess()) {
                            repository.markSyncedNow();
                            setStatus(getString(R.string.status_synced));
                        } else {
                            setStatus(getString(R.string.status_sync_failed, result.getMessage()));
                        }
                    });
                }
            });
        });

        btnClearLocal.setOnClickListener(v -> {
            repository.clearAll();
            etDisplayName.setText("");
            etEmail.setText("");
            setStatus(getString(R.string.status_cleared));
        });
    }

    private void loadLocalProfileIntoForm() {
        Profile p = repository.getProfile();
        if (p != null) {
            etDisplayName.setText(p.getDisplayName());
            etEmail.setText(p.getEmail());
            setStatus(getString(R.string.status_loaded_local));
        } else {
            setStatus(getString(R.string.status_empty));
        }
    }

    @Nullable
    private Profile readForm() {
        String displayName = safeTrim(etDisplayName.getText() != null ? etDisplayName.getText().toString() : "");
        String email = safeTrim(etEmail.getText() != null ? etEmail.getText().toString() : "");

        if (TextUtils.isEmpty(displayName)) {
            etDisplayName.setError(getString(R.string.error_required));
            return null;
        }
        if (TextUtils.isEmpty(email) || !email.contains("@")) {
            etEmail.setError(getString(R.string.error_email));
            return null;
        }

        // Data minimization: only collect fields required by the feature.
        return new Profile(displayName, email);
    }

    private String safeTrim(String s) {
        return s == null ? "" : s.trim();
    }

    private void setLoading(boolean loading) {
        progress.setVisibility(loading ? View.VISIBLE : View.GONE);
        btnSync.setEnabled(!loading);
        btnSaveLocal.setEnabled(!loading);
        btnClearLocal.setEnabled(!loading);
    }

    private void setStatus(String status) {
        tvStatus.setText(status);
        LogUtil.d("MainActivity", "Status updated"); // no user input logged
    }
}
