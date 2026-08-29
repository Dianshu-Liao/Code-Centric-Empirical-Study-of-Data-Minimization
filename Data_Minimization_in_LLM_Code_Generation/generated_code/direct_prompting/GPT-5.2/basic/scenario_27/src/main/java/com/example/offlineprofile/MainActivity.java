package com.example.offlineprofile;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.offlineprofile.data.AuthToken;
import com.example.offlineprofile.data.Profile;
import com.example.offlineprofile.data.SecureStorage;

public class MainActivity extends AppCompatActivity {

    private EditText etName;
    private EditText etEmail;
    private EditText etUserId;
    private EditText etAccessToken;
    private EditText etRefreshToken;

    private TextView tvStatus;

    private SecureStorage storage;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        storage = new SecureStorage(getApplicationContext());

        etName = findViewById(R.id.etName);
        etEmail = findViewById(R.id.etEmail);
        etUserId = findViewById(R.id.etUserId);
        etAccessToken = findViewById(R.id.etAccessToken);
        etRefreshToken = findViewById(R.id.etRefreshToken);

        tvStatus = findViewById(R.id.tvStatus);

        Button btnSave = findViewById(R.id.btnSave);
        Button btnLoad = findViewById(R.id.btnLoad);
        Button btnClear = findViewById(R.id.btnClear);

        btnSave.setOnClickListener(v -> save());
        btnLoad.setOnClickListener(v -> load());
        btnClear.setOnClickListener(v -> clear());

        load();
    }

    private void save() {
        String name = etName.getText().toString().trim();
        String email = etEmail.getText().toString().trim();
        String userId = etUserId.getText().toString().trim();
        String access = etAccessToken.getText().toString().trim();
        String refresh = etRefreshToken.getText().toString().trim();

        if (TextUtils.isEmpty(userId)) {
            tvStatus.setText("User ID is required.");
            return;
        }

        Profile profile = new Profile(userId, name, email);
        AuthToken token = new AuthToken(access, refresh, System.currentTimeMillis());

        boolean okProfile = storage.saveProfile(profile);
        boolean okToken = storage.saveAuthToken(token);

        tvStatus.setText((okProfile && okToken) ? "Saved locally." : "Save failed.");
    }

    private void load() {
        Profile profile = storage.loadProfile();
        AuthToken token = storage.loadAuthToken();

        if (profile != null) {
            etUserId.setText(profile.userId);
            etName.setText(profile.name);
            etEmail.setText(profile.email);
        } else {
            etUserId.setText("");
            etName.setText("");
            etEmail.setText("");
        }

        if (token != null) {
            etAccessToken.setText(token.accessToken);
            etRefreshToken.setText(token.refreshToken);
        } else {
            etAccessToken.setText("");
            etRefreshToken.setText("");
        }

        tvStatus.setText(buildStatus(profile, token));
    }

    private String buildStatus(Profile profile, AuthToken token) {
        StringBuilder sb = new StringBuilder();
        sb.append("Profile: ").append(profile != null ? "present" : "missing");
        sb.append(" | Tokens: ").append(token != null ? "present" : "missing");
        if (token != null) {
            sb.append(" | SavedAt: ").append(token.savedAtEpochMs);
        }
        return sb.toString();
    }

    private void clear() {
        storage.clearAll();
        load();
        tvStatus.setText("Cleared local data.");
    }
}
