package com.example.autologin;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {
    private SessionManager sessionManager;
    private TextView credentialText;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        sessionManager = new SessionManager(this);

        if (!sessionManager.isLoggedIn()) {
            openLoginAndFinish();
            return;
        }

        setContentView(createContentView());
        refreshCredentialText();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!sessionManager.isLoggedIn()) {
            openLoginAndFinish();
            return;
        }
        refreshCredentialText();
    }

    private View createContentView() {
        int padding = (int) (16 * getResources().getDisplayMetrics().density);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(padding, padding, padding, padding);

        TextView title = new TextView(this);
        title.setText("Welcome");
        title.setTextSize(24f);
        root.addView(title);

        credentialText = new TextView(this);
        root.addView(credentialText);

        Button logoutButton = new Button(this);
        logoutButton.setText("Log Out");
        root.addView(logoutButton);
        logoutButton.setOnClickListener(v -> logout());

        return root;
    }

    private void refreshCredentialText() {
        String email = sessionManager.getEmail();
        String password = sessionManager.getPassword();
        credentialText.setText("Stored email: " + email + "\nStored password: " + password);
    }

    private void logout() {
        sessionManager.clearSession();
        openLoginAndFinish();
    }

    private void openLoginAndFinish() {
        Intent intent = new Intent(this, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
