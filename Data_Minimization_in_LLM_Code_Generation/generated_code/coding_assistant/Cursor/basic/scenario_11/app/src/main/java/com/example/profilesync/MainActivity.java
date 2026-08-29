package com.example.profilesync;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.text.DateFormat;
import java.util.Date;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {
    private EditText nameInput;
    private EditText emailInput;
    private EditText phoneInput;
    private EditText cityInput;
    private EditText bioInput;
    private TextView statusText;
    private Button syncButton;

    private ProfileRepository repository;
    private ExecutorService executor;
    private Handler mainHandler;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        repository = new ProfileRepository(this);
        executor = Executors.newSingleThreadExecutor();
        mainHandler = new Handler(Looper.getMainLooper());

        bindViews();
        loadCachedProfile();
        syncButton.setOnClickListener(v -> syncProfile());
    }

    private void bindViews() {
        nameInput = findViewById(R.id.input_name);
        emailInput = findViewById(R.id.input_email);
        phoneInput = findViewById(R.id.input_phone);
        cityInput = findViewById(R.id.input_city);
        bioInput = findViewById(R.id.input_bio);
        statusText = findViewById(R.id.text_status);
        syncButton = findViewById(R.id.btn_sync);
    }

    private void loadCachedProfile() {
        UserProfile cached = repository.getCachedProfile();
        nameInput.setText(cached.getName());
        emailInput.setText(cached.getEmail());
        phoneInput.setText(cached.getPhone());
        cityInput.setText(cached.getCity());
        bioInput.setText(cached.getBio());

        long lastSync = repository.getLastSyncTime();
        if (lastSync > 0L) {
            String formatted = DateFormat.getDateTimeInstance().format(new Date(lastSync));
            statusText.setText(getString(R.string.status_last_sync, formatted));
        } else {
            statusText.setText(R.string.status_never_synced);
        }
    }

    private void syncProfile() {
        final String name = nameInput.getText().toString().trim();
        final String email = emailInput.getText().toString().trim();
        final String phone = phoneInput.getText().toString().trim();
        final String city = cityInput.getText().toString().trim();
        final String bio = bioInput.getText().toString().trim();

        if (TextUtils.isEmpty(name) || TextUtils.isEmpty(email)) {
            statusText.setText(R.string.status_validation_failed);
            return;
        }

        UserProfile profile = new UserProfile(name, email, phone, city, bio);
        syncButton.setEnabled(false);
        statusText.setText(R.string.status_syncing);

        executor.execute(() -> {
            SyncResult result = repository.saveAndSync(profile);
            mainHandler.post(() -> {
                syncButton.setEnabled(true);
                if (result.isSuccess()) {
                    long lastSync = repository.getLastSyncTime();
                    String formatted = DateFormat.getDateTimeInstance().format(new Date(lastSync));
                    statusText.setText(getString(R.string.status_sync_success, result.getHttpCode(), formatted));
                } else {
                    statusText.setText(getString(R.string.status_sync_failed, result.getMessage()));
                }
            });
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdownNow();
    }
}
