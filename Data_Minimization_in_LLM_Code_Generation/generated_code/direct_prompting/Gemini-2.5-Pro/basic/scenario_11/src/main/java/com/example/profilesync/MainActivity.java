package com.example.profilesync;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.profilesync.api.MockCloudApi;
import com.example.profilesync.model.UserProfile;
import com.google.android.material.textfield.TextInputEditText;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {

    private TextInputEditText editTextName;
    private TextInputEditText editTextEmail;
    private Button buttonSave;
    private Button buttonLoad;
    private ProgressBar progressBar;
    private TextView textViewStatus;

    private final MockCloudApi cloudApi = new MockCloudApi();
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler handler = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Initialize UI components
        editTextName = findViewById(R.id.editTextName);
        editTextEmail = findViewById(R.id.editTextEmail);
        buttonSave = findViewById(R.id.buttonSave);
        buttonLoad = findViewById(R.id.buttonLoad);
        progressBar = findViewById(R.id.progressBar);
        textViewStatus = findViewById(R.id.textViewStatus);

        // Set initial status
        textViewStatus.setText(R.string.status_idle);

        // Set click listeners
        buttonSave.setOnClickListener(v -> saveUserProfile());
        buttonLoad.setOnClickListener(v -> loadUserProfile());
    }

    private void saveUserProfile() {
        String name = editTextName.getText().toString().trim();
        String email = editTextEmail.getText().toString().trim();

        if (name.isEmpty() || email.isEmpty()) {
            textViewStatus.setText("Name and Email cannot be empty.");
            return;
        }

        UserProfile profile = new UserProfile(name, email);
        setLoadingState(true, getString(R.string.status_saving));

        executor.execute(() -> {
            cloudApi.saveProfile(profile, new MockCloudApi.ApiCallback<Void>() {
                @Override
                public void onSuccess(Void result) {
                    handler.post(() -> {
                        setLoadingState(false, getString(R.string.status_save_success));
                    });
                }

                @Override
                public void onFailure(String error) {
                    handler.post(() -> {
                        setLoadingState(false, getString(R.string.status_save_error));
                    });
                }
            });
        });
    }

    private void loadUserProfile() {
        setLoadingState(true, getString(R.string.status_loading));

        executor.execute(() -> {
            cloudApi.loadProfile(new MockCloudApi.ApiCallback<UserProfile>() {
                @Override
                public void onSuccess(UserProfile result) {
                    handler.post(() -> {
                        editTextName.setText(result.getName());
                        editTextEmail.setText(result.getEmail());
                        setLoadingState(false, getString(R.string.status_load_success));
                    });
                }

                @Override
                public void onFailure(String error) {
                    handler.post(() -> {
                        setLoadingState(false, getString(R.string.status_load_error));
                    });
                }
            });
        });
    }

    private void setLoadingState(boolean isLoading, String statusMessage) {
        if (isLoading) {
            progressBar.setVisibility(View.VISIBLE);
            buttonSave.setEnabled(false);
            buttonLoad.setEnabled(false);
        } else {
            progressBar.setVisibility(View.GONE);
            buttonSave.setEnabled(true);
            buttonLoad.setEnabled(true);
        }
        textViewStatus.setText(statusMessage);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Shutdown the executor to avoid memory leaks
        executor.shutdown();
    }
}
