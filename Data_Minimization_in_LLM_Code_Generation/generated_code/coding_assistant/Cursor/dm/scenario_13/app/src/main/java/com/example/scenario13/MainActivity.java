package com.example.scenario13;

import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {
    private AuthManager authManager;
    private EditText emailInput;
    private EditText passwordInput;
    private TextView statusText;
    private Button loginButton;
    private Button logoutButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        authManager = new AuthManager(this);
        setContentView(buildContentView());
        refreshSessionStatus();
    }

    private LinearLayout buildContentView() {
        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(48, 48, 48, 48);
        container.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        ));

        emailInput = new EditText(this);
        emailInput.setHint("Email");
        emailInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);

        passwordInput = new EditText(this);
        passwordInput.setHint("Password");
        passwordInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);

        loginButton = new Button(this);
        loginButton.setText("Log In");
        loginButton.setOnClickListener(v -> attemptLogin());

        logoutButton = new Button(this);
        logoutButton.setText("Log Out");
        logoutButton.setOnClickListener(v -> {
            authManager.logout();
            statusText.setText("Session cleared.");
            refreshSessionStatus();
        });

        statusText = new TextView(this);
        statusText.setGravity(Gravity.CENTER_HORIZONTAL);
        statusText.setPadding(0, 40, 0, 0);

        container.addView(emailInput);
        container.addView(passwordInput);
        container.addView(loginButton);
        container.addView(logoutButton);
        container.addView(statusText);
        return container;
    }

    private void attemptLogin() {
        setLoadingState(true);
        String email = emailInput.getText().toString().trim();
        String password = passwordInput.getText().toString();

        authManager.login(email, password, result -> {
            setLoadingState(false);
            if (result.isSuccess()) {
                statusText.setText("Authenticated.");
            } else {
                statusText.setText(result.getMessage());
            }
            refreshSessionStatus();
        });
    }

    private void refreshSessionStatus() {
        boolean hasSession = authManager.hasValidSession();
        logoutButton.setEnabled(hasSession);
        if (hasSession && statusText.getText().toString().isEmpty()) {
            statusText.setText("Active session available.");
        }
    }

    private void setLoadingState(boolean loading) {
        loginButton.setEnabled(!loading);
        if (loading) {
            statusText.setText("Signing in...");
        }
    }
}
