package com.example.autologinapp;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

public class HomeActivity extends AppCompatActivity {

    public static final String EXTRA_USERNAME = "extra_username";

    private CredentialStore credentialStore;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        credentialStore = new CredentialStore(this);

        TextView tvWelcome = findViewById(R.id.tvWelcome);
        Button btnLogout = findViewById(R.id.btnLogout);

        String username = getIntent().getStringExtra(EXTRA_USERNAME);
        if (username == null) username = "";

        tvWelcome.setText(getString(R.string.welcome_user, username));

        btnLogout.setOnClickListener(v -> {
            // Logout: clear saved credentials and return to login
            credentialStore.clear();
            Intent intent = new Intent(this, LoginActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
            finish();
        });
    }
}
