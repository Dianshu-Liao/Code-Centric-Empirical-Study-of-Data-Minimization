package com.example.biometricpayment;

import android.os.Bundle;
import android.util.Log;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.fragment.app.FragmentActivity;

import com.example.biometricpayment.auth.BiometricAuthManager;
import com.example.biometricpayment.crypto.CryptoManager;
import com.example.biometricpayment.data.PaymentRepository;
import com.example.biometricpayment.data.SessionStore;
import com.example.biometricpayment.model.Payment;
import com.google.android.material.button.MaterialButton;

import javax.crypto.Cipher;

/**
 * Payment confirmation screen.
 *
 * FLOW:
 *   User taps "Confirm Payment"  (the ONLY entry point to authentication)
 *     -> CryptoManager builds an encrypt Cipher backed by a user-auth-bound,
 *        AndroidKeyStore AES-256-GCM key.
 *     -> BiometricAuthManager launches BiometricPrompt with CryptoObject(cipher).
 *     -> On live success, the unlocked cipher encrypts the authorization payload.
 *     -> Only ciphertext is persisted locally (encrypted at rest, time-expiring).
 *
 * DATA MINIMIZATION NOTES:
 *  - No permission is requested at launch or in lifecycle callbacks; the biometric
 *    flow is strictly tied to the user-initiated button press.
 *  - Biometric session is cancelled in onPause() to avoid stale auth state.
 *  - All logs are guarded by BuildConfig.DEBUG and contain no PII/credentials.
 */
public class MainActivity extends FragmentActivity {

    private static final String TAG = "MainActivity";

    private CryptoManager cryptoManager;
    private BiometricAuthManager biometricAuthManager;
    private PaymentRepository paymentRepository;
    private SessionStore sessionStore;

    private TextView statusText;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        cryptoManager = new CryptoManager();
        biometricAuthManager = new BiometricAuthManager(this);
        paymentRepository = new PaymentRepository(this);
        sessionStore = new SessionStore(this);

        statusText = findViewById(R.id.statusText);
        MaterialButton confirmButton = findViewById(R.id.confirmButton);
        MaterialButton logoutButton = findViewById(R.id.logoutButton);

        // Enforce retention as soon as the screen opens (no data read here).
        paymentRepository.purgeExpired();

        confirmButton.setOnClickListener(v -> onConfirmPaymentClicked());
        logoutButton.setOnClickListener(v -> onLogoutClicked());
    }

    /** USER-INITIATED: the sole trigger for biometric authentication. */
    private void onConfirmPaymentClicked() {
        if (!biometricAuthManager.isBiometricAvailable()) {
            statusText.setText(R.string.status_unavailable);
            return;
        }

        final Payment payment = new Payment(
                getString(R.string.merchant_value),
                getString(R.string.amount_value),
                System.currentTimeMillis());

        final Cipher encryptCipher;
        try {
            encryptCipher = cryptoManager.createEncryptCipher();
        } catch (Exception e) {
            if (BuildConfig.DEBUG) {
                Log.d(TAG, "Cipher init failed: " + e.getClass().getSimpleName());
            }
            statusText.setText(R.string.status_error);
            return;
        }

        String subtitle = getString(
                R.string.biometric_subtitle, payment.getAmount(), payment.getMerchant());

        biometricAuthManager.authenticate(
                getString(R.string.biometric_title),
                subtitle,
                getString(R.string.biometric_description),
                getString(R.string.biometric_negative),
                encryptCipher,
                new BiometricAuthManager.Callback() {
                    @Override
                    public void onAuthenticated(@NonNull Cipher unlockedCipher) {
                        completePayment(payment, unlockedCipher);
                    }

                    @Override
                    public void onCancelled() {
                        statusText.setText(R.string.status_cancelled);
                    }

                    @Override
                    public void onError(@NonNull CharSequence message) {
                        statusText.setText(R.string.status_error);
                    }
                });
    }

    /** Runs only after a verified, live biometric authentication. */
    private void completePayment(Payment payment, Cipher unlockedCipher) {
        try {
            byte[] ciphertext = cryptoManager.encryptWithUnlockedCipher(
                    unlockedCipher,
                    payment.toAuthorizationPayload().getBytes("UTF-8"));

            paymentRepository.insertAuthorizedPayment(payment, ciphertext);
            sessionStore.markAuthorizedNow();

            statusText.setText(R.string.status_success);
        } catch (Exception e) {
            if (BuildConfig.DEBUG) {
                Log.d(TAG, "Encrypt/persist failed: " + e.getClass().getSimpleName());
            }
            statusText.setText(R.string.status_error);
        }
    }

    /** Logout / credential reset: systematic cleanup of ALL local sensitive data. */
    private void onLogoutClicked() {
        paymentRepository.clearAll();   // wipe SQLite payment records
        sessionStore.clear();           // wipe SharedPreferences session state
        cryptoManager.deleteKey();      // invalidate the AndroidKeyStore key
        statusText.setText(R.string.status_cleared);
    }

    @Override
    protected void onPause() {
        super.onPause();
        // Cancel any in-flight biometric prompt to prevent stale auth state.
        biometricAuthManager.cancel();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        paymentRepository.close();
    }
}
