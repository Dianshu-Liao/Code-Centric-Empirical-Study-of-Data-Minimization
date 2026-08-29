package com.example.securesession;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.example.securesession.session.SessionManager;
import com.example.securesession.ui.HomeActivity;
import com.example.securesession.ui.LoginActivity;

/**
 * Entry point. Routes the user to the correct screen depending on whether a
 * valid, non-expired session currently exists in secure storage.
 */
public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        SessionManager session = SessionManager.getInstance(getApplicationContext());

        Intent next;
        if (session.hasValidSession()) {
            next = new Intent(this, HomeActivity.class);
        } else {
            // Ensure no stale/expired token lingers.
            session.clearSession();
            next = new Intent(this, LoginActivity.class);
        }

        next.addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION);
        startActivity(next);
        finish();
    }
}
