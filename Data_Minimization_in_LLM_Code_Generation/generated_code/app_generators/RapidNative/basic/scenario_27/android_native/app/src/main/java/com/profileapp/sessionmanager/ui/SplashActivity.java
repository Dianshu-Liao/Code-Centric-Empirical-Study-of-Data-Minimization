package com.profileapp.sessionmanager.ui;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.profileapp.sessionmanager.storage.SessionManager;

public class SplashActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        SessionManager sessionManager = SessionManager.getInstance(this);

        if (sessionManager.isLoggedIn() && sessionManager.isTokenValid()) {
            startActivity(new Intent(this, ProfileActivity.class));
        } else {
            sessionManager.logout();
            startActivity(new Intent(this, LoginActivity.class));
        }

        finish();
    }
}
