package com.example.biometricauth;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;

import androidx.appcompat.app.AppCompatActivity;

import com.example.biometricauth.crypto.CryptoManager;
import com.example.biometricauth.data.SecureCredentialStore;
import com.example.biometricauth.data.SessionManager;

/**
 * Signed-in landing screen. Provides logout and a full credential reset, both of which
 * perform a systematic cleanup across every local storage location.
 */
public class HomeActivity extends AppCompatActivity {

    private SessionManager sessionManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        sessionManager = new SessionManager(this);

        // Guard: if the session expired while backgrounded, route back to login.
        if (!sessionManager.isSessionValid()) {
            goToLogin();
            return;
        }

        Button logoutButton = findViewById(R.id.logout_button);
        logoutButton.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { logout(); }
        });

        Button resetButton = findViewById(R.id.reset_button);
        resetButton.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { resetCredentials(); }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!sessionManager.isSessionValid()) {
            goToLogin();
        }
    }

    /**
     * Logout: end the session. The encrypted token and key remain so the user can sign back
     * in with biometrics, but the active session is invalidated immediately.
     */
    private void logout() {
        sessionManager.clear();
        goToLogin();
    }

    /**
     * Credential reset / account deletion: remove the AndroidKeyStore key and every locally
     * stored artifact (encrypted token, IV, session state). Nothing sensitive is retained.
     */
    private void resetCredentials() {
        try {
            new CryptoManager().deleteKey();
        } catch (CryptoManager.GeneralCryptoException ignored) {
            // Store is cleared regardless below.
        }
        new SecureCredentialStore(this).clear();
        sessionManager.clear();
        goToLogin();
    }

    private void goToLogin() {
        Intent intent = new Intent(this, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(intent);
        finish();
    }
}
