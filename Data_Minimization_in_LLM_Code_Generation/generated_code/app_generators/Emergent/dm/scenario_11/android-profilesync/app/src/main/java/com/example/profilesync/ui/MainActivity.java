package com.example.profilesync.ui;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.example.profilesync.R;
import com.google.android.material.button.MaterialButton;

/**
 * Launcher screen.
 *
 * Compliance: performs NO data collection and requests NO permissions on launch. Navigation to
 * the profile screen (and therefore any biometric/crypto/network activity) happens only after an
 * explicit user tap — no "request-all-on-launch" behavior.
 */
public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        MaterialButton open = findViewById(R.id.btnOpenProfile);
        open.setOnClickListener(v ->
                startActivity(new Intent(MainActivity.this, ProfileActivity.class)));
    }
}
