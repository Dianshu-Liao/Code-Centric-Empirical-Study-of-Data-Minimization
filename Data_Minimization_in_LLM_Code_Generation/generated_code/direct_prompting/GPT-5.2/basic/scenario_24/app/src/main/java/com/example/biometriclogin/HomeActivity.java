package com.example.biometriclogin;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

public class HomeActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        SessionManager session = new SessionManager(this);
        if (!session.isSignedIn()) {
            startActivity(new Intent(this, MainActivity.class));
            finish();
            return;
        }

        setContentView(R.layout.activity_home);

        TextView welcome = findViewById(R.id.welcomeText);
        welcome.setText(R.string.welcome);

        Button signOut = findViewById(R.id.signOutButton);
        signOut.setOnClickListener(v -> {
            new SessionManager(HomeActivity.this).setSignedIn(false);
            startActivity(new Intent(HomeActivity.this, MainActivity.class));
            finish();
        });
    }
}
