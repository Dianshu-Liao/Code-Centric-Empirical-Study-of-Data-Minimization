package com.secureapp;

import android.content.Intent;
import android.os.Bundle;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.secureapp.session.SessionManager;
import com.secureapp.util.Logger;

/**
 * Launcher Activity — route to Login or Home based on session state.
 *
 * No permission requests here. The session check is a cold read from
 * encrypted storage; if it fails or is expired we go to Login.
 */
public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        SessionManager session = SessionManager.getInstance(this);

        Intent target;
        if (session.restoreSession()) {
            Logger.debug("Valid session found — routing to Home");
            target = new Intent(this, HomeActivity.class);
        } else {
            Logger.debug("No valid session — routing to Login");
            target = new Intent(this, LoginActivity.class);
        }

        target.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP
                | Intent.FLAG_ACTIVITY_NEW_TASK
                | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(target);
        finish();
    }
}
