package com.example.securesession;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

/**
 * The main entry point of the app. It checks the current session status
 * and navigates to the appropriate screen (Login or LoggedIn).
 */
public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        SessionManager sessionManager = new SessionManager(this);

        // Check session state and route user accordingly
        if (sessionManager.isLoggedIn()) {
            startActivity(new Intent(this, LoggedInActivity.class));
        } else {
            startActivity(new Intent(this, LoginActivity.class));
        }

        // Finish this activity so the user cannot navigate back to it.
        finish();
    }
}
