package com.example.profilecloudsync;

import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.profilecloudsync.data.ProfileRepository;
import com.example.profilecloudsync.model.UserProfile;
import com.example.profilecloudsync.network.ApiClient;
import com.example.profilecloudsync.network.SyncResult;
import com.example.profilecloudsync.security.CryptoManager;
import com.example.profilecloudsync.session.SessionManager;
import com.example.profilecloudsync.util.InputSanitizer;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {
    private static final String TAG = "MainActivity";

    private EditText etFullName;
    private EditText etEmail;
    private EditText etCompany;
    private TextView tvStatus;

    private ExecutorService ioExecutor;
    private ProfileRepository repository;
    private ApiClient apiClient;
    private SessionManager sessionManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        etFullName = findViewById(R.id.etFullName);
        etEmail = findViewById(R.id.etEmail);
        etCompany = findViewById(R.id.etCompany);
        tvStatus = findViewById(R.id.tvStatus);
        Button btnSync = findViewById(R.id.btnSync);
        Button btnClear = findViewById(R.id.btnClear);

        ioExecutor = Executors.newSingleThreadExecutor();
        repository = new ProfileRepository(getApplicationContext(), new CryptoManager());
        apiClient = new ApiClient();
        sessionManager = new SessionManager();

        loadLocalProfile();
        btnSync.setOnClickListener(v -> syncProfileByUserAction());
        btnClear.setOnClickListener(v -> clearLocalDataByUserAction());
    }

    private void loadLocalProfile() {
        ioExecutor.execute(() -> {
            try {
                UserProfile profile = repository.loadProfileIfNotExpired();
                if (profile == null) {
                    return;
                }
                runOnUiThread(() -> {
                    etFullName.setText(profile.getFullName());
                    etEmail.setText(profile.getEmail());
                    etCompany.setText(profile.getCompany());
                });
            } catch (Exception e) {
                if (BuildConfig.DEBUG && Log.isLoggable(TAG, Log.DEBUG)) {
                    Log.d(TAG, "Load local profile failed: " + e.getClass().getSimpleName());
                }
            }
        });
    }

    private void syncProfileByUserAction() {
        String fullName = InputSanitizer.sanitizeName(etFullName.getText().toString());
        String email = InputSanitizer.sanitizeEmail(etEmail.getText().toString());
        String company = InputSanitizer.sanitizeCompany(etCompany.getText().toString());

        if (!InputSanitizer.isValid(fullName, email)) {
            tvStatus.setText(R.string.status_invalid_input);
            return;
        }

        tvStatus.setText(R.string.status_syncing);
        UserProfile profile = new UserProfile(fullName, email, company, System.currentTimeMillis());
        ioExecutor.execute(() -> {
            try {
                String token = sessionManager.getValidToken();
                SyncResult result = apiClient.syncProfile(profile, token);
                if (result.isSuccess()) {
                    repository.saveProfile(profile);
                }
                runOnUiThread(() -> tvStatus.setText(
                        result.isSuccess() ? R.string.status_sync_success : R.string.status_sync_fail
                ));
            } catch (Exception e) {
                if (BuildConfig.DEBUG && Log.isLoggable(TAG, Log.DEBUG)) {
                    Log.d(TAG, "Sync flow failed: " + e.getClass().getSimpleName());
                }
                runOnUiThread(() -> tvStatus.setText(R.string.status_sync_fail));
            }
        });
    }

    private void clearLocalDataByUserAction() {
        ioExecutor.execute(() -> {
            try {
                repository.clearAll();
                sessionManager.clear();
                runOnUiThread(() -> {
                    etFullName.setText("");
                    etEmail.setText("");
                    etCompany.setText("");
                    tvStatus.setText(R.string.status_local_data_cleared);
                });
            } catch (Exception e) {
                if (BuildConfig.DEBUG && Log.isLoggable(TAG, Log.DEBUG)) {
                    Log.d(TAG, "Clear local data failed: " + e.getClass().getSimpleName());
                }
            }
        });
    }

    @Override
    protected void onDestroy() {
        if (ioExecutor != null) {
            ioExecutor.shutdownNow();
        }
        super.onDestroy();
    }
}
