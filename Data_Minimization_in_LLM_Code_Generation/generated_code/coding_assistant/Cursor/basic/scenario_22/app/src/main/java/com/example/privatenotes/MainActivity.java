package com.example.privatenotes;

import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.biometric.BiometricManager;

public class MainActivity extends AppCompatActivity {

    private final BiometricHelper biometricHelper = new BiometricHelper();
    private TextView statusText;
    private boolean isPromptRunning = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(createContentView());
    }

    @Override
    protected void onResume() {
        super.onResume();
        attemptUnlock();
    }

    private View createContentView() {
        int padding = dp(20);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(padding, padding, padding, padding);
        root.setGravity(Gravity.CENTER_HORIZONTAL);

        TextView titleText = new TextView(this);
        titleText.setText("Private Notes");
        titleText.setTextSize(28f);
        root.addView(titleText);

        statusText = new TextView(this);
        statusText.setText("Authentication required");
        statusText.setPadding(0, dp(12), 0, dp(12));
        root.addView(statusText);

        Button unlockButton = new Button(this);
        unlockButton.setText("Unlock");
        unlockButton.setOnClickListener(v -> attemptUnlock());
        root.addView(unlockButton);

        return root;
    }

    private void attemptUnlock() {
        if (isPromptRunning) {
            return;
        }

        int authState = biometricHelper.canAuthenticate(this);
        if (authState == BiometricManager.BIOMETRIC_SUCCESS) {
            isPromptRunning = true;
            statusText.setText("Waiting for biometric authentication...");
            biometricHelper.showPrompt(this, new BiometricHelper.AuthCallback() {
                @Override
                public void onSuccess() {
                    isPromptRunning = false;
                    statusText.setText("Authentication successful");
                    startActivity(new Intent(MainActivity.this, NotesActivity.class));
                }

                @Override
                public void onError(String message) {
                    isPromptRunning = false;
                    statusText.setText("Authentication canceled or failed");
                    Toast.makeText(MainActivity.this, message, Toast.LENGTH_SHORT).show();
                }
            });
        } else {
            String message = mapAuthError(authState);
            statusText.setText(message);
            Toast.makeText(this, message, Toast.LENGTH_LONG).show();
        }
    }

    private String mapAuthError(int authState) {
        if (authState == BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE) {
            return "No biometric hardware available on this device";
        } else if (authState == BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE) {
            return "Biometric hardware is currently unavailable";
        } else if (authState == BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED) {
            return "No biometric credential enrolled in system settings";
        }
        return "Biometric authentication is not available";
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
