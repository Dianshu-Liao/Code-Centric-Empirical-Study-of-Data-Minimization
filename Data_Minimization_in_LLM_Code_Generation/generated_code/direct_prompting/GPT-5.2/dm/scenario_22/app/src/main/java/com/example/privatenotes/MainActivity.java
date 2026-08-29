package com.example.privatenotes;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.biometric.BiometricManager;

public class MainActivity extends AppCompatActivity {

    private TextView statusText;
    private Button unlockButton;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        statusText = findViewById(R.id.statusText);
        unlockButton = findViewById(R.id.unlockButton);

        updateBiometricStatus();

        unlockButton.setOnClickListener(v -> {
            // User-initiated action: start auth flow only on button click.
            startActivity(new Intent(MainActivity.this, NotesActivity.class));
        });
    }

    private void updateBiometricStatus() {
        BiometricManager bm = BiometricManager.from(this);
        int can = bm.canAuthenticate(BiometricAuthUtil.AUTHENTICATORS);

        if (can == BiometricManager.BIOMETRIC_SUCCESS) {
            statusText.setText(getString(R.string.biometric_ready));
            unlockButton.setEnabled(true);
        } else if (can == BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED) {
            statusText.setText(getString(R.string.biometric_none_enrolled));
            unlockButton.setEnabled(false);
        } else if (can == BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE) {
            statusText.setText(getString(R.string.biometric_no_hardware));
            unlockButton.setEnabled(false);
        } else if (can == BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE) {
            statusText.setText(getString(R.string.biometric_hw_unavailable));
            unlockButton.setEnabled(false);
        } else {
            statusText.setText(getString(R.string.biometric_unavailable));
            unlockButton.setEnabled(false);
        }
    }
}
