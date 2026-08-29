package com.paymentapp;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

/**
 * Main entry point. Collects payment details (merchant name and amount)
 * and navigates to PaymentConfirmActivity for biometric confirmation.
 *
 * No permissions are requested at launch — the USE_BIOMETRIC permission
 * is only exercised when the user explicitly taps "Continue to Payment"
 * and reaches PaymentConfirmActivity.
 */
public class MainActivity extends AppCompatActivity {

    private static final int REQUEST_CONFIRM_PAYMENT = 1001;

    private EditText merchantInput;
    private EditText amountInput;
    private Button continueButton;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        merchantInput = findViewById(R.id.input_merchant);
        amountInput = findViewById(R.id.input_amount);
        continueButton = findViewById(R.id.btn_continue);

        TextWatcher inputWatcher = new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}

            @Override
            public void afterTextChanged(Editable s) {
                updateContinueButton();
            }
        };

        merchantInput.addTextChangedListener(inputWatcher);
        amountInput.addTextChangedListener(inputWatcher);

        continueButton.setOnClickListener(v -> onContinueClicked());
        updateContinueButton();
    }

    private void updateContinueButton() {
        String merchant = merchantInput.getText().toString().trim();
        String amountStr = amountInput.getText().toString().trim();

        boolean valid = !merchant.isEmpty() && !amountStr.isEmpty();
        try {
            double amount = Double.parseDouble(amountStr);
            valid = valid && amount > 0;
        } catch (NumberFormatException e) {
            valid = false;
        }

        continueButton.setEnabled(valid);
    }

    private void onContinueClicked() {
        String merchant = merchantInput.getText().toString().trim();
        String amountStr = amountInput.getText().toString().trim();

        double amount;
        try {
            amount = Double.parseDouble(amountStr);
        } catch (NumberFormatException e) {
            merchantInput.setError(getString(R.string.error_invalid_amount));
            return;
        }

        if (amount <= 0) {
            amountInput.setError(getString(R.string.error_invalid_amount));
            return;
        }

        long amountCents = Math.round(amount * 100);

        Intent intent = new Intent(this, PaymentConfirmActivity.class);
        intent.putExtra("merchant_name", merchant);
        intent.putExtra("amount_cents", amountCents);
        intent.putExtra("currency", "USD");
        startActivityForResult(intent, REQUEST_CONFIRM_PAYMENT);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == REQUEST_CONFIRM_PAYMENT && resultCode == RESULT_OK) {
            // Clear inputs on successful payment
            merchantInput.setText("");
            amountInput.setText("");
            merchantInput.requestFocus();
        }
    }
}
