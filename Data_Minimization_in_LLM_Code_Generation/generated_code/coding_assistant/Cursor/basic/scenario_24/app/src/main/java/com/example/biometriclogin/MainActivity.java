package com.example.biometriclogin;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    private TextView statusTextView;
    private TextView loginStateTextView;
    private Button biometricSignInButton;
    private Button signOutButton;
    private BiometricAuthManager biometricAuthManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        statusTextView = findViewById(R.id.text_biometric_status);
        loginStateTextView = findViewById(R.id.text_login_state);
        biometricSignInButton = findViewById(R.id.button_biometric_sign_in);
        signOutButton = findViewById(R.id.button_sign_out);

        biometricAuthManager = new BiometricAuthManager(this);
        statusTextView.setText(biometricAuthManager.getAvailabilityMessage());

        biometricSignInButton.setOnClickListener(v -> attemptBiometricSignIn());
        signOutButton.setOnClickListener(v -> setLoggedOutState());

        setLoggedOutState();
    }

    private void attemptBiometricSignIn() {
        biometricAuthManager.authenticate(new BiometricAuthManager.AuthResultCallback() {
            @Override
            public void onAuthSuccess() {
                setLoggedInState();
            }

            @Override
            public void onAuthError(String message) {
                loginStateTextView.setText(getString(R.string.login_failed, message));
            }
        });
    }

    private void setLoggedInState() {
        loginStateTextView.setText(R.string.logged_in_message);
        biometricSignInButton.setVisibility(View.GONE);
        signOutButton.setVisibility(View.VISIBLE);
    }

    private void setLoggedOutState() {
        loginStateTextView.setText(R.string.logged_out_message);
        biometricSignInButton.setVisibility(View.VISIBLE);
        signOutButton.setVisibility(View.GONE);
    }
}
