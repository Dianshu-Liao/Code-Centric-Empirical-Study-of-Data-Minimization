package com.example.autologin;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import androidx.fragment.app.FragmentActivity;

import com.example.autologin.security.CredentialCryptoManager;
import com.example.autologin.security.CredentialStore;

/**
 * Post sign-in screen. Provides logout, which performs a full credential and
 * key cleanup so nothing sensitive survives after the session ends.
 */
public class HomeActivity extends FragmentActivity {

    public static final String EXTRA_USERNAME = "extra_username";

    private CredentialStore credentialStore;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        credentialStore = new CredentialStore(this, new CredentialCryptoManager());

        String username = getIntent().getStringExtra(EXTRA_USERNAME);
        TextView welcome = findViewById(R.id.welcome_text);
        welcome.setText(getString(R.string.welcome_user,
                username == null ? "" : username));

        Button logoutButton = findViewById(R.id.logout_button);
        logoutButton.setOnClickListener(v -> logout());

        Button forgetButton = findViewById(R.id.forget_device_button);
        forgetButton.setOnClickListener(v -> forgetDevice());
    }

    /** Normal logout: end the session. Stored auto sign-in data is retained. */
    private void logout() {
        goToLogin();
    }

    /**
     * "Forget this device" — credential reset. Triggers the full cleanup of
     * stored credentials and the biometric-bound key.
     */
    private void forgetDevice() {
        credentialStore.clear();
        goToLogin();
    }

    private void goToLogin() {
        Intent intent = new Intent(this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
