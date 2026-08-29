package com.example.autologin;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

/**
 * Simple landing screen shown after a successful (or automatic) sign-in.
 * Provides a logout action that clears the locally stored credentials.
 */
public class HomeActivity extends AppCompatActivity {

    public static final String EXTRA_USERNAME = "extra_username";

    private CredentialStore credentialStore;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        credentialStore = new CredentialStore(this);

        String username = getIntent().getStringExtra(EXTRA_USERNAME);
        if (username == null || username.isEmpty()) {
            username = credentialStore.getUsername();
        }

        TextView welcome = findViewById(R.id.text_welcome);
        welcome.setText(getString(R.string.welcome_message, username));

        Button logoutButton = findViewById(R.id.button_logout);
        logoutButton.setOnClickListener(v -> logout());
    }

    private void logout() {
        credentialStore.clear();
        Intent intent = new Intent(this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
