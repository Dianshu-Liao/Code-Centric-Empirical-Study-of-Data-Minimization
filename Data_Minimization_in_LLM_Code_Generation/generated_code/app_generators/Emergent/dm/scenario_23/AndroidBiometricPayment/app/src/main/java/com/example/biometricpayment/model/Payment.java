package com.example.biometricpayment.model;

/**
 * Immutable value object describing a single authorized payment.
 *
 * DATA MINIMIZATION: this model carries ONLY the attributes strictly required
 * to describe the transaction. No device identifiers, no account numbers, no
 * PII beyond the merchant label and amount are stored or transmitted.
 */
public final class Payment {

    private final String merchant;
    private final String amount;
    private final long createdAtMillis;

    public Payment(String merchant, String amount, long createdAtMillis) {
        this.merchant = merchant;
        this.amount = amount;
        this.createdAtMillis = createdAtMillis;
    }

    public String getMerchant() {
        return merchant;
    }

    public String getAmount() {
        return amount;
    }

    public long getCreatedAtMillis() {
        return createdAtMillis;
    }

    /**
     * The exact byte payload that is bound to biometric auth and encrypted with
     * AES-GCM. Only feature-required fields are included; nothing is bundled in.
     */
    public String toAuthorizationPayload() {
        return merchant + "|" + amount + "|" + createdAtMillis;
    }
}
