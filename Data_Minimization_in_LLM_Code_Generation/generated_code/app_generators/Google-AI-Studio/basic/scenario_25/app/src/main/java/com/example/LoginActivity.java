package com.example;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

public class LoginActivity extends AppCompatActivity {

    private EditText etUsername;
    private EditText etPassword;
    private CheckBox cbAutoLogin;
    private Button btnLogin;
    private SharedPreferencesManager prefManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        prefManager = new SharedPreferencesManager(this);

        // Check if automatic sign-in is enabled
        if (prefManager.isAutoLoginEnabled()) {
            performAutoLogin();
            return;
        }

        initViews();
    }

    private void initViews() {
        etUsername = findViewById(R.id.et_username);
        etPassword = findViewById(R.id.et_password);
        cbAutoLogin = findViewById(R.id.cb_auto_login);
        btnLogin = findViewById(R.id.btn_login);

        // Pre-fill username if remembered
        if (!TextUtils.isEmpty(prefManager.getUsername())) {
            etUsername.setText(prefManager.getUsername());
        }

        btnLogin.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                attemptLogin();
            }
        });
    }

    private void attemptLogin() {
        String username = etUsername.getText().toString().trim();
        String password = etPassword.getText().toString().trim();
        boolean autoLogin = cbAutoLogin.isChecked();

        if (TextUtils.isEmpty(username)) {
            etUsername.setError("Username required");
            return;
        }

        if (TextUtils.isEmpty(password)) {
            etPassword.setError("Password required");
            return;
        }

        // Simulate successful login validation
        prefManager.saveLoginCredentials(username, password, autoLogin);
        Toast.makeText(this, "Login successful", Toast.LENGTH_SHORT).show();

        navigateToHome();
    }

    private void performAutoLogin() {
        Toast.makeText(this, "Welcome back, " + prefManager.getUsername() + "!", Toast.LENGTH_SHORT).show();
        navigateToHome();
    }

    private void navigateToHome() {
        Intent intent = new Intent(LoginActivity.ACTION_HOME);
        intent.setClass(this, HomeActivity.class);
        startActivity(intent);
        finish();
    }
}
