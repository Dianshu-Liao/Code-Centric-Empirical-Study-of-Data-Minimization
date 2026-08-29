package com.example;

import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.switchmaterial.SwitchMaterial;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Main Activity demonstrating saving user profile details and authentication tokens
 * on the device for offline reuse.
 */
public class MainActivity extends AppCompatActivity {

    private AuthRepository authRepository;
    private SessionManager sessionManager;

    // UI Elements
    private SwitchMaterial switchOfflineMode;
    private TextView tvConnectionStatus;
    private TextView tvLastOfflineReuse;

    private TextView tvAvatarBadge;
    private TextView tvFullName;
    private TextView tvEmail;
    private TextView tvRole;
    private TextView tvBio;
    private TextView tvUserId;
    private MaterialButton btnEditProfile;

    private TextView tvTokenBadge;
    private TextView tvAccessToken;
    private TextView tvRefreshToken;
    private TextView tvTokenExpiry;
    private MaterialButton btnRefreshToken;

    private MaterialButton btnLogin;
    private MaterialButton btnLogout;

    private TextView tvConsoleLog;
    private ScrollView scrollConsole;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Initialize session manager and repository
        authRepository = new AuthRepository(this);
        sessionManager = authRepository.getSessionManager();

        // Bind UI elements
        bindViews();

        // Register listeners
        setupListeners();

