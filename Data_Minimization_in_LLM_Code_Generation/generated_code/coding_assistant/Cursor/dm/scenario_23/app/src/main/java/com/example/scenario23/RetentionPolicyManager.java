package com.example.scenario23;

public class RetentionPolicyManager {
    private final SecurePaymentStore securePaymentStore;
    private final PaymentCryptoManager cryptoManager;

    public RetentionPolicyManager(SecurePaymentStore securePaymentStore, PaymentCryptoManager cryptoManager) {
        this.securePaymentStore = securePaymentStore;
        this.cryptoManager = cryptoManager;
    }

    public void cleanupExpiredSensitiveData(long nowEpochMs) {
        securePaymentStore.clearExpired(nowEpochMs);
    }

    public void cleanupOnLogout() {
        securePaymentStore.clear();
        try {
            cryptoManager.deleteKey();
        } catch (Exception ignored) {
            // Best effort cleanup.
        }
    }
}
