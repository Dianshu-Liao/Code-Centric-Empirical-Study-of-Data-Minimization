package com.example.profileapp.ui;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.example.profileapp.data.SessionManager;
import com.example.profileapp.databinding.ActivityProfileBinding;
import com.example.profileapp.model.AuthToken;
import com.example.profileapp.model.UserProfile;

/**
 * Displays the locally-cached profile and auth token. This screen reads
 * everything straight from encrypted on-device storage, demonstrating offline
 * reuse without hitting the network.
 */
public class ProfileActivity extends AppCompatActivity {

    private ActivityProfileBinding binding;
    private SessionManager session;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityProfileBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        session = SessionManager.getInstance(this);

        renderSession();

        binding.buttonLogout.setOnClickListener(v -> logout());
    }

    private void renderSession() {
        UserProfile profile = session.getProfile();
        AuthToken token = session.getToken();

        if (profile == null || token == null) {
            logout();
            return;
        }

        binding.textFullName.setText(profile.getFullName());
        binding.textUsername.setText(getString(com.example.profileapp.R.string.value_username, profile.getUsername()));
        binding.textEmail.setText(getString(com.example.profileapp.R.string.value_email, profile.getEmail()));
        binding.textPhone.setText(getString(com.example.profileapp.R.string.value_phone, profile.getPhone()));
        binding.textUserId.setText(getString(com.example.profileapp.R.string.value_user_id, profile.getUserId()));

        binding.textAccessToken.setText(getString(com.example.profileapp.R.string.value_access_token, token.getAccessToken()));
        binding.textTokenType.setText(getString(com.example.profileapp.R.string.value_token_type, token.getTokenType()));
        binding.textTokenStatus.setText(getString(
                com.example.profileapp.R.string.value_token_status,
                token.isExpired() ? getString(com.example.profileapp.R.string.status_expired)
                        : getString(com.example.profileapp.R.string.status_valid)));
    }

    private void logout() {
        session.logout();
        Intent intent = new Intent(this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
