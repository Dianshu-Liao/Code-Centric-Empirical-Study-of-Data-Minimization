package com.example.otpstore;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.otpstore.model.VerificationCode;

/**
 * Demo login screen driving the one-time verification code flow:
 *
 *   1. User enters an identifier (phone/email) and taps "Send Code".
 *   2. A temporary code is generated, stored and shown on screen
 *      (standing in for real SMS/email delivery).
 *   3. User enters the code and taps "Verify". The code is validated
 *      and consumed on success.
 */
public class MainActivity extends AppCompatActivity {

    private final OtpManager otpManager = new OtpManager();

    private EditText identifierInput;
    private EditText codeInput;
    private TextView statusView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        identifierInput = findViewById(R.id.input_identifier);
        codeInput = findViewById(R.id.input_code);
        statusView = findViewById(R.id.text_status);

        Button sendButton = findViewById(R.id.button_send);
        Button verifyButton = findViewById(R.id.button_verify);

        sendButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                onSendCode();
            }
        });

        verifyButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                onVerifyCode();
            }
        });
    }

    private void onSendCode() {
        String identifier = identifierInput.getText().toString().trim();
        if (TextUtils.isEmpty(identifier)) {
            toast(getString(R.string.error_identifier_required));
            return;
        }

        VerificationCode code = otpManager.issueCode(identifier);
        long ttlSeconds = otpManager.getTtlMillis() / 1000L;

        statusView.setText(getString(
                R.string.status_code_sent, code.getCode(), ttlSeconds));
    }

    private void onVerifyCode() {
        String identifier = identifierInput.getText().toString().trim();
        String submitted = codeInput.getText().toString().trim();

        if (TextUtils.isEmpty(identifier)) {
            toast(getString(R.string.error_identifier_required));
            return;
        }
        if (TextUtils.isEmpty(submitted)) {
            toast(getString(R.string.error_code_required));
            return;
        }

        boolean ok = otpManager.verifyCode(identifier, submitted);
        if (ok) {
            statusView.setText(getString(R.string.status_verified));
            codeInput.setText("");
        } else {
            statusView.setText(getString(R.string.status_invalid));
        }
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }
}
