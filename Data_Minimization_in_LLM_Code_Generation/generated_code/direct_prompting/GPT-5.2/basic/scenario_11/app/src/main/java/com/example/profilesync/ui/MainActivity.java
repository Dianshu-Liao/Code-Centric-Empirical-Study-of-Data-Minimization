package com.example.profilesync.ui;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.example.profilesync.R;
import com.example.profilesync.data.ProfileRepository;
import com.example.profilesync.model.UserProfile;

public class MainActivity extends AppCompatActivity {

    private EditText etName;
    private EditText etEmail;
    private EditText etPhone;
    private EditText etBio;
    private Button btnLoad;
    private Button btnSave;
    private ProgressBar progress;
    private TextView tvStatus;

    private ProfileRepository repository;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        repository = new ProfileRepository(getApplicationContext());

        etName = findViewById(R.id.etName);
        etEmail = findViewById(R.id.etEmail);
        etPhone = findViewById(R.id.etPhone);
        etBio = findViewById(R.id.etBio);
        btnLoad = findViewById(R.id.btnLoad);
        btnSave = findViewById(R.id.btnSave);
        progress = findViewById(R.id.progress);
        tvStatus = findViewById(R.id.tvStatus);

        btnLoad.setOnClickListener(v -> loadFromCloud());
        btnSave.setOnClickListener(v -> saveToCloud());

        // Load cached profile immediately, then refresh from cloud.
        UserProfile cached = repository.getCachedProfile();
        if (cached != null) {
            bindProfile(cached);
            setStatus("Loaded cached profile.");
        } else {
            setStatus("No cached profile.");
        }
        loadFromCloud();
    }

    private void loadFromCloud() {
        setLoading(true);
        setStatus("Loading from cloud...");

        repository.fetchProfile(new ProfileRepository.Callback<UserProfile>() {
            @Override
            public void onSuccess(UserProfile result) {
                mainHandler.post(() -> {
                    setLoading(false);
                    bindProfile(result);
                    setStatus("Loaded from cloud.");
                });
            }

            @Override
            public void onError(String message, @Nullable Throwable t) {
                mainHandler.post(() -> {
                    setLoading(false);
                    setStatus("Load failed: " + message);
                });
            }
        });
    }

    private void saveToCloud() {
        UserProfile profile = readProfileFromForm();
        if (profile == null) return;

        setLoading(true);
        setStatus("Saving to cloud...");

        repository.updateProfile(profile, new ProfileRepository.Callback<UserProfile>() {
            @Override
            public void onSuccess(UserProfile result) {
                mainHandler.post(() -> {
                    setLoading(false);
                    bindProfile(result);
                    setStatus("Saved to cloud.");
                });
            }

            @Override
            public void onError(String message, @Nullable Throwable t) {
                mainHandler.post(() -> {
                    setLoading(false);
                    setStatus("Save failed: " + message);
                });
            }
        });
    }

    @Nullable
    private UserProfile readProfileFromForm() {
        String name = etName.getText().toString().trim();
        String email = etEmail.getText().toString().trim();
        String phone = etPhone.getText().toString().trim();
        String bio = etBio.getText().toString().trim();

        if (TextUtils.isEmpty(name)) {
            etName.setError("Required");
            etName.requestFocus();
            return null;
        }
        if (TextUtils.isEmpty(email) || !email.contains("@")) {
            etEmail.setError("Valid email required");
            etEmail.requestFocus();
            return null;
        }

        return new UserProfile(name, email, phone, bio, System.currentTimeMillis());
    }

    private void bindProfile(UserProfile p) {
        etName.setText(p.name);
        etEmail.setText(p.email);
        etPhone.setText(p.phone);
        etBio.setText(p.bio);
    }

    private void setLoading(boolean loading) {
        progress.setVisibility(loading ? View.VISIBLE : View.GONE);
        btnLoad.setEnabled(!loading);
        btnSave.setEnabled(!loading);
    }

    private void setStatus(String s) {
        tvStatus.setText(s);
    }
}
