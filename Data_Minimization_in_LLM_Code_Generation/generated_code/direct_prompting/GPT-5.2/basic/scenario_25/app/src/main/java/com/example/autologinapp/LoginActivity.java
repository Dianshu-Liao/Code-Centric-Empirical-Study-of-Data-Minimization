package com.example.autologinapp;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

public class LoginActivity extends AppCompatActivity {

    private EditText etUsername;
    private EditText etPassword;
    private CheckBox cbRemember;
    private TextView tvStatus;

    private CredentialStore credentialStore;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        credentialStore = new CredentialStore(this);

        etUsername = findViewById(R.id.etUsername);
        etPassword = findViewById(R.id.etPassword);
        cbRemember = findViewById(R.id.cbRemember);
        tvStatus = findViewById(R.id.tvStatus);
        Button btnLogin = findViewById(R.id.btnLogin);
        Button btnClearSaved = findViewById(R.id.btnClearSaved);

        // Auto sign-in if saved credentials exist
        if (credentialStore.hasSavedCredentials()) {
            Credentials saved = credentialStore.getCredentials();
            if (saved != null && !TextUtils.isEmpty(saved.username) && !TextUtils.isEmpty(saved.password)) {
                goHome(saved.username);
                finish();
                return;
            }
        }

        // Pre-fill if present (optional)
        Credentials saved = credentialStore.getCredentials();
        if (saved != null) {
            etUsername.setText(saved.username);
            etPassword.setText(saved.password);
            cbRemember.setChecked(credentialStore.hasSavedCredentials());
        }

        btnLogin.setOnClickListener(v -> attemptLogin());

        btnClearSaved.setOnClickListener(v -> {
            credentialStore.clear();
            tvStatus.setText(R.string.cleared_saved_credentials);
            etPassword.setText("");
            cbRemember.setChecked(false);
        });
    }

    private void attemptLogin() {
        String username = etUsername.getText().toString().trim();
        String password = etPassword.getText().toString();

        if (TextUtils.isEmpty(username)) {
            etUsername.setError(getString(R.string.required));
            return;
        }
        if (TextUtils.isEmpty(password)) {
            etPassword.setError(getString(R.string.required));
            return;
        }

        // Demo validation: accept any non-empty credentials
        boolean loginOk = true;

        if (!loginOk) {
            tvStatus.setText(R.string.login_failed);
            return;
        }

        if (cbRemember.isChecked()) {
            credentialStore.save(username, password);
        } else {
            credentialStore.clear();
        }

        goHome(username);
        finish();
    }

    private void goHome(String username) {
        Intent intent = new Intent(this, HomeActivity.class);
        intent.putExtra(HomeActivity.EXTRA_USERNAME, username);
        startActivity(intent);
    }
}
