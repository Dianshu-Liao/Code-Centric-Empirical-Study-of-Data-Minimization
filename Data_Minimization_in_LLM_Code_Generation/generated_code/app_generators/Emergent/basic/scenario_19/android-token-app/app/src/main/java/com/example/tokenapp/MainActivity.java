package com.example.tokenapp;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.tokenapp.data.TokenStorage;
import com.example.tokenapp.network.model.UserProfile;
import com.example.tokenapp.repository.ProfileRepository;
import com.example.tokenapp.databinding.ActivityMainBinding;

public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;
    private TokenStorage tokenStorage;
    private ProfileRepository profileRepository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        tokenStorage = new TokenStorage(this);
        profileRepository = new ProfileRepository(tokenStorage);

        // Prefill the field if a token was already saved.
        String existing = tokenStorage.getToken();
        if (!TextUtils.isEmpty(existing)) {
            binding.tokenInput.setText(existing);
            binding.statusText.setText(R.string.status_token_loaded);
        }

        binding.saveTokenButton.setOnClickListener(v -> saveToken());
        binding.clearTokenButton.setOnClickListener(v -> clearToken());
        binding.fetchProfileButton.setOnClickListener(v -> fetchProfile());
    }

    private void saveToken() {
        String token = binding.tokenInput.getText() != null
                ? binding.tokenInput.getText().toString().trim()
                : "";

        if (TextUtils.isEmpty(token)) {
            Toast.makeText(this, R.string.error_empty_token, Toast.LENGTH_SHORT).show();
            return;
        }

        tokenStorage.saveToken(token);
        binding.statusText.setText(R.string.status_token_saved);
        Toast.makeText(this, R.string.status_token_saved, Toast.LENGTH_SHORT).show();
    }

    private void clearToken() {
        tokenStorage.clearToken();
        binding.tokenInput.setText("");
        binding.resultText.setText("");
        binding.statusText.setText(R.string.status_token_cleared);
    }

    private void fetchProfile() {
        binding.statusText.setText(R.string.status_loading);
        binding.progressBar.setVisibility(View.VISIBLE);
        binding.fetchProfileButton.setEnabled(false);

        profileRepository.fetchProfile(new ProfileRepository.ProfileCallback() {
            @Override
            public void onSuccess(UserProfile profile) {
                binding.progressBar.setVisibility(View.GONE);
                binding.fetchProfileButton.setEnabled(true);
                binding.statusText.setText(R.string.status_success);

                String result = "ID: " + profile.getId()
                        + "\nName: " + safe(profile.getName())
                        + "\nUsername: " + safe(profile.getUsername())
                        + "\nEmail: " + safe(profile.getEmail());
                binding.resultText.setText(result);
            }

            @Override
            public void onError(String message) {
                binding.progressBar.setVisibility(View.GONE);
                binding.fetchProfileButton.setEnabled(true);
                binding.statusText.setText(message);
                binding.resultText.setText("");
            }
        });
    }

    private String safe(String value) {
        return value == null ? "-" : value;
    }
}
