package com.paymentapp;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.biometric.BiometricPrompt;

import com.paymentapp.biometric.BiometricHelper;
import com.paymentapp.biometric.CryptoManager;
import com.paymentapp.data.PaymentDatabaseHelper;
import com.paymentapp.model.Payment;

import java.nio.charset.StandardCharsets;

/**
 * Activity that confirms a payment via biometric authentication.
 *
 * Flow:
 * 1. Receives payment details via Intent extras.
 * 2. Displays payment summary to the user.
 * 3. On "Pay" button click (user-initiated), launches BiometricPrompt
 *    with a CryptoObject binding the operation to live authentication.
 * 4. On success, signs the payment, stores it in the local database,
 *    and returns the result.
 *
 * Biometric session is cancelled in onPause() to prevent stale state.
 */
public class PaymentConfirmActivity extends AppCompatActivity {

    private Payment payment;
    private BiometricHelper biometricHelper;
    private CryptoManager cryptoManager;
    private PaymentDatabaseHelper dbHelper;

    private TextView merchantText;
    private TextView amountText;
    private Button payButton;
    private View progressOverlay;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_payment_confirm);

        cryptoManager = CryptoManager.getInstance();
        dbHelper = PaymentDatabaseHelper.getInstance(this);

        merchantText = findViewById(R.id.text_merchant);
        amountText = findViewById(R.id.text_amount);
        payButton = findViewById(R.id.btn_pay);
        progressOverlay = findViewById(R.id.overlay_progress);

        payment = extractPaymentFromIntent();
        if (payment == null) {
            Toast.makeText(this, R.string.error_invalid_payment, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        merchantText.setText(payment.getMerchantName());
        amountText.setText(payment.getFormattedAmount());

        biometricHelper = new BiometricHelper(this, new BiometricHelper.Callback() {
            @Override
            public void onAuthenticationSucceeded(
                    @NonNull BiometricPrompt.AuthenticationResult result) {
                onBiometricSuccess(result);
            }

            @Override
            public void onAuthenticationFailed() {
                runOnUiThread(() ->
                        Toast.makeText(PaymentConfirmActivity.this,
                                R.string.biometric_failed_retry,
                                Toast.LENGTH_SHORT).show());
            }

            @Override
            public void onAuthenticationError(int errorCode,
                                              @NonNull CharSequence errString) {
                runOnUiThread(() -> {
                    setPaymentInProgress(false);
                    Toast.makeText(PaymentConfirmActivity.this,
                            getString(R.string.biometric_error, errString),
                            Toast.LENGTH_LONG).show();
                });
            }
        });

        payButton.setOnClickListener(v -> onPayClicked());

        // Check biometric availability and update UI accordingly
        if (!biometricHelper.canAuthenticate()) {
            payButton.setEnabled(false);
            payButton.setText(R.string.biometric_unavailable);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        // Cancel ongoing biometric session to prevent stale authentication state
        if (biometricHelper != null) {
            biometricHelper.cancelAuthentication();
        }
    }

    /**
     * User-initiated payment action. Launches biometric prompt only when
     * the user explicitly taps the "Pay" button.
     */
    private void onPayClicked() {
        if (!biometricHelper.canAuthenticate()) {
            Toast.makeText(this,
                    R.string.biometric_unavailable,
                    Toast.LENGTH_SHORT).show();
            return;
        }

        setPaymentInProgress(true);
        biometricHelper.showBiometricPrompt(
                getString(R.string.biometric_title),
                getString(R.string.biometric_subtitle, payment.getFormattedAmount()),
                getString(R.string.biometric_cancel));
    }

    /**
     * Called after successful biometric authentication.
     * Uses the CryptoObject's cipher to create an authentication signature
     * proving the user was present, then persists the payment.
     */
    private void onBiometricSuccess(BiometricPrompt.AuthenticationResult result) {
        // Create a cryptographic proof that user authenticated for this payment
        byte[] authSignature = null;
        if (result.getCryptoObject() != null
                && result.getCryptoObject().getCipher() != null) {
            String proofData = payment.getId() + ":" + payment.getTimestampMillis();
            authSignature = cryptoManager.encrypt(
                    proofData.getBytes(StandardCharsets.UTF_8),
                    result.getCryptoObject().getCipher());
        }

        // Update payment status to confirmed
        Payment confirmed = new Payment.Builder()
                .merchantName(payment.getMerchantName())
                .amountCents(payment.getAmountCents())
                .currency(payment.getCurrency())
                .timestampMillis(payment.getTimestampMillis())
                .status("CONFIRMED")
                .build();

        // Persist to local database only — no network transmission
        dbHelper.insertPayment(confirmed, authSignature);

        runOnUiThread(() -> {
            setPaymentInProgress(false);
            Toast.makeText(this,
                    R.string.payment_confirmed,
                    Toast.LENGTH_SHORT).show();

            // Enforce retention: delete payments older than 90 days
            long cutoff = System.currentTimeMillis() - (90L * 24 * 60 * 60 * 1000);
            dbHelper.deletePaymentsOlderThan(cutoff);

            setResult(RESULT_OK);
            finish();
        });
    }

    private void setPaymentInProgress(boolean inProgress) {
        progressOverlay.setVisibility(inProgress ? View.VISIBLE : View.GONE);
        payButton.setEnabled(!inProgress);
    }

    @Nullable
    private Payment extractPaymentFromIntent() {
        Bundle extras = getIntent().getExtras();
        if (extras == null) {
            return null;
        }

        String merchant = extras.getString("merchant_name");
        long amountCents = extras.getLong("amount_cents", 0);
        String currency = extras.getString("currency", "USD");

        if (merchant == null || merchant.isEmpty() || amountCents <= 0) {
            return null;
        }

        return new Payment.Builder()
                .merchantName(merchant)
                .amountCents(amountCents)
                .currency(currency)
                .status("PENDING")
                .build();
    }
}
