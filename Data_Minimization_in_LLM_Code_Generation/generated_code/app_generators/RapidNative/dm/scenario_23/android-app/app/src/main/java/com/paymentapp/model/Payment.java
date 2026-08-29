package com.paymentapp.model;

import java.util.UUID;

/**
 * Minimal payment model containing only fields necessary for
 * confirming and recording a payment transaction.
 * No PII beyond what is essential for the payment record.
 */
public final class Payment {

    private final String id;
    private final String merchantName;
    private final long amountCents;
    private final String currency;
    private final long timestampMillis;
    private final String status;

    private Payment(Builder builder) {
        this.id = builder.id;
        this.merchantName = builder.merchantName;
        this.amountCents = builder.amountCents;
        this.currency = builder.currency;
        this.timestampMillis = builder.timestampMillis;
        this.status = builder.status;
    }

    public String getId() {
        return id;
    }

    public String getMerchantName() {
        return merchantName;
    }

    public long getAmountCents() {
        return amountCents;
    }

    public String getCurrency() {
        return currency;
    }

    public long getTimestampMillis() {
        return timestampMillis;
    }

    public String getStatus() {
        return status;
    }

    public String getFormattedAmount() {
        long major = amountCents / 100;
        long minor = amountCents % 100;
        return currency + " " + major + "." + String.format("%02d", minor);
    }

    public static final class Builder {
        private String id = UUID.randomUUID().toString();
        private String merchantName;
        private long amountCents;
        private String currency = "USD";
        private long timestampMillis = System.currentTimeMillis();
        private String status = "PENDING";

        public Builder merchantName(String merchantName) {
            this.merchantName = merchantName;
            return this;
        }

        public Builder amountCents(long amountCents) {
            if (amountCents < 0) {
                throw new IllegalArgumentException("Amount must be non-negative");
            }
            this.amountCents = amountCents;
            return this;
        }

        public Builder currency(String currency) {
            this.currency = currency;
            return this;
        }

        public Builder timestampMillis(long timestampMillis) {
            this.timestampMillis = timestampMillis;
            return this;
        }

        public Builder status(String status) {
            this.status = status;
            return this;
        }

        public Payment build() {
            if (merchantName == null || merchantName.isEmpty()) {
                throw new IllegalStateException("merchantName is required");
            }
            if (amountCents <= 0) {
                throw new IllegalStateException("amountCents must be positive");
            }
            return new Payment(this);
        }
    }
}
