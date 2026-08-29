package com.securelogin;

import android.content.Intent;
import android.database.Cursor;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Main screen shown after successful authentication.
 * Displays user info and provides logout functionality.
 */
public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MainActivity";

    private SessionManager sessionManager;
    private CredentialsManager credentialsManager;
    private DatabaseHelper databaseHelper;

    private TextView welcomeText;
    private TextView lastLoginText;
    private Button logoutButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        sessionManager = new SessionManager(this);
        credentialsManager = new CredentialsManager(this);
        databaseHelper = new DatabaseHelper(this);

        welcomeText = findViewById(R.id.welcome_text);
        lastLoginText = findViewById(R.id.last_login_text);
        logoutButton = findViewById(R.id.logout_button);

        // Verify session is valid; if not, redirect to login
        if (!sessionManager.hasValidSession()) {
            navigateToLogin();
            return;
        }

        String username = sessionManager.getLoggedInUsername();
        if (username != null) {
            welcomeText.setText(getString(R.string.welcome_user, username));
            loadLastLogin(username);
        }

        logoutButton.setOnClickListener(v -> onLogoutClicked());
    }

    /**
     * Loads last login time from the database.
     * Uses explicit projection (COL_LOGIN_TIMESTAMP only) and LIMIT 1.
     */
    private void loadLastLogin(String username) {
        Cursor cursor = null;
        try {
            cursor = databaseHelper.getLoginHistory(username, 1);
            if (cursor != null && cursor.moveToFirst()) {
                long timestamp = cursor.getLong(
                        cursor.getColumnIndexOrThrow("login_timestamp"));
                SimpleDateFormat sdf = new SimpleDateFormat(
                        "MMM dd, yyyy 'at' hh:mm a", Locale.getDefault());
                lastLoginText.setText(getString(R.string.last_login,
                        sdf.format(new Date(timestamp))));
            }
        } catch (Exception e) {
            if (BuildConfig.ENABLE_DEBUG_LOGGING && Log.isLoggable(TAG, Log.ERROR)) {
                Log.e(TAG, "Error loading login history", e);
            }
        } finally {
            if (cursor != null) cursor.close();
        }
    }

    /**
     * Full logout: clears session, credentials, crypto keys, and user data.
     */
    private void onLogoutClicked() {
        sessionManager.fullCleanup(this);
        Toast.makeText(this, R.string.logged_out, Toast.LENGTH_SHORT).show();
        navigateToLogin();
    }

    private void navigateToLogin() {
        Intent intent = new Intent(this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
