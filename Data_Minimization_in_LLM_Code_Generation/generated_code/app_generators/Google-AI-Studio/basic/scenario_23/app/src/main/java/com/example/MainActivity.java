package com.example;

import android.os.Bundle;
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

    private TextView tvStatus;
    private TextView tvAmount;
    private TextView tvMerchant;
    private Button btnPay;

    private BiometricPrompt biometricPrompt;
    private BiometricPrompt.PromptInfo promptInfo;
    private PaymentManager paymentManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        tvStatus = findViewById(R.id.tvStatus);
        tvAmount = findViewById(R.id.tvAmount);
        tvMerchant = findViewById(R.id.tvMerchant);
        btnPay = findViewById(R.id.btnPay);

        paymentManager = new PaymentManager("Coffee Shop Inc.", "$12.50");

        tvMerchant.setText("Merchant: " + paymentManager.getMerchant());
        tvAmount.setText("Amount: " + paymentManager.getAmount());

        checkBiometricSupport();
        setupBiometricPrompt();

        btnPay.setOnClickListener(v -> {
            if (BiometricHelper.canAuthenticate(this)) {
                biometricPrompt.authenticate(promptInfo);
            } else {
                Toast.makeText(this, "Biometric authentication not available or configured.", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void checkBiometricSupport() {
        int canAuth = BiometricHelper.getBiometricStatus(this);
        switch (canAuth) {
            case BiometricManager.BIOMETRIC_SUCCESS:
                tvStatus.setText("Biometric hardware available. Ready for payment.");
                btnPay.setEnabled(true);
                break;
            case BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE:
                tvStatus.setText("No biometric hardware detected on this device.");
                btnPay.setEnabled(false);
                break;
            case BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE:
                tvStatus.setText("Biometric hardware is currently unavailable.");
                btnPay.setEnabled(false);
                break;
            case BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED:
                tvStatus.setText("No biometrics enrolled. Please register a fingerprint or face in Settings.");
                btnPay.setEnabled(false);
                break;
            default:
                tvStatus.setText("Biometric authentication unavailable.");
                btnPay.setEnabled(false);
                break;
        }
    }

    private void setupBiometricPrompt() {
        Executor executor = ContextCompat.getMainExecutor(this);

        biometricPrompt = new BiometricPrompt(MainActivity.this, executor, new BiometricPrompt.AuthenticationCallback() {
            @Override
            public void onAuthenticationError(int errorCode, @NonNull CharSequence errString) {
                super.onAuthenticationError(errorCode, errString);
                tvStatus.setText("Authentication Error: " + errString);
                Toast.makeText(getApplicationContext(), "Auth Error: " + errString, Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onAuthenticationSucceeded(@NonNull BiometricPrompt.AuthenticationResult result) {
                super.onAuthenticationSucceeded(result);
                tvStatus.setText("Authentication Succeeded!");
                processPayment();
            }

            @Override
            public void onAuthenticationFailed() {
                super.onAuthenticationFailed();
                tvStatus.setText("Authentication Failed. Please try again.");
                Toast.makeText(getApplicationContext(), "Auth Failed", Toast.LENGTH_SHORT).show();
            }
        });

        promptInfo = new BiometricPrompt.PromptInfo.Builder()
                .setTitle("Confirm Payment")
                .setSubtitle("Authenticate using your biometric credential to approve payment of " + paymentManager.getAmount())
                .setNegativeButtonText("Cancel")
                .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG | BiometricManager.Authenticators.BIOMETRIC_WEAK)
                .build();
    }

    private void processPayment() {
        boolean success = paymentManager.executePayment();
        if (success) {
            tvStatus.setText("Payment Confirmed! Transaction ID: " + paymentManager.getTransactionId());
            btnPay.setEnabled(false);
            btnPay.setText("Paid");
            Toast.makeText(this, "Payment Successful!", Toast.LENGTH_LONG).show();
        } else {
            tvStatus.setText("Payment Processing Failed.");
        }
    }
}
