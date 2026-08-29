package com.example.secureautosignin;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.secureautosignin.data.CredentialRepository;

public class HomeActivity extends AppCompatActivity {
    public static final String EXTRA_USERNAME = "extra_username";

    private CredentialRepository credentialRepository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        credentialRepository = new CredentialRepository(this);

        TextView welcomeText = findViewById(R.id.textWelcome);
        Button logoutButton = findViewById(R.id.buttonLogout);

        String username = getIntent().getStringExtra(EXTRA_USERNAME);
        if (username == null || username.isEmpty()) {
            username = credentialRepository.getUsername();
        }

        welcomeText.setText(getString(R.string.home_welcome, username));

        logoutButton.setOnClickListener(v -> {
            credentialRepository.clearAllSensitiveData();
            Intent intent = new Intent(HomeActivity.this, MainActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        });
    }
}
