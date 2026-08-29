package com.example.biometriclogin;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    private TextView statusText;
    private Button signInButton;
    private Button signOutButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        SessionManager session = new SessionManager(this);
        if (session.isSignedIn()) {
            startActivity(new Intent(this, HomeActivity.class));
            finish();
            return;
        }

        setContentView(R.layout.activity_main);

        statusText = findViewById(R.id.statusText);
        signInButton = findViewById(R.id.signInButton);
        signOutButton = findViewById(R.id.signOutButton);

        statusText.setText(R.string.signed_out);
        signOutButton.setVisibility(View.GONE);

        signInButton.setOnClickListener(v -> {
            Intent i = new Intent(MainActivity.this, BiometricSignInActivity.class);
            startActivity(i);
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        SessionManager session = new SessionManager(this);
        if (session.isSignedIn()) {
            startActivity(new Intent(this, HomeActivity.class));
            finish();
        }
    }
}
