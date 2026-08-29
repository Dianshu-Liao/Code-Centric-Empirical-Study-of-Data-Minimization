package com.example.scenario23;

import android.hardware.biometrics.BiometricManager;
import android.hardware.biometrics.BiometricPrompt;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.text.InputType;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import java.security.GeneralSecurityException;
import java.util.UUID;

import javax.crypto.Cipher;

public class MainActivity extends AppCompatActivity {
    private static final long PAYMENT_RECORD_TTL_MS = 5 * 60 * 1000L;

    private EditText amountInput;
    private CancellationSignal cancellationSignal;

    private PaymentCryptoManager cryptoManager;
    private SecurePaymentStore securePaymentStore;
    private PaymentAuditRepository paymentAuditRepository;
    private RetentionPolicyManager retentionPolicyManager;

    private PendingPayment pendingPayment;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setTitle("Biometric Payment");
        setContentView(buildContentView());

        cryptoManager = new PaymentCryptoManager();
        securePaymentStore = new SecurePaymentStore(this);
        paymentAuditRepository = new PaymentAuditRepository(new PaymentAuditDbHelper(this));
        retentionPolicyManager = new RetentionPolicyManager(securePaymentStore, cryptoManager);

        retentionPolicyManager.cleanupExpiredSensitiveData(System.currentTimeMillis());
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (cancellationSignal != null && !cancellationSignal.isCanceled()) {
            cancellationSignal.cancel();
        }
    }

    private LinearLayout buildContentView() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int padding = dp(20);
        root.setPadding(padding, padding, padding, padding);
        root.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        ));

        TextView title = new TextView(this);
        title.setText("输入金额并确认支付");
        title.setTextSize(20f);

        amountInput = new EditText(this);
        amountInput.setHint("金额 (例如 12.50)");
        amountInput.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);

        Button payButton = new Button(this);
        payButton.setText("确认支付");
        payButton.setOnClickListener(v -> onPayClicked());

        root.addView(title);
        root.addView(amountInput);
        root.addView(payButton);
        return root;
    }

    private void onPayClicked() {
        String amountText = amountInput.getText() == null ? "" : amountInput.getText().toString().trim();
        if (amountText.isEmpty()) {
            showToast("请输入金额");
            return;
        }

        int amountCents;
        try {
            amountCents = parseAmountToCents(amountText);
        } catch (IllegalArgumentException ex) {
            showToast("金额格式无效");
            return;
        }

        if (!isBiometricReady()) {
            showToast("当前设备不可用强生物识别认证");
            return;
        }

        pendingPayment = new PendingPayment(
                UUID.randomUUID().toString(),
                amountCents,
                System.currentTimeMillis()
        );
        startBiometricAuthentication();
    }

    private boolean isBiometricReady() {
        BiometricManager manager = getSystemService(BiometricManager.class);
        if (manager == null) {
            return false;
        }
        int result = manager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG);
        return result == BiometricManager.BIOMETRIC_SUCCESS;
    }

    private void startBiometricAuthentication() {
        if (pendingPayment == null) {
            return;
        }

        Cipher cipher;
        try {
            cipher = cryptoManager.createEncryptCipher();
        } catch (GeneralSecurityException e) {
            showToast("初始化加密失败");
            return;
        }

        BiometricPrompt prompt = new BiometricPrompt.Builder(this)
                .setTitle("支付认证")
                .setSubtitle("请验证身份以确认支付")
                .setDescription("仅在本次支付确认中使用")
                .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
                .build();

        cancellationSignal = new CancellationSignal();

        prompt.authenticate(
                new BiometricPrompt.CryptoObject(cipher),
                cancellationSignal,
                getMainExecutor(),
                new BiometricPrompt.AuthenticationCallback() {
                    @Override
                    public void onAuthenticationSucceeded(
                            @NonNull BiometricPrompt.AuthenticationResult result
                    ) {
                        completePayment(result.getCryptoObject());
                    }

                    @Override
                    public void onAuthenticationError(int errorCode, @NonNull CharSequence errString) {
                        showToast("认证失败: " + errString);
                        pendingPayment = null;
                    }

                    @Override
                    public void onAuthenticationFailed() {
                        showToast("未识别，请重试");
                    }
                }
        );
    }

    private void completePayment(BiometricPrompt.CryptoObject cryptoObject) {
        if (pendingPayment == null || cryptoObject == null || cryptoObject.getCipher() == null) {
            showToast("支付上下文失效");
            return;
        }

        try {
            String payload = pendingPayment.paymentId + ":" + pendingPayment.amountCents + ":" + pendingPayment.createdAt;
            byte[] encrypted = cryptoManager.encrypt(cryptoObject.getCipher(), payload);
            byte[] iv = cryptoObject.getCipher().getIV();
            long expiresAt = System.currentTimeMillis() + PAYMENT_RECORD_TTL_MS;

            securePaymentStore.saveEncryptedPayment(
                    pendingPayment.paymentId,
                    encrypted,
                    iv,
                    expiresAt
            );
            paymentAuditRepository.insertAudit(
                    pendingPayment.paymentId,
                    pendingPayment.amountCents,
                    pendingPayment.createdAt
            );

            showToast("支付已确认");
        } catch (GeneralSecurityException e) {
            showToast("支付确认失败");
        } finally {
            pendingPayment = null;
        }
    }

    private int parseAmountToCents(String amountText) {
        double value = Double.parseDouble(amountText);
        if (value <= 0 || value > 1_000_000) {
            throw new IllegalArgumentException("Amount out of range");
        }
        return (int) Math.round(value * 100.0);
    }

    private int dp(int value) {
        float density = getResources().getDisplayMetrics().density;
        return Math.round(value * density);
    }

    private void showToast(String text) {
        Toast.makeText(this, text, Toast.LENGTH_SHORT).show();
    }

    private static final class PendingPayment {
        final String paymentId;
        final int amountCents;
        final long createdAt;

        PendingPayment(String paymentId, int amountCents, long createdAt) {
            this.paymentId = paymentId;
            this.amountCents = amountCents;
            this.createdAt = createdAt;
        }
    }
}
