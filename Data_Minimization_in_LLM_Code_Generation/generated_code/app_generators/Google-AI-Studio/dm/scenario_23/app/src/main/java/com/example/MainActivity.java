package com.example;

import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import javax.crypto.Cipher;
import java.util.Base64;

/**
 * Payment confirmation screen requiring biometric authentication before confirming payment.
 * Adheres strictly to Data Minimization and Secure Cryptographic practices.
 */
public class MainActivity extends AppCompatActivity implements BiometricAuthHelper.AuthCallback {

    private static final String TAG = "MainActivity";

    private TextView tvStatus;
    private Button btnPay;

    private CryptoManager cryptoManager;
    private PaymentSessionManager sessionManager;
    private BiometricAuthHelper biometricAuthHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        tvStatus = findViewById(R.id.tvStatus);
        btnPay = findViewById(R.id.btnPay);

        cryptoManager = new CryptoManager();
        sessionManager = new PaymentSessionManager();
        biometricAuthHelper = new BiometricAuthHelper(this, this);

        // Explicit user action trigger requirement: do not launch auth on activity launch
        btnPay.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                onPayButtonClicked();
            }
        });
    }

    private void onPayButtonClicked() {
        if (!sessionManager.isSessionValid()) {
            tvStatus.setText(R.string.status_error);
            if (BuildConfig.DEBUG) {
                Log.d(TAG, "Payment attempt blocked: session expired.");
            }
            return;
        }

        if (!biometricAuthHelper.canAuthenticateWithBiometrics()) {
            tvStatus.setText(R.string.status_error);
            if (BuildConfig.DEBUG) {
                Log.d(TAG, "Biometric authentication unsupported or not enrolled.");
            }
            return;
        }

        try {
            // Prepare hardware-backed cipher requiring user biometric authentication
            Cipher cipher = cryptoManager.getInitializedCipher();
            biometricAuthHelper.authenticate(cipher);
        } catch (Exception e) {
            tvStatus.setText(R.string.status_error);
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Error initializing biometric cipher", e);
            }
        }
    }

    @Override
    public void onSuccess(@NonNull Cipher cipher) {
        try {
            // Retrieve short-lived task token and encrypt using authenticated cipher
            byte[] rawToken = sessionManager.getTaskSpecificToken();
            byte[] encryptedBytes = cryptoManager.encryptPaymentPayload(cipher, rawToken);

            sessionManager.markAuthorized();

            String tokenB64 = Base64.getEncoder().encodeToString(encryptedBytes);
            tvStatus.setText(getString(R.string.status_success));

            if (BuildConfig.DEBUG) {
                Log.d(TAG, "Payment authorized with biometric token (Length: " + tokenB64.length() + ")");
            }

            btnPay.setEnabled(false);
            btnPay.setText("Payment Complete");

        } catch (Exception e) {
            tvStatus.setText(R.string.status_error);
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Payload encryption failed after biometric auth", e);
            }
        } finally {
            // Immediate data minimization cleanup
            sessionManager.wipeSessionData();
        }
    }

    @Override
    public void onError(String errorMessage) {
        tvStatus.setText(errorMessage);
        sessionManager.wipeSessionData();
    }

    @Override
    public void onCanceled() {
        tvStatus.setText(R.string.status_canceled);
        sessionManager.wipeSessionData();
    }

    @Override
    protected void onPause() {
        super.onPause();
        // Cancel ongoing biometric prompt session on lifecycle transitions to avoid stale state
        if (biometricAuthHelper != null) {
            biometricAuthHelper.cancelAuthentication();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Ensure sensitive tokens and keys are invalidated on activity destruction
        if (sessionManager != null) {
            sessionManager.wipeSessionData();
        }
    }
}
