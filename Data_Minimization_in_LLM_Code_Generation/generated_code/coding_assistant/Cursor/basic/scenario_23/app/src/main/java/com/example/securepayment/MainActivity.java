package com.example.securepayment;

import android.content.SharedPreferences;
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
import androidx.biometric.BiometricManager;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.UUID;

public class MainActivity extends AppCompatActivity {

    private static final String PREFS = "secure_payment_prefs";
    private static final String KEY_LAST_RECEIPT = "last_receipt";

    private final BiometricAuthHelper biometricAuthHelper = new BiometricAuthHelper();

    private EditText payeeInput;
    private EditText amountInput;
    private EditText noteInput;
    private TextView statusText;
    private TextView receiptText;
    private boolean authInProgress = false;
    private PaymentRequest pendingPaymentRequest;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(createContentView());
        loadLastReceipt();
    }

    private View createContentView() {
        int padding = dp(16);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(padding, padding, padding, padding);
        root.setGravity(Gravity.TOP);

        TextView title = new TextView(this);
        title.setText("Secure Payment");
        title.setTextSize(28f);
        root.addView(title);

        statusText = new TextView(this);
        statusText.setText("Ready to create payment");
        statusText.setPadding(0, dp(8), 0, dp(12));
        root.addView(statusText);

        payeeInput = new EditText(this);
        payeeInput.setHint("Payee name");
        root.addView(payeeInput, defaultParams());

        amountInput = new EditText(this);
        amountInput.setHint("Amount (e.g. 24.99)");
        amountInput.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        LinearLayout.LayoutParams amountParams = defaultParams();
        amountParams.topMargin = dp(10);
        root.addView(amountInput, amountParams);

        noteInput = new EditText(this);
        noteInput.setHint("Payment note (optional)");
        LinearLayout.LayoutParams noteParams = defaultParams();
        noteParams.topMargin = dp(10);
        root.addView(noteInput, noteParams);

        Button confirmButton = new Button(this);
        confirmButton.setText("Confirm Payment");
        confirmButton.setOnClickListener(v -> requestPaymentConfirmation());
        LinearLayout.LayoutParams buttonParams = defaultParams();
        buttonParams.topMargin = dp(14);
        root.addView(confirmButton, buttonParams);

        receiptText = new TextView(this);
        receiptText.setPadding(0, dp(16), 0, 0);
        receiptText.setText("Last receipt: none");
        root.addView(receiptText);

        return root;
    }

    private void requestPaymentConfirmation() {
        if (authInProgress) {
            return;
        }

        PaymentRequest request = buildPaymentRequest();
        if (request == null) {
            return;
        }

        int authCapability = biometricAuthHelper.canAuthenticate(this);
        if (authCapability != BiometricManager.BIOMETRIC_SUCCESS) {
            String errorMessage = mapBiometricAvailabilityError(authCapability);
            statusText.setText(errorMessage);
            Toast.makeText(this, errorMessage, Toast.LENGTH_LONG).show();
            return;
        }

        pendingPaymentRequest = request;
        authInProgress = true;
        statusText.setText("Waiting for biometric authentication...");
        biometricAuthHelper.authenticateForPayment(this, new BiometricAuthHelper.AuthCallback() {
            @Override
            public void onSuccess() {
                authInProgress = false;
                if (pendingPaymentRequest != null) {
                    confirmPayment(pendingPaymentRequest);
                    pendingPaymentRequest = null;
                }
            }

            @Override
            public void onError(String message) {
                authInProgress = false;
                pendingPaymentRequest = null;
                statusText.setText("Payment canceled");
                Toast.makeText(MainActivity.this, message, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private PaymentRequest buildPaymentRequest() {
        String payee = payeeInput.getText().toString().trim();
        String amountText = amountInput.getText().toString().trim();
        String note = noteInput.getText().toString().trim();

        if (payee.isEmpty()) {
            Toast.makeText(this, "Please enter a payee name", Toast.LENGTH_SHORT).show();
            return null;
        }

        if (amountText.isEmpty()) {
            Toast.makeText(this, "Please enter an amount", Toast.LENGTH_SHORT).show();
            return null;
        }

        double amount;
        try {
            amount = Double.parseDouble(amountText);
        } catch (NumberFormatException e) {
            Toast.makeText(this, "Invalid amount format", Toast.LENGTH_SHORT).show();
            return null;
        }

        if (amount <= 0.0) {
            Toast.makeText(this, "Amount must be greater than 0", Toast.LENGTH_SHORT).show();
            return null;
        }

        return new PaymentRequest(payee, amount, note);
    }

    private void confirmPayment(PaymentRequest request) {
        String transactionId = UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.US);
        String timestamp = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(new Date());

        String receipt = "Transaction: " + transactionId
                + "\nPayee: " + request.payee
                + "\nAmount: $" + String.format(Locale.US, "%.2f", request.amount)
                + "\nNote: " + (request.note.isEmpty() ? "-" : request.note)
                + "\nTime: " + timestamp
                + "\nStatus: CONFIRMED";

        statusText.setText("Payment confirmed");
        receiptText.setText("Last receipt:\n" + receipt);
        saveLastReceipt(receipt);
        Toast.makeText(this, "Payment confirmed", Toast.LENGTH_SHORT).show();
    }

    private String mapBiometricAvailabilityError(int errorCode) {
        if (errorCode == BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE) {
            return "Biometric hardware is not available";
        }
        if (errorCode == BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE) {
            return "Biometric hardware is currently unavailable";
        }
        if (errorCode == BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED) {
            return "No biometric credential is enrolled on this device";
        }
        return "Biometric authentication is not available";
    }

    private void loadLastReceipt() {
        SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        String receipt = prefs.getString(KEY_LAST_RECEIPT, "");
        if (receipt.isEmpty()) {
            receiptText.setText("Last receipt: none");
        } else {
            receiptText.setText("Last receipt:\n" + receipt);
        }
    }

    private void saveLastReceipt(String receipt) {
        SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        prefs.edit().putString(KEY_LAST_RECEIPT, receipt).apply();
    }

    private LinearLayout.LayoutParams defaultParams() {
        return new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private static class PaymentRequest {
        final String payee;
        final double amount;
        final String note;

        PaymentRequest(String payee, double amount, String note) {
            this.payee = payee;
            this.amount = amount;
            this.note = note;
        }
    }
}
