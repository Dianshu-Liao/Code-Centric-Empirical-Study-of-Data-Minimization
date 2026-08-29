package com.example.sessionvault;

import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.sessionvault.security.SecretStore;
import com.example.sessionvault.session.SessionManager;

public class MainActivity extends AppCompatActivity {

    private TextView tvStatus;
    private TextView tvOutput;
    private EditText etUsername;
    private EditText etPassword;

    private SessionManager sessionManager;
    private SecretStore secretStore;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        tvStatus = findViewById(R.id.tvStatus);
        tvOutput = findViewById(R.id.tvOutput);
        etUsername = findViewById(R.id.etUsername);
        etPassword = findViewById(R.id.etPassword);

        Button btnLogin = findViewById(R.id.btnLogin);
        Button btnShowSession = findViewById(R.id.btnShowSession);
        Button btnLogout = findViewById(R.id.btnLogout);

        sessionManager = new SessionManager(getApplicationContext());
        secretStore = new SecretStore(getApplicationContext());

        btnLogin.setOnClickListener(v -> doLogin());
        btnShowSession.setOnClickListener(v -> showSession());
        btnLogout.setOnClickListener(v -> doLogout());

        refreshStatus();
    }

    private void doLogin() {
        String username = etUsername.getText() != null ? etUsername.getText().toString().trim() : "";
        String password = etPassword.getText() != null ? etPassword.getText().toString() : "";

        if (TextUtils.isEmpty(username) || TextUtils.isEmpty(password)) {
            tvOutput.setText("Enter username and password.");
            return;
        }

        // Simulate authentication and creation of sensitive secret (e.g., auth token).
        // In a real app, you'd call a server and receive a token.
        String authToken = "token_" + username + "_" + System.currentTimeMillis();

        // Store sensitive secret encrypted with Android Keystore-backed key.
        secretStore.saveAuthToken(authToken);

        // Store session metadata (non-secret) in SharedPreferences.
        sessionManager.createSession(username);

        // Clear password field to reduce exposure in UI memory.
        etPassword.setText("");

        tvOutput.setText("Logged in. Secret token stored securely.");
        refreshStatus();
    }

    private void showSession() {
        if (!sessionManager.isLoggedIn()) {
            tvOutput.setText("No active session.");
            refreshStatus();
            return;
        }

        String username = sessionManager.getUsername();
        long createdAt = sessionManager.getCreatedAtMillis();
        boolean hasToken = secretStore.hasAuthToken();

        // Do NOT display the token; just show whether it exists.
        tvOutput.setText(
                "Session:\n" +
                "- username: " + username + "\n" +
                "- createdAt(ms): " + createdAt + "\n" +
                "- hasAuthToken: " + hasToken + "\n"
        );
        refreshStatus();
    }

    private void doLogout() {
        sessionManager.clearSession();
        secretStore.clearAuthToken();
        tvOutput.setText("Logged out. Session and secret cleared.");
        refreshStatus();
    }

    private void refreshStatus() {
        boolean loggedIn = sessionManager.isLoggedIn();
        boolean hasToken = secretStore.hasAuthToken();
        tvStatus.setText("Status: " + (loggedIn ? "LOGGED IN" : "LOGGED OUT") + " | Secret token: " + (hasToken ? "PRESENT" : "ABSENT"));
    }
}
