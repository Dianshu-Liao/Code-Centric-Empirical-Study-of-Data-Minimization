package com.example.secureautologin;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

/**
 * The main screen shown after a successful login.
 * Provides a logout functionality that clears all session data.
 */
public class MainActivity extends AppCompatActivity {

    private CredentialsManager credentialsManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        credentialsManager = new CredentialsManager(getApplicationContext());

        TextView textViewWelcome = findViewById(R.id.textViewWelcome);
        Button buttonLogout = findViewById(R.id.buttonLogout);

        String username = getIntent().getStringExtra("USERNAME");
        if (username != null) {
            textViewWelcome.setText(getString(R.string.welcome_message, username));
        }

        buttonLogout.setOnClickListener(v -> logout());
    }

    private void logout() {
        // Trigger credential and session cleanup on logout.
        credentialsManager.clearCredentials();

        // Navigate back to the login screen.
        Intent intent = new Intent(MainActivity.this, LoginActivity.class);
        // Clear the activity stack to prevent the user from going back to the main screen.
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
