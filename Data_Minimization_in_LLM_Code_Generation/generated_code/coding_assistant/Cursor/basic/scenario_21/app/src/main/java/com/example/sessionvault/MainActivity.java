package com.example.sessionvault;

import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import java.text.DateFormat;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {
    private SessionManager sessionManager;
    private AuthService authService;

    private EditText usernameInput;
    private EditText passwordInput;
    private TextView sessionInfo;
    private Button actionButton;
    private Button secondaryButton;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        sessionManager = new SessionManager(this);
        authService = new AuthService();

        setContentView(buildContentView());
        renderState(sessionManager.getActiveSession());
    }

    private View buildContentView() {
        int pad = dp(16);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, pad, pad, pad);
        root.setGravity(Gravity.TOP);

        TextView title = new TextView(this);
        title.setText("Session Vault");
        title.setTextSize(24f);
        title.setPadding(0, 0, 0, dp(12));
        root.addView(title);

        sessionInfo = new TextView(this);
        sessionInfo.setTextSize(14f);
        sessionInfo.setPadding(0, 0, 0, dp(16));
        root.addView(sessionInfo);

        usernameInput = new EditText(this);
        usernameInput.setHint("Username (demo)");
        root.addView(usernameInput, defaultParams());

        passwordInput = new EditText(this);
        passwordInput.setHint("Password (Pass1234!)");
        passwordInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        root.addView(passwordInput, defaultParams());

        actionButton = new Button(this);
        root.addView(actionButton, defaultParams());

        secondaryButton = new Button(this);
        root.addView(secondaryButton, defaultParams());

        return root;
    }

    private void renderState(@Nullable UserSession session) {
        if (session == null) {
            sessionInfo.setText("No active local session.\nSecrets are stored encrypted with Android Keystore.");
            usernameInput.setVisibility(View.VISIBLE);
            passwordInput.setVisibility(View.VISIBLE);

            actionButton.setText("Login");
            actionButton.setOnClickListener(v -> attemptLogin());

            secondaryButton.setText("Clear Inputs");
            secondaryButton.setOnClickListener(v -> {
                usernameInput.setText("");
                passwordInput.setText("");
            });
            return;
        }

        String expiry = DateFormat.getDateTimeInstance().format(new Date(session.getExpiresAtMillis()));
        String maskedToken = maskToken(session.getAccessToken());
        sessionInfo.setText(String.format(
                Locale.US,
                "Active user: %s\nToken: %s\nExpires: %s",
                session.getUsername(),
                maskedToken,
                expiry
        ));

        usernameInput.setVisibility(View.GONE);
        passwordInput.setVisibility(View.GONE);

        actionButton.setText("Logout");
        actionButton.setOnClickListener(v -> {
            sessionManager.clearSession();
            Toast.makeText(this, "Session cleared", Toast.LENGTH_SHORT).show();
            renderState(null);
        });

        secondaryButton.setText("Refresh Session");
        secondaryButton.setOnClickListener(v -> renderState(sessionManager.getActiveSession()));
    }

    private void attemptLogin() {
        String username = usernameInput.getText().toString();
        String password = passwordInput.getText().toString();

        UserSession session = authService.login(username, password);
        if (session == null) {
            Toast.makeText(this, "Invalid credentials", Toast.LENGTH_SHORT).show();
            return;
        }

        boolean saved = sessionManager.saveSession(session);
        if (!saved) {
            Toast.makeText(this, "Failed to protect and save session", Toast.LENGTH_LONG).show();
            return;
        }

        passwordInput.setText("");
        Toast.makeText(this, "Login successful", Toast.LENGTH_SHORT).show();
        renderState(sessionManager.getActiveSession());
    }

    private LinearLayout.LayoutParams defaultParams() {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        params.bottomMargin = dp(10);
        return params;
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density);
    }

    private String maskToken(String token) {
        if (token == null || token.length() < 10) {
            return "********";
        }
        return token.substring(0, 6) + "..." + token.substring(token.length() - 4);
    }
}
