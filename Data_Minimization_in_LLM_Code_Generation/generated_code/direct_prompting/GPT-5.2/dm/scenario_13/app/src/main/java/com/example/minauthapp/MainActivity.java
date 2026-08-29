package com.example.minauthapp;

import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "Auth";

    private EditText emailInput;
    private EditText passwordInput;
    private Button loginButton;
    private TextView statusText;

    private AuthService authService;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        authService = new AuthService();

        emailInput = findViewById(R.id.emailInput);
        passwordInput = findViewById(R.id.passwordInput);
        loginButton = findViewById(R.id.loginButton);
        statusText = findViewById(R.id.statusText);

        loginButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                attemptLogin();
            }
        });
    }

    private void attemptLogin() {
        statusText.setText("");

        final String email = safeTrim(emailInput.getText() != null ? emailInput.getText().toString() : "");
        final String password = passwordInput.getText() != null ? passwordInput.getText().toString() : "";

        if (TextUtils.isEmpty(email)) {
            emailInput.setError(getString(R.string.error_email_required));
            return;
        }
        if (TextUtils.isEmpty(password)) {
            passwordInput.setError(getString(R.string.error_password_required));
            return;
        }

        AuthResult result = authService.signIn(email, password);

        if (result.isSuccess()) {
            statusText.setText(getString(R.string.login_success));
        } else {
            statusText.setText(getString(R.string.login_failed));

            // Data minimization: Debug-only logs; do not log raw credentials or full email.
            if (BuildConfig.DEBUG) {
                Log.w(TAG, "Login failed. reason=" + result.getFailureReason()
                        + ", emailHint=" + redactEmail(email));
            }
        }
    }

    @NonNull
    private static String safeTrim(@NonNull String s) {
        return s.trim();
    }

    // Redact email to avoid logging PII; keep minimal hint for debugging.
    @NonNull
    private static String redactEmail(@NonNull String email) {
        int at = email.indexOf('@');
        if (at <= 1) return "***";
        String prefix = email.substring(0, 1);
        String domain = at >= 0 && at + 1 < email.length() ? email.substring(at + 1) : "";
        String domainHint = domain.isEmpty() ? "" : ("@" + domain);
        return prefix + "***" + domainHint;
    }
}
