package com.example.biometricauth;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.example.biometricauth.data.SessionManager;

/**
 * Launcher / router. Deliberately performs no permission requests and no biometric prompt
 * on launch (data minimization: no "request-all-on-launch"). It only checks whether a
 * still-valid local session exists and routes accordingly.
 */
public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        SessionManager sessionManager = new SessionManager(this);
        Intent next;
        if (sessionManager.isSessionValid()) {
            next = new Intent(this, HomeActivity.class);
        } else {
            next = new Intent(this, LoginActivity.class);
        }
        startActivity(next);
        finish();
    }
}
