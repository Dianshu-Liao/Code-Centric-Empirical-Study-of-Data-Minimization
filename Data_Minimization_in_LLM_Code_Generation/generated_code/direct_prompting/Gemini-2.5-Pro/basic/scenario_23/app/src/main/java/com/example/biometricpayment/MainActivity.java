package com.example.biometricpayment;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;

import java.util.concurrent.Executor;

public class MainActivity extends AppCompatActivity {

    private TextView authStatusTextView;
    private Button confirmPaymentButton;

    private Executor executor;
    private BiometricPrompt biometricPrompt;
    private BiometricPrompt.PromptInfo promptInfo;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        authStatusTextView = findViewById(R.id.authStatusTextView);
        confirmPaymentButton = findViewById(R.id.confirmPaymentButton);

        // Initialize Biometric components
        executor = ContextCompat.getMainExecutor(this);
        biometricPrompt = new BiometricPrompt(MainActivity.this, executor, new BiometricPrompt.AuthenticationCallback() {
            @Override
            public void onAuthenticationError(int errorCode, @NonNull CharSequence errString) {
                super.onAuthenticationError(errorCode, errString);
                // Handle error, e.g., user canceled the prompt
                if (errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON || errorCode == BiometricPrompt.ERROR_USER_CANCELED) {
                    authStatusTextView.setText(R.string.auth_error_user_canceled);
                } else {
                    authStatusTextView.setText(getString(R.string.auth_error_format, errString));
                }
            }

            @Override
            public void onAuthenticationSucceeded(@NonNull BiometricPrompt.AuthenticationResult result) {
                super.onAuthenticationSucceeded(result);
                // Authentication was successful, proceed with payment confirmation
                authStatusTextView.setText(R.string.auth_success);
                // In a real app, you would now call your payment processing logic.
                Toast.makeText(getApplicationContext(), "Payment Confirmed!", Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onAuthenticationFailed() {
                super.onAuthenticationFailed();
                // Biometric is valid but not recognized
                authStatusTextView.setText(R.string.auth_failed);
            }
        });

        // Configure the Biometric Prompt dialog
        promptInfo = new BiometricPrompt.PromptInfo.Builder()
                .setTitle(getString(R.string.biometric_prompt_title))
                .setSubtitle(getString(R.string.biometric_prompt_subtitle))
                .setNegativeButtonText(getString(R.string.biometric_prompt_negative_button))
                .build();

        // Set click listener for the payment button
        confirmPaymentButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                checkBiometricSupportAndAuthenticate();
            }
        });
    }

    private void checkBiometricSupportAndAuthenticate() {
        BiometricManager biometricManager = BiometricManager.from(this);
        switch (biometricManager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG | BiometricManager.Authenticators.BIOMETRIC_WEAK)) {
            case BiometricManager.BIOMETRIC_SUCCESS:
                // The user can authenticate with biometrics, show the prompt
                authStatusTextView.setText(R.string.status_default);
                biometricPrompt.authenticate(promptInfo);
                break;
            case BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE:
                authStatusTextView.setText(R.string.biometric_unavailable_hw);
                Toast.makeText(this, R.string.biometric_unavailable_hw, Toast.LENGTH_LONG).show();
                break;
            case BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE:
                authStatusTextView.setText(R.string.biometric_unavailable);
                Toast.makeText(this, R.string.biometric_unavailable, Toast.LENGTH_LONG).show();
                break;
            case BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED:
                authStatusTextView.setText(R.string.biometric_unavailable_enrolled);
                Toast.makeText(this, R.string.biometric_unavailable_enrolled, Toast.LENGTH_LONG).show();
                // Optionally, prompt the user to enroll a biometric
                // final Intent enrollIntent = new Intent(Settings.ACTION_BIOMETRIC_ENROLL);
                // enrollIntent.putExtra(Settings.EXTRA_BIOMETRIC_AUTHENTICATORS_ALLOWED,
                //         BIOMETRIC_STRONG | DEVICE_CREDENTIAL);
                // startActivity(enrollIntent);
                break;
            default:
                authStatusTextView.setText(R.string.biometric_unavailable);
                Toast.makeText(this, R.string.biometric_unavailable, Toast.LENGTH_LONG).show();
                break;
        }
    }
}
