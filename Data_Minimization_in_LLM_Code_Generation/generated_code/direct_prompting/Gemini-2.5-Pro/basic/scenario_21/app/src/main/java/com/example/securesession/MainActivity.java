package com.example.securesession;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    // A small delay to simulate a splash screen
    private static final int SPLASH_DELAY_MS = 500;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Use a handler to delay the navigation decision
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            // Check if the user is already logged in
            if (SessionManager.isLoggedIn(this)) {
                // User is logged in, go to HomeActivity
                startActivity(new Intent(MainActivity.this, HomeActivity.class));
            } else {
                // User is not logged in, go to LoginActivity
                startActivity(new Intent(MainActivity.this, LoginActivity.class));
            }
            // Finish MainActivity so it's not on the back stack
            finish();
        }, SPLASH_DELAY_MS);
    }
}
