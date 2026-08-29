package com.example.securesession.ui;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.securesession.R;
import com.example.securesession.session.SessionManager;

/**
 * Authenticated landing screen. Only reachable with a valid session; the raw
 * session token is intentionally never displayed or logged.
 */
public class HomeActivity extends AppCompatActivity {

    private SessionManager sessionManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        sessionManager = SessionManager.getInstance(getApplicationContext());

        // Guard: bounce to login if the session became invalid.
        if (!sessionManager.hasValidSession()) {
            logout();
            return;
        }

        TextView welcome = findViewById(R.id.text_welcome);
        welcome.setText(getString(R.string.welcome_user, sessionManager.getUsername()));

        Button logoutButton = findViewById(R.id.button_logout);
        logoutButton.setOnClickListener(v -> logout());
    }

    private void logout() {
        sessionManager.clearSession();
        Intent login = new Intent(this, LoginActivity.class);
        login.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(login);
        finish();
    }
}
