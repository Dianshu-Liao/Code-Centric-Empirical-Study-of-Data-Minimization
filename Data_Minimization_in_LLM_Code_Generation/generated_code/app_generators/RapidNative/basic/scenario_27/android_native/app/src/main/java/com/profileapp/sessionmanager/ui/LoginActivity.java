package com.profileapp.sessionmanager.ui;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.profileapp.sessionmanager.R;
import com.profileapp.sessionmanager.models.AuthToken;
import com.profileapp.sessionmanager.models.UserProfile;
import com.profileapp.sessionmanager.storage.SessionManager;

public class LoginActivity extends AppCompatActivity {

    private EditText emailInput;
    private EditText passwordInput;
    private Button loginButton;
    private ProgressBar progressBar;
    private SessionManager sessionManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        sessionManager = SessionManager.getInstance(this);

        emailInput = findViewById(R.id.email_input);
        passwordInput = findViewById(R.id.password_input);
        loginButton = findViewById(R.id.login_button);
        progressBar = findViewById(R.id.progress_bar);

        loginButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                attemptLogin();
            }
        });
    }

    private void attemptLogin() {
        String email = emailInput.getText().toString().trim();
        String password = passwordInput.getText().toString().trim();

        if (TextUtils.isEmpty(email)) {
            emailInput.setError("Email is required");
            emailInput.requestFocus();
            return;
        }

        if (TextUtils.isEmpty(password)) {
            passwordInput.setError("Password is required");
            passwordInput.requestFocus();
            return;
        }

        setLoading(true);

        performMockLogin(email, password);
    }

    private void performMockLogin(String email, String password) {
        new android.os.Handler().postDelayed(new Runnable() {
            @Override
            public void run() {
                setLoading(false);

                if ("demo@example.com".equals(email) && "password123".equals(password)) {
                    UserProfile profile = new UserProfile(
                            "user_" + System.currentTimeMillis(),
                            "Demo User",
                            email
                    );
                    profile.setAvatarUrl("https://i.pravatar.cc/150?u=demo");
                    profile.setPhoneNumber("+1-555-0123");

                    AuthToken token = new AuthToken(
                            "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
                            "dGhpcyBpcyBhIHJlZnJlc2ggdG9rZW4...",
                            "Bearer",
                            3600
                    );

                    sessionManager.saveSession(profile, token);

                    startActivity(new Intent(LoginActivity.this, ProfileActivity.class));
                    finish();
                } else {
                    Toast.makeText(LoginActivity.this,
                            "Invalid credentials. Try demo@example.com / password123",
                            Toast.LENGTH_LONG).show();
                }
            }
        }, 1500);
    }

    private void setLoading(boolean loading) {
        progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        loginButton.setEnabled(!loading);
        emailInput.setEnabled(!loading);
        passwordInput.setEnabled(!loading);
    }
}
