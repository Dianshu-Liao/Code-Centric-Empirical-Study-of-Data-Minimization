package com.example.profileapp.ui;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.example.profileapp.data.SessionManager;

/**
 * Decides where to route the user on launch based on the persisted session.
 * If a valid (non-expired) session exists in encrypted storage the profile is
 * shown immediately — the offline reuse path — otherwise the login screen.
 */
public class SplashActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        SessionManager session = SessionManager.getInstance(this);

        Intent next;
        if (session.isLoggedIn()) {
            next = new Intent(this, ProfileActivity.class);
        } else {
            next = new Intent(this, LoginActivity.class);
        }

        startActivity(next);
        finish();
    }
}
