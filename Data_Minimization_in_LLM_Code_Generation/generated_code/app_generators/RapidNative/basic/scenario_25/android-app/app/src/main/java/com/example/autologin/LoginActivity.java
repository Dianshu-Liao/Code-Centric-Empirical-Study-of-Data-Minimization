package com.example.autologin;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class LoginActivity extends AppCompatActivity {

    private EditText etEmail;
    private EditText etPassword;
    private CheckBox cbRememberMe;
    private Button btnLogin;
    private SharedPrefManager prefManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        prefManager = SharedPrefManager.getInstance(this);

        etEmail = findViewById(R.id.et_email);
        etPassword = findViewById(R.id.et_password);
        cbRememberMe = findViewById(R.id.cb_remember_me);
        btnLogin = findViewById(R.id.btn_login);

        // Auto-fill saved credentials
        if (prefManager.hasSavedCredentials()) {
            etEmail.setText(prefManager.getSavedEmail());
            etPassword.setText(prefManager.getSavedPassword());
            cbRememberMe.setChecked(true);
        }

        btnLogin.setOnClickListener(v -> performLogin());
    }

    private void performLogin() {
        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString().trim();

        if (TextUtils.isEmpty(email)) {
            etEmail.setError("Email is required");
            etEmail.requestFocus();
            return;
        }

        if (TextUtils.isEmpty(password)) {
            etPassword.setError("Password is required");
            etPassword.requestFocus();
            return;
        }

        if (password.length() < 6) {
            etPassword.setError("Password must be at least 6 characters");
            etPassword.requestFocus();
            return;
        }

        // Store credentials if "Remember Me" is checked
        if (cbRememberMe.isChecked()) {
            prefManager.saveLoginCredentials(email, password);
        } else {
            prefManager.clearAll();
        }

        prefManager.setLoggedIn(true);

        Toast.makeText(this, "Login successful", Toast.LENGTH_SHORT).show();

        startActivity(new Intent(LoginActivity.this, HomeActivity.class));
        finish();
    }
}
