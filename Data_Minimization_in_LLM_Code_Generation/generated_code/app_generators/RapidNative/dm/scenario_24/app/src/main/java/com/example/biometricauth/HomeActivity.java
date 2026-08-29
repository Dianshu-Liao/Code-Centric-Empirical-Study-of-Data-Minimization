package com.example.biometricauth;

import android.content.Intent;
import android.os.Bundle;
import android.text.format.DateUtils;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

/**
 * HomeActivity — shown after successful biometric authentication.
 * Provides sign-out functionality with systematic credential cleanup.
 */
public class HomeActivity extends AppCompatActivity {

    private SessionManager sessionManager;
    private BiometricAuthHelper biometricAuthHelper;

    private TextView welcomeText;
    private TextView sessionInfoText;
    private Button signOutButton;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        sessionManager = new SessionManager(this);
        biometricAuthHelper = new BiometricAuthHelper(this);

        welcomeText = findViewById(R.id.welcome_text);
        sessionInfoText = findViewById(R.id.session_info_text);
        signOutButton = findViewById(R.id.sign_out_button);

        // Verify session is still valid; redirect to login if expired
        if (!sessionManager.isSessionValid()) {
            navigateToLogin();
            return;
        }

        // Display session information (no PII exposed)
        final long lastAuth = sessionManager.getLastAuthTime();
        if (lastAuth > 0) {
            final CharSequence relativeTime = DateUtils.getRelativeTimeSpanString(
                    lastAuth, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS);
            sessionInfoText.setText(getString(R.string.last_auth_time, relativeTime));
        }

        // Sign out triggers comprehensive cleanup
        signOutButton.setOnClickListener(v -> performSignOut());
    }

    /**
     * Performs a complete sign-out:
     * - Clears session data
     * - Deletes biometric-bound key
     * - Redirects to login
     */
    private void performSignOut() {
        // Clear session: removes session token and timestamps
        sessionManager.clearSession();

        // Invalidate biometric key so it cannot be reused
        biometricAuthHelper.deleteKey();

        navigateToLogin();
    }

    private void navigateToLogin() {
        Intent intent = new Intent(HomeActivity.this, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
