package com.example;

import java.util.UUID;

public class PaymentManager {

    private final String merchant;
    private final String amount;
    private String transactionId;
    private boolean isPaid;

    public PaymentManager(String merchant, String amount) {
        this.merchant = merchant;
        this.amount = amount;
        this.isPaid = false;
    }

    public String getMerchant() {
        return merchant;
    }

    public String getAmount() {
        return amount;
    }

    public String getTransactionId() {
        return transactionId;
    }

    public boolean isPaid() {
        return isPaid;
    }

    public boolean executePayment() {
        if (!isPaid) {
            this.transactionId = "TXN-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
            this.isPaid = true;
            return true;
        }
        return false;
    }
}
