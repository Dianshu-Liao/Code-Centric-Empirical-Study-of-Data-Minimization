package com.example.authdebugapp;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "AuthDebug";

    private EditText emailInput;
    private EditText passwordInput;
    private TextView statusText;
    private int failedAttemptCount = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        emailInput = findViewById(R.id.input_email);
        passwordInput = findViewById(R.id.input_password);
        statusText = findViewById(R.id.text_status);
        Button loginButton = findViewById(R.id.button_login);

        loginButton.setOnClickListener(v -> attemptLogin());
    }

    private void attemptLogin() {
        String email = emailInput.getText().toString().trim();
        String password = passwordInput.getText().toString();

        AuthManager.AuthResult result = AuthManager.authenticate(email, password);

        if (result == AuthManager.AuthResult.SUCCESS) {
            failedAttemptCount = 0;
            Log.i(TAG, "Authentication success for email=" + maskEmail(email));
            statusText.setText(R.string.login_success);
            startActivity(new Intent(this, HomeActivity.class));
            return;
        }

        failedAttemptCount++;
        String now = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(new Date());
        Log.e(
                TAG,
                "Authentication failed; reason=" + result.name()
                        + ", email=" + maskEmail(email)
                        + ", failedAttemptCount=" + failedAttemptCount
                        + ", at=" + now
        );

        switch (result) {
            case EMPTY_FIELDS:
                statusText.setText(R.string.error_empty_fields);
                break;
            case INVALID_EMAIL_FORMAT:
                statusText.setText(R.string.error_invalid_email);
                break;
            case WEAK_PASSWORD:
                statusText.setText(R.string.error_weak_password);
                break;
            case WRONG_CREDENTIALS:
            default:
                statusText.setText(R.string.error_wrong_credentials);
                break;
        }
    }

    private String maskEmail(String email) {
        if (TextUtils.isEmpty(email) || !email.contains("@")) {
            return "<invalid-email>";
        }

        String[] parts = email.split("@");
        if (parts.length != 2 || parts[0].length() < 2) {
            return "<invalid-email>";
        }

        String local = parts[0];
        String domain = parts[1];
        return local.charAt(0) + "***" + local.charAt(local.length() - 1) + "@" + domain;
    }
}
