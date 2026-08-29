package com.example.securesession;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;

import androidx.appcompat.app.AppCompatActivity;

public class LoginActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        Button loginButton = findViewById(R.id.loginButton);
        SessionManager sessionManager = new SessionManager(this);

        loginButton.setOnClickListener(v -> {
            // Simulate a successful login and create a session
            sessionManager.login();

            // Navigate to the logged-in screen
            Intent intent = new Intent(LoginActivity.this, LoggedInActivity.class);
            startActivity(intent);
            finish(); // Prevent user from going back to the login screen
        });
    }
}
