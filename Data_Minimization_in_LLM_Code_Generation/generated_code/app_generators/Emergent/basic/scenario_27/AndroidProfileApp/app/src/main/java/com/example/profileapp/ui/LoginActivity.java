package com.example.profileapp.ui;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.example.profileapp.auth.AuthService;
import com.example.profileapp.data.SessionManager;
import com.example.profileapp.databinding.ActivityLoginBinding;
import com.example.profileapp.model.AuthToken;
import com.example.profileapp.model.UserProfile;

/**
 * Collects credentials, authenticates, and persists the resulting profile and
 * tokens to encrypted storage so they can be reused offline.
 */
public class LoginActivity extends AppCompatActivity {

    private ActivityLoginBinding binding;
    private AuthService authService;
    private SessionManager session;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityLoginBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        authService = new AuthService();
        session = SessionManager.getInstance(this);

        binding.buttonLogin.setOnClickListener(v -> attemptLogin());
    }

    private void attemptLogin() {
        final String username = binding.inputUsername.getText().toString().trim();
        final String password = binding.inputPassword.getText().toString();

        setLoading(true);

        authService.login(username, password, new AuthService.Callback() {
            @Override
            public void onSuccess(UserProfile profile, AuthToken token) {
                session.saveSession(profile, token);
                setLoading(false);
                goToProfile();
            }

            @Override
            public void onError(String message) {
                setLoading(false);
                binding.textError.setText(message);
                binding.textError.setVisibility(android.view.View.VISIBLE);
            }
        });
    }

    private void goToProfile() {
        Intent intent = new Intent(this, ProfileActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private void setLoading(boolean loading) {
        binding.progressBar.setVisibility(loading ? android.view.View.VISIBLE : android.view.View.GONE);
        binding.buttonLogin.setEnabled(!loading);
        if (loading) {
            binding.textError.setVisibility(android.view.View.GONE);
        }
    }
}
