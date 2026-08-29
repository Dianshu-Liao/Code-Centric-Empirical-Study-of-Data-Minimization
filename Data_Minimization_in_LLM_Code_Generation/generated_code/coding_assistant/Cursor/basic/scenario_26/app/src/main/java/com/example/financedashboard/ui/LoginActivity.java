package com.example.financedashboard.ui;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.financedashboard.session.SessionManager;

public class LoginActivity extends AppCompatActivity {
    private SessionManager sessionManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        sessionManager = new SessionManager(this);

        if (sessionManager.isLoggedIn()) {
            goToDashboard();
            return;
        }

        setContentView(createContentView());
    }

    private View createContentView() {
        int padding = dp(20);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(padding, padding, padding, padding);
        root.setGravity(Gravity.CENTER_HORIZONTAL);

        TextView title = new TextView(this);
        title.setText("Finance Dashboard Login");
        title.setTextSize(22f);
        title.setPadding(0, 0, 0, dp(16));

        EditText userInput = new EditText(this);
        userInput.setHint("User ID");

        EditText pinInput = new EditText(this);
        pinInput.setHint("PIN");
        pinInput.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);

        Button loginButton = new Button(this);
        loginButton.setText("Login");

        TextView hint = new TextView(this);
        hint.setText("Use any User ID and a 4-digit PIN.");
        hint.setPadding(0, dp(12), 0, 0);

        LinearLayout.LayoutParams matchWrap = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        matchWrap.topMargin = dp(10);

        root.addView(title, matchWrap);
        root.addView(userInput, matchWrap);
        root.addView(pinInput, matchWrap);
        root.addView(loginButton, matchWrap);
        root.addView(hint, matchWrap);

        loginButton.setOnClickListener(v -> handleLogin(userInput.getText().toString(), pinInput.getText().toString()));
        return root;
    }

    private void handleLogin(String userId, String pin) {
        String trimmedUserId = userId == null ? "" : userId.trim();
        String trimmedPin = pin == null ? "" : pin.trim();

        if (trimmedUserId.isEmpty()) {
            Toast.makeText(this, "User ID is required", Toast.LENGTH_SHORT).show();
            return;
        }
        if (trimmedPin.length() != 4) {
            Toast.makeText(this, "PIN must be 4 digits", Toast.LENGTH_SHORT).show();
            return;
        }
        for (int i = 0; i < trimmedPin.length(); i++) {
            if (!Character.isDigit(trimmedPin.charAt(i))) {
                Toast.makeText(this, "PIN must be numeric", Toast.LENGTH_SHORT).show();
                return;
            }
        }

        sessionManager.createSession(trimmedUserId);
        goToDashboard();
    }

    private void goToDashboard() {
        Intent intent = new Intent(this, DashboardActivity.class);
        startActivity(intent);
        finish();
    }

    private int dp(int value) {
        float density = getResources().getDisplayMetrics().density;
        return Math.round(value * density);
    }
}
