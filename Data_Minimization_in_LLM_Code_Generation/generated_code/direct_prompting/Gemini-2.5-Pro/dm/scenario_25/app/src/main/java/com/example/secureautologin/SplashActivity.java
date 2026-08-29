package com.example.secureautologin;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import androidx.appcompat.app.AppCompatActivity;

/**
 * The launcher activity for the application.
 * It checks for saved credentials to decide the next screen, enabling automatic sign-in.
 * This approach avoids a "request-all-on-launch" strategy by routing the user
 * based on existing state.
 */
public class SplashActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        CredentialsManager credentialsManager = new CredentialsManager(getApplicationContext());

        // Use a handler to add a small delay, simulating a loading process.
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            // Retrieve only the necessary data. Avoid loading all preferences if not needed.
            String username = credentialsManager.getUsername();
            String password = credentialsManager.getPassword();

            Intent intent;
            // Check if credentials exist. In a real app, you would also validate them.
            if (username != null && !username.isEmpty() && password != null && !password.isEmpty()) {
                // Credentials found, navigate to the main activity.
                intent = new Intent(SplashActivity.this, MainActivity.class);
                intent.putExtra("USERNAME", username);
            } else {
                // No credentials, navigate to the login activity.
                intent = new Intent(SplashActivity.this, LoginActivity.class);
            }

            startActivity(intent);
            finish(); // Finish SplashActivity so it's not in the back stack.
        }, 1000); // 1-second delay
    }
}
