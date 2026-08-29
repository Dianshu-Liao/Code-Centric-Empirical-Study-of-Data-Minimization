package com.example.securesession;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

public class HomeActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        TextView tokenTextView = findViewById(R.id.tokenTextView);
        Button logoutButton = findViewById(R.id.logoutButton);

        // Retrieve and display the secure token
        String token = AuthTokenManager.getAuthToken(this);
        if (token != null) {
            String tokenDisplay = getString(R.string.your_secure_token_is) + "\n" + token;
            tokenTextView.setText(tokenDisplay);
        }

        logoutButton.setOnClickListener(v -> logout());
    }

    private void logout() {
        // Clear session state
        SessionManager.setLoggedIn(this, false);
        // Clear sensitive token
        AuthTokenManager.clearAuthToken(this);

        // Navigate to Login screen
        Intent intent = new Intent(HomeActivity.this, LoginActivity.class);
        // Clear the activity stack to prevent user from going back to HomeActivity
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
