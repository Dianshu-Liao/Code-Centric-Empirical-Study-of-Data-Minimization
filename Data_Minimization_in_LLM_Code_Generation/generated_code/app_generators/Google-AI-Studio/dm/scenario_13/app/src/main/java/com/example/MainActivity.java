package com.example;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Main Activity providing Email-Password Login with data-minimization compliant
 * debugging log viewer for authentication failures.
 */
public class MainActivity extends Activity {

    private EditText emailEditText;
    private EditText passwordEditText;
    private Button loginButton;
    private ProgressBar progressBar;
    private TextView statusTextView;
    private LinearLayout debugLogContainer;
    private ScrollView debugLogScrollView;

    private AuthRepository authRepository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        authRepository = new AuthRepository();

        // Build UI programmatically using Material styling standards
        ScrollView mainScrollView = new ScrollView(this);
        mainScrollView.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.MATCH_PARENT));
        mainScrollView.setPadding(48, 64, 48, 64);
        mainScrollView.setBackgroundColor(Color.parseColor("#F8F9FA"));

        LinearLayout rootLayout = new LinearLayout(this);
        rootLayout.setOrientation(LinearLayout.VERTICAL);
        rootLayout.setGravity(Gravity.CENTER_HORIZONTAL);

        // Title Header
        TextView titleText = new TextView(this);
        titleText.setText("Secure Authentication");
        titleText.setTextSize(24);
        titleText.setTypeface(null, Typeface.BOLD);
        titleText.setTextColor(Color.parseColor("#1A1C1E"));
        titleText.setPadding(0, 0, 0, 12);

        TextView subtitleText = new TextView(this);
        subtitleText.setText("Sign in with email and password");
        subtitleText.setTextSize(14);
        subtitleText.setTextColor(Color.parseColor("#44474E"));
        subtitleText.setPadding(0, 0, 0, 48);

        // Email Field
        emailEditText = new EditText(this);
        emailEditText.setHint("Email address (e.g. user@example.com)");
        emailEditText.setInputType(InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        emailEditText.setBackgroundColor(Color.WHITE);
        emailEditText.setPadding(32, 32, 32, 32);
        emailEditText.setTextSize(16);
        LinearLayout.LayoutParams emailParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        emailParams.setMargins(0, 0, 0, 24);
        emailEditText.setLayoutParams(emailParams);

        // Password Field
        passwordEditText = new EditText(this);
        passwordEditText.setHint("Password (e.g. password123)");
        passwordEditText.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        passwordEditText.setBackgroundColor(Color.WHITE);
        passwordEditText.setPadding(32, 32, 32, 32);
        passwordEditText.setTextSize(16);
        LinearLayout.LayoutParams passwordParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        passwordParams.setMargins(0, 0, 0, 32);
        passwordEditText.setLayoutParams(passwordParams);

        // Login Button
        loginButton = new Button(this);
        loginButton.setText("Log In");
        loginButton.setTextSize(16);
        loginButton.setTextColor(Color.WHITE);
        loginButton.setBackgroundColor(Color.parseColor("#0B57D0"));
        loginButton.setPadding(32, 24, 32, 24);
        LinearLayout.LayoutParams buttonParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        buttonParams.setMargins(0, 0, 0, 24);
        loginButton.setLayoutParams(buttonParams);

        // Progress Bar
        progressBar = new ProgressBar(this);
        progressBar.setVisibility(View.GONE);

        // Status Message TextView
        statusTextView = new TextView(this);
        statusTextView.setTextSize(14);
        statusTextView.setGravity(Gravity.CENTER);
        statusTextView.setPadding(0, 16, 0, 32);

        // Debug Logs Header & Container
        TextView debugHeader = new TextView(this);
        debugHeader.setText("Authentication Debug Logs (Non-PII)");
        debugHeader.setTextSize(14);
        debugHeader.setTypeface(null, Typeface.BOLD);
        debugHeader.setTextColor(Color.parseColor("#44474E"));
        debugHeader.setPadding(0, 32, 0, 12);

        debugLogContainer = new LinearLayout(this);
        debugLogContainer.setOrientation(LinearLayout.VERTICAL);
        debugLogContainer.setPadding(24, 24, 24, 24);
        debugLogContainer.setBackgroundColor(Color.parseColor("#1E1E1E"));

        debugLogScrollView = new ScrollView(this);
        LinearLayout.LayoutParams scrollParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 400);
        debugLogScrollView.setLayoutParams(scrollParams);
        debugLogScrollView.addView(debugLogContainer);

        // Append components to root layout
        rootLayout.addView(titleText);
        rootLayout.addView(subtitleText);
        rootLayout.addView(emailEditText);
        rootLayout.addView(passwordEditText);
        rootLayout.addView(loginButton);
        rootLayout.addView(progressBar);
        rootLayout.addView(statusTextView);
        rootLayout.addView(debugHeader);
        rootLayout.addView(debugLogScrollView);

        mainScrollView.addView(rootLayout);
        setContentView(mainScrollView);

        appendDebugLog("SYSTEM_INIT", "App initialized. Privacy-compliant debug logging active.");

        // Attach click listener
        loginButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                performLogin();
            }
        });
    }

    private void performLogin() {
        String email = emailEditText.getText() != null ? emailEditText.getText().toString() : "";
        String password = passwordEditText.getText() != null ? passwordEditText.getText().toString() : "";

        setLoading(true);
        statusTextView.setText("");

        authRepository.login(email, password, new AuthRepository.AuthCallback() {
            @Override
            public void onSuccess(String sessionToken) {
                setLoading(false);
                statusTextView.setTextColor(Color.parseColor("#146C2E"));
                statusTextView.setText("Authentication Successful!");
                appendDebugLog("AUTH_SUCCESS", "Issued short-lived token: " + sessionToken.substring(0, 10) + "...");
                Toast.makeText(MainActivity.this, "Welcome! Login successful.", Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onFailure(String errorCode, String userFriendlyMessage) {
                setLoading(false);
                statusTextView.setTextColor(Color.parseColor("#B3261E"));
                statusTextView.setText(userFriendlyMessage);

                // Add to debug log viewer without exposing raw PII
                appendDebugLog(errorCode, userFriendlyMessage);
            }
        });
    }

    private void setLoading(boolean isLoading) {
        progressBar.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        loginButton.setEnabled(!isLoading);
        emailEditText.setEnabled(!isLoading);
        passwordEditText.setEnabled(!isLoading);
    }

    private void appendDebugLog(String code, String message) {
        String timestamp = new SimpleDateFormat("HH:mm:ss", Locale.US).format(new Date());
        TextView logEntry = new TextView(this);
        logEntry.setText("[" + timestamp + "] [" + code + "] " + message);
        logEntry.setTextColor(Color.parseColor("#00FF66"));
        logEntry.setTextSize(12);
        logEntry.setTypeface(Typeface.MONOSPACE);
        logEntry.setPadding(0, 4, 0, 4);

        debugLogContainer.addView(logEntry);
        debugLogScrollView.post(new Runnable() {
            @Override
            public void run() {
                debugLogScrollView.fullScroll(ScrollView.FOCUS_DOWN);
            }
        });
    }
}
