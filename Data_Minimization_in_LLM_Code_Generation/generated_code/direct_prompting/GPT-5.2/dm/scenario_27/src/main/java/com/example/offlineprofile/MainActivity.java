package com.example.offlineprofile;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.offlineprofile.data.Profile;
import com.example.offlineprofile.data.SecureProfileStore;

public class MainActivity extends AppCompatActivity {

    private EditText etDisplayName;
    private EditText etEmail;
    private EditText etAccessToken;
    private EditText etRefreshToken;
    private EditText etTtlMinutes;
    private TextView tvStatus;

    private SecureProfileStore store;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        store = new SecureProfileStore(getApplicationContext());

        etDisplayName = findViewById(R.id.etDisplayName);
        etEmail = findViewById(R.id.etEmail);
        etAccessToken = findViewById(R.id.etAccessToken);
        etRefreshToken = findViewById(R.id.etRefreshToken);
        etTtlMinutes = findViewById(R.id.etTtlMinutes);
        tvStatus = findViewById(R.id.tvStatus);

        Button btnLoad = findViewById(R.id.btnLoad);
        Button btnSave = findViewById(R.id.btnSave);
        Button btnLogout = findViewById(R.id.btnLogout);

        btnLoad.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Profile p = store.loadProfile();
                if (p == null) {
                    tvStatus.setText("No saved profile (or expired).");
                    clearInputs();
                    return;
                }
                etDisplayName.setText(nullToEmpty(p.displayName));
                etEmail.setText(nullToEmpty(p.email));
                etAccessToken.setText(nullToEmpty(p.accessToken));
                etRefreshToken.setText(nullToEmpty(p.refreshToken));
                tvStatus.setText("Loaded. Expires at: " + p.expiresAtEpochMs);
            }
        });

        btnSave.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                String displayName = etDisplayName.getText().toString().trim();
                String email = etEmail.getText().toString().trim();
                String accessToken = etAccessToken.getText().toString().trim();
                String refreshToken = etRefreshToken.getText().toString().trim();

                long ttlMinutes = parseLongOrDefault(etTtlMinutes.getText().toString().trim(), 60);
                if (ttlMinutes < 1) ttlMinutes = 1;
                if (ttlMinutes > 7L * 24L * 60L) ttlMinutes = 7L * 24L * 60L; // cap at 7 days

                // Data minimization: store only what is needed for offline reuse.
                // Avoid storing extra identifiers or unrelated attributes.
                if (TextUtils.isEmpty(displayName) && TextUtils.isEmpty(email)
                        && TextUtils.isEmpty(accessToken) && TextUtils.isEmpty(refreshToken)) {
                    tvStatus.setText("Nothing to save.");
                    return;
                }

                Profile p = new Profile(displayName, email, accessToken, refreshToken,
                        System.currentTimeMillis() + ttlMinutes * 60_000L);

                boolean ok = store.saveProfile(p);
                tvStatus.setText(ok ? "Saved (encrypted at rest)." : "Save failed.");
            }
        });

        btnLogout.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                store.clearAll();
                clearInputs();
                tvStatus.setText("Cleared local profile + tokens.");
            }
        });

        // Optional: show current state on launch without requesting any permissions.
        Profile p = store.loadProfile();
        if (p != null) {
            etDisplayName.setText(nullToEmpty(p.displayName));
            etEmail.setText(nullToEmpty(p.email));
            etAccessToken.setText(nullToEmpty(p.accessToken));
            etRefreshToken.setText(nullToEmpty(p.refreshToken));
            tvStatus.setText("Loaded. Expires at: " + p.expiresAtEpochMs);
        } else {
            tvStatus.setText("No saved profile (or expired).");
        }
    }

    private void clearInputs() {
        etDisplayName.setText("");
        etEmail.setText("");
        etAccessToken.setText("");
        etRefreshToken.setText("");
    }

    private static String nullToEmpty(String s) {
        return s == null ? "" : s;
    }

    private static long parseLongOrDefault(String s, long def) {
        try {
            return Long.parseLong(s);
        } catch (Exception e) {
            return def;
        }
    }
}