        // Initial session load from device storage
        logConsole("App started. Checking local device storage for saved profile & token...");
        loadSessionFromDeviceStorage();
    }

    private void bindViews() {
        switchOfflineMode = findViewById(R.id.switchOfflineMode);
        tvConnectionStatus = findViewById(R.id.tvConnectionStatus);
        tvLastOfflineReuse = findViewById(R.id.tvLastOfflineReuse);

        tvAvatarBadge = findViewById(R.id.tvAvatarBadge);
        tvFullName = findViewById(R.id.tvFullName);
        tvEmail = findViewById(R.id.tvEmail);
        tvRole = findViewById(R.id.tvRole);
        tvBio = findViewById(R.id.tvBio);
        tvUserId = findViewById(R.id.tvUserId);
        btnEditProfile = findViewById(R.id.btnEditProfile);

        tvTokenBadge = findViewById(R.id.tvTokenBadge);
        tvAccessToken = findViewById(R.id.tvAccessToken);
        tvRefreshToken = findViewById(R.id.tvRefreshToken);
        tvTokenExpiry = findViewById(R.id.tvTokenExpiry);
        btnRefreshToken = findViewById(R.id.btnRefreshToken);

        btnLogin = findViewById(R.id.btnLogin);
        btnLogout = findViewById(R.id.btnLogout);

        tvConsoleLog = findViewById(R.id.tvConsoleLog);
        scrollConsole = findViewById(R.id.scrollConsole);
    }

    private void setupListeners() {
        // Toggle Offline Mode
        switchOfflineMode.setOnCheckedChangeListener((buttonView, isChecked) -> {
            sessionManager.setOfflineMode(isChecked);
            if (isChecked) {
                tvConnectionStatus.setText("Status: Offline (Using Local Storage)");
                tvConnectionStatus.setBackgroundColor(Color.parseColor("#FEF7E0"));
                tvConnectionStatus.setTextColor(Color.parseColor("#B06000"));
                logConsole("Switched to OFFLINE MODE. Simulating no network connectivity.");
                sessionManager.recordOfflineReuseEvent();
                tvLastOfflineReuse.setText("Last Offline Load: " + sessionManager.getFormattedLastOfflineReuse());
            } else {
                tvConnectionStatus.setText("Status: Online Syncing");
                tvConnectionStatus.setBackgroundColor(Color.parseColor("#E6F4EA"));
                tvConnectionStatus.setTextColor(Color.parseColor("#137333"));
                logConsole("Switched to ONLINE MODE.");
            }
            loadSessionFromDeviceStorage();
        });

        // Login Button
        btnLogin.setOnClickListener(v -> showLoginDialog());

        // Logout / Clear Session Button
        btnLogout.setOnClickListener(v -> clearSession());

        // Edit Profile Button
        btnEditProfile.setOnClickListener(v -> showEditProfileDialog());

        // Refresh Token Button
        btnRefreshToken.setOnClickListener(v -> performTokenRefresh());
    }

    /**
     * Reads saved profile and auth token directly from device SharedPreferences.
     */
    private void loadSessionFromDeviceStorage() {
        boolean hasSession = sessionManager.hasActiveSession();

        if (hasSession) {
            UserProfile profile = sessionManager.getUserProfile();
            AuthToken token = sessionManager.getAuthToken();

            boolean offlineValid = sessionManager.isTokenValidForOfflineReuse();

            // Populate Profile UI
            if (profile != null) {
                tvFullName.setText(profile.getFullName());
                tvEmail.setText(profile.getEmail());
                tvRole.setText("Role: " + profile.getRole());
                tvBio.setText(profile.getBio());
                tvUserId.setText("User ID: " + profile.getUserId());

                String firstChar = profile.getFullName().trim().isEmpty() ? "U" :
                        String.valueOf(profile.getFullName().trim().charAt(0)).toUpperCase();
                tvAvatarBadge.setText(firstChar);
            }

            // Populate Token UI
            if (token != null) {
                tvAccessToken.setText(token.getAccessToken());
                tvRefreshToken.setText(token.getRefreshToken());
                tvTokenExpiry.setText("Expires: " + token.getFormattedExpiration());

                if (offlineValid) {
                    tvTokenBadge.setText("OFFLINE VALID");
                    tvTokenBadge.setBackgroundColor(Color.parseColor("#E6F4EA"));
                    tvTokenBadge.setTextColor(Color.parseColor("#137333"));
                } else {
                    tvTokenBadge.setText("EXPIRED");
                    tvTokenBadge.setBackgroundColor(Color.parseColor("#FCE8E6"));
                    tvTokenBadge.setTextColor(Color.parseColor("#C5221F"));
                }
            }

            btnEditProfile.setEnabled(true);
            btnRefreshToken.setEnabled(true);

            String modeStr = sessionManager.isOfflineMode() ? "OFFLINE REUSE" : "ONLINE LOAD";
            logConsole("Loaded profile & token from SharedPreferences (" + modeStr + ").");
            logConsole("Token valid for offline reuse: " + offlineValid);
        } else {
            // Empty state
            tvFullName.setText("No Saved Profile");
            tvEmail.setText("No active session on device.");
            tvRole.setText("Role: None");
            tvBio.setText("Login to save user profile details and authentication tokens on device.");
            tvUserId.setText("User ID: -");
            tvAvatarBadge.setText("?");

            tvAccessToken.setText("No access token saved");
            tvRefreshToken.setText("No refresh token saved");
            tvTokenExpiry.setText("Expires: -");

            tvTokenBadge.setText("NO SESSION");
            tvTokenBadge.setBackgroundColor(Color.parseColor("#F1F3F4"));
            tvTokenBadge.setTextColor(Color.parseColor("#5F6368"));

            btnEditProfile.setEnabled(false);
            btnRefreshToken.setEnabled(false);

            logConsole("No profile or auth token found in local storage.");
        }

        tvLastOfflineReuse.setText("Last Offline Load: " + sessionManager.getFormattedLastOfflineReuse());
    }

    private void showLoginDialog() {
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_login, null);
        EditText etName = view.findViewById(R.id.etLoginName);
        EditText etEmail = view.findViewById(R.id.etLoginEmail);

        new AlertDialog.Builder(this)
                .setView(view)
                .setPositiveButton("Authenticate & Save", (dialog, which) -> {
                    String name = etName.getText().toString();
                    String email = etEmail.getText().toString();

                    logConsole("Simulating server login for " + email + "...");
                    authRepository.login(name, email, new AuthRepository.AuthCallback() {
                        @Override
                        public void onSuccess(UserProfile profile, AuthToken token, String message) {
                            Toast.makeText(MainActivity.this, "Session saved offline!", Toast.LENGTH_SHORT).show();
                            logConsole("SUCCESS: " + message);
                            logConsole("Access Token saved: " + token.getAccessToken().substring(0, 20) + "...");
                            loadSessionFromDeviceStorage();
                        }

                        @Override
                        public void onError(String error) {
                            Toast.makeText(MainActivity.this, error, Toast.LENGTH_LONG).show();
                            logConsole("ERROR: " + error);
                        }
                    });
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showEditProfileDialog() {
        UserProfile currentProfile = sessionManager.getUserProfile();
        if (currentProfile == null) return;

        View view = LayoutInflater.from(this).inflate(R.layout.dialog_edit_profile, null);
        EditText etName = view.findViewById(R.id.etEditName);
        EditText etEmail = view.findViewById(R.id.etEditEmail);
        EditText etRole = view.findViewById(R.id.etEditRole);
        EditText etBio = view.findViewById(R.id.etEditBio);

        etName.setText(currentProfile.getFullName());
        etEmail.setText(currentProfile.getEmail());
        etRole.setText(currentProfile.getRole());
        etBio.setText(currentProfile.getBio());

        new AlertDialog.Builder(this)
                .setView(view)
                .setPositiveButton("Save Profile", (dialog, which) -> {
                    currentProfile.setFullName(etName.getText().toString());
                    currentProfile.setEmail(etEmail.getText().toString());
                    currentProfile.setRole(etRole.getText().toString());
                    currentProfile.setBio(etBio.getText().toString());

                    boolean updated = authRepository.updateProfileLocally(currentProfile);
                    if (updated) {
                        logConsole("Profile details updated and re-saved to local device storage.");
                        Toast.makeText(MainActivity.this, "Profile updated offline", Toast.LENGTH_SHORT).show();
                        loadSessionFromDeviceStorage();
                    } else {
                        logConsole("Failed to update profile details.");
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void performTokenRefresh() {
        logConsole("Requesting token refresh...");
        authRepository.refreshToken(new AuthRepository.AuthCallback() {
            @Override
            public void onSuccess(UserProfile profile, AuthToken token, String message) {
                logConsole("SUCCESS: " + message);
                Toast.makeText(MainActivity.this, "Token refreshed & saved!", Toast.LENGTH_SHORT).show();
                loadSessionFromDeviceStorage();
            }

            @Override
            public void onError(String error) {
                logConsole("ERROR: " + error);
                Toast.makeText(MainActivity.this, error, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void clearSession() {
        new AlertDialog.Builder(this)
                .setTitle("Clear Saved Session")
                .setMessage("Are you sure you want to remove saved user profile details and tokens from this device?")
                .setPositiveButton("Clear & Logout", (dialog, which) -> {
                    boolean cleared = authRepository.logout();
                    if (cleared) {
                        logConsole("Cleared user profile and auth token from device storage.");
                        Toast.makeText(MainActivity.this, "Device session cleared", Toast.LENGTH_SHORT).show();
                        loadSessionFromDeviceStorage();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void logConsole(String message) {
        String timestamp = new SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(new Date());
        String line = "> [" + timestamp + "] " + message + "\n";
        tvConsoleLog.append(line);
        scrollConsole.post(() -> scrollConsole.fullScroll(View.FOCUS_DOWN));
    }
}
