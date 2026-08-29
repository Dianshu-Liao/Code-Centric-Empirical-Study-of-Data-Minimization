package com.example;

import android.util.Log;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.UUID;

/**
 * Manages short-lived payment request sessions and strictly scoped data minimization.
 */
public class PaymentSessionManager {

    private static final String TAG = "PaymentSessionManager";
    // Short session TTL of 60 seconds for data retention compliance
    private static final long SESSION_TTL_MS = 60_000L;

    private String transactionId;
    private double amount;
    private long createdAtTimestamp;
    private byte[] taskSpecificToken;
    private boolean isAuthorized;

    public PaymentSessionManager() {
        this.transactionId = UUID.randomUUID().toString();
        this.amount = 149.99;
        this.createdAtTimestamp = System.currentTimeMillis();
        // Generate short-lived scoped token
        this.taskSpecificToken = ("PAYMENT_AUTH_TOKEN_" + transactionId).getBytes(StandardCharsets.UTF_8);
        this.isAuthorized = false;
    }

    /**
     * Checks whether the current payment session is still valid based on time-based retention rules.
     */
    public boolean isSessionValid() {
        long now = System.currentTimeMillis();
        boolean valid = (now - createdAtTimestamp) <= SESSION_TTL_MS && !isAuthorized;
        if (!valid && BuildConfig.DEBUG) {
            Log.d(TAG, "Payment session status check: expired or already processed.");
        }
        return valid;
    }

    public double getAmount() {
        return amount;
    }

    public String getTransactionId() {
        return transactionId;
    }

    /**
     * Retrieves task-specific token for biometric encryption.
     */
    public byte[] getTaskSpecificToken() {
        if (!isSessionValid()) {
            return new byte[0];
        }
        return taskSpecificToken != null ? Arrays.copyOf(taskSpecificToken, taskSpecificToken.length) : new byte[0];
    }

    public void markAuthorized() {
        this.isAuthorized = true;
    }

    public boolean isAuthorized() {
        return isAuthorized;
    }

    /**
     * Performs immediate memory wipe and session invalidation.
     */
    public void wipeSessionData() {
        if (taskSpecificToken != null) {
            Arrays.fill(taskSpecificToken, (byte) 0);
            taskSpecificToken = null;
        }
        transactionId = null;
        isAuthorized = false;
        if (BuildConfig.DEBUG) {
            Log.d(TAG, "Sensitive session tokens wiped from memory.");
        }
    }
}
