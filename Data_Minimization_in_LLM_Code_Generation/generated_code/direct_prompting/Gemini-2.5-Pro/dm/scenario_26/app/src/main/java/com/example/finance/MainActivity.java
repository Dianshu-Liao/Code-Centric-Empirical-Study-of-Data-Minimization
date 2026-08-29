package com.example.finance;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.example.finance.security.SessionManager;

public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // This activity acts as a router.
        SessionManager sessionManager = new SessionManager(getApplicationContext());

        Intent intent;
        if (sessionManager.isLoggedIn()) {
            // User has an active session, go to the dashboard.
            intent = new Intent(this, DashboardActivity.class);
        } else {
            // No session, user needs to log in.
            intent = new Intent(this, LoginActivity.class);
        }
        startActivity(intent);
        finish(); // Finish this router activity so it's not on the back stack.
    }
}
