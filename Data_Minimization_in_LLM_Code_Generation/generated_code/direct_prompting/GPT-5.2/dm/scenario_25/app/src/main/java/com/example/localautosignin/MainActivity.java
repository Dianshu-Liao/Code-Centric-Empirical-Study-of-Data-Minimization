package com.example.localautosignin;

import android.os.Bundle;
import android.text.TextUtils;
import android.util.Patterns;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    private EditText etEmail;
    private EditText etPassword;
    private CheckBox cbRemember;
    private Button btnSignIn;
    private Button btnLogout;
    private TextView tvStatus;

    private CredentialStore credentialStore;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        credentialStore = new CredentialStore(getApplicationContext());

        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        cbRemember = findViewById(R.id.cbRemember);
        btnSignIn = findViewById(R.id.btnSignIn);
        btnLogout = findViewById(R.id.btnLogout);
        tvStatus = findViewById(R.id.tvStatus);

        btnSignIn.setOnClickListener(v -> onSignInClicked());
        btnLogout.setOnClickListener(v -> onLogoutClicked());

        // Auto sign-in: only if a non-expired session exists.
        Session session = credentialStore.getValidSession();
        if (session != null) {
            showSignedIn(session.getEmail());
        } else {
            showSignedOut();
        }
    }

    private void onSignInClicked() {
        String email = etEmail.getText() != null ? etEmail.getText().toString().trim() : "";
        String password = etPassword.getText() != null ? etPassword.getText().toString() : "";

        if (!isValidEmail(email)) {
            tvStatus.setText(R.string.error_invalid_email);
            return;
        }
        if (TextUtils.isEmpty(password)) {
            tvStatus.setText(R.string.error_empty_password);
            return;
        }

        // Demo "authentication": accept any non-empty password.
        // Data minimization: do not log credentials; do not store password.
        if (cbRemember.isChecked()) {
            credentialStore.saveSession(email);
        } else {
            credentialStore.clearSession();
        }

        // Clear password field immediately to minimize exposure in UI/memory.
        etPassword.setText("");

        showSignedIn(email);
    }

    private void onLogoutClicked() {
        credentialStore.clearSession();
        showSignedOut();
    }

    private void showSignedIn(String email) {
        tvStatus.setText(getString(R.string.signed_in_as, email));
        btnLogout.setVisibility(View.VISIBLE);
        btnSignIn.setVisibility(View.GONE);
        etEmail.setEnabled(false);
        etPassword.setEnabled(false);
        cbRemember.setEnabled(false);
    }

    private void showSignedOut() {
        tvStatus.setText(R.string.signed_out);
        btnLogout.setVisibility(View.GONE);
        btnSignIn.setVisibility(View.VISIBLE);
        etEmail.setEnabled(true);
        etPassword.setEnabled(true);
        cbRemember.setEnabled(true);

        // Pre-fill email only if a valid session exists; otherwise keep empty.
        Session session = credentialStore.getValidSession();
        if (session != null) {
            etEmail.setText(session.getEmail());
            cbRemember.setChecked(true);
        } else {
            etEmail.setText("");
            cbRemember.setChecked(false);
        }
        etPassword.setText("");
    }

    private boolean isValidEmail(String email) {
        return !TextUtils.isEmpty(email) && Patterns.EMAIL_ADDRESS.matcher(email).matches();
    }
}
