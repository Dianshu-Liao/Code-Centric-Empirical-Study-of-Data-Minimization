package com.example.biometricpayment;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;

import com.google.android.material.button.MaterialButton;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.UUID;

public class MainActivity extends AppCompatActivity {

    private static final String AMOUNT = "$12.99";
    private static final String MERCHANT = "Coffee House";
    private static final String CARD_LAST4 = "4242";

    private MaterialButton btnPay;
    private View overlayLoading;
    private ImageView imgFingerprint;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        btnPay = findViewById(R.id.btn_pay);
        overlayLoading = findViewById(R.id.overlay_loading);
        imgFingerprint = findViewById(R.id.img_fingerprint);

        btnPay.setOnClickListener(v -> onPayClicked());
    }

    private void onPayClicked() {
        // 1. Check biometric availability
        int status = BiometricHelper.canAuthenticate(this);

        if (status == BiometricManager.BIOMETRIC_SUCCESS) {
            // Ready — launch biometric prompt
            launchBiometricPrompt();
        } else if (status == BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED) {
            // No biometrics enrolled — fall back gracefully
            Toast.makeText(this,
                    BiometricHelper.getStatusMessage(status),
                    Toast.LENGTH_LONG).show();
            // In production you might offer a PIN fallback here.
            // For this demo we still process the payment.
            processPayment();
        } else {
            // Hardware missing / unavailable
            Toast.makeText(this,
                    BiometricHelper.getStatusMessage(status),
                    Toast.LENGTH_LONG).show();
            processPayment();
        }
    }

    private void launchBiometricPrompt() {
        BiometricHelper.authenticate(
                this,
                getString(R.string.biometric_title),
                getString(R.string.biometric_reason),
                getString(R.string.biometric_negative),
                new BiometricHelper.AuthCallback() {
                    @Override
                    public void onSuccess(@NonNull BiometricPrompt.AuthenticationResult result) {
                        // User authenticated — authorize payment
                        processPayment();
                    }

                    @Override
                    public void onFailure(int errorCode, @NonNull CharSequence errString) {
                        // Transient failure — the prompt stays visible
                    }

                    @Override
                    public void onError(int errorCode, @NonNull CharSequence errString) {
                        // Terminal error (user cancelled, too many attempts, etc.)
                        showPaymentFailed(
                                getString(R.string.payment_failed),
                                errString.toString());
                    }
                });
    }

    private void processPayment() {
        showLoading(true);

        // Simulate a short network call to the payment processor
        btnPay.postDelayed(() -> {
            showLoading(false);

            // Simulate success (in production, this comes from your backend)
            boolean success = true;

            if (success) {
                navigateToPaymentResult(true,
                        UUID.randomUUID().toString().substring(0, 8).toUpperCase(),
                        AMOUNT);
            } else {
                showPaymentFailed(
                        getString(R.string.payment_failed),
                        "The transaction was declined by your bank.");
            }
        }, 1500);
    }

    private void showPaymentFailed(String title, String message) {
        navigateToPaymentResult(false, null, AMOUNT);
    }

    private void navigateToPaymentResult(boolean success,
                                         String transactionId,
                                         String amount) {
        Intent intent = new Intent(this, PaymentActivity.class);
        intent.putExtra(PaymentActivity.EXTRA_SUCCESS, success);
        intent.putExtra(PaymentActivity.EXTRA_TRANSACTION_ID, transactionId);
        intent.putExtra(PaymentActivity.EXTRA_AMOUNT, amount);
        intent.putExtra(PaymentActivity.EXTRA_MERCHANT, MERCHANT);
        intent.putExtra(PaymentActivity.EXTRA_CARD_LAST4, CARD_LAST4);
        startActivity(intent);
        finish(); // Remove payment screen from back stack
    }

    private void showLoading(boolean show) {
        overlayLoading.setVisibility(show ? View.VISIBLE : View.GONE);
        btnPay.setEnabled(!show);
    }
}
