package com.example.autologin;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    private TextView welcomeTextView;
    private Button logoutButton;
    private CredentialsManager credentialsManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        credentialsManager = new CredentialsManager(this);
        welcomeTextView = findViewById(R.id.welcomeTextView);
        logoutButton = findViewById(R.id.logoutButton);

        String username = getIntent().getStringExtra("USERNAME");
        if (username == null) {
            // Fallback if username is not passed, though it should be.
            username = credentialsManager.getUsername();
        }

        if (username != null) {
            welcomeTextView.setText(getString(R.string.welcome_message, username));
        }

        logoutButton.setOnClickListener(v -> logout());
    }

    private void logout() {
        credentialsManager.clearCredentials();
        Intent intent = new Intent(MainActivity.this, LoginActivity.class);
        // Clear the activity stack and start a new task
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
