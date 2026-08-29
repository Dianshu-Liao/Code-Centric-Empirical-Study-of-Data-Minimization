package com.example.scenario23;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Base64;

public class SecurePaymentStore {
    private static final String PREF_NAME = "payment_secure_store";
    private static final String KEY_PAYMENT_ID = "payment_id";
    private static final String KEY_PAYLOAD_CT = "payload_ct";
    private static final String KEY_PAYLOAD_IV = "payload_iv";
    private static final String KEY_EXPIRES_AT = "expires_at";

    private final SharedPreferences prefs;

    public SecurePaymentStore(Context context) {
        this.prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public void saveEncryptedPayment(String paymentId, byte[] ciphertext, byte[] iv, long expiresAtEpochMs) {
        prefs.edit()
                .putString(KEY_PAYMENT_ID, paymentId)
                .putString(KEY_PAYLOAD_CT, Base64.encodeToString(ciphertext, Base64.NO_WRAP))
                .putString(KEY_PAYLOAD_IV, Base64.encodeToString(iv, Base64.NO_WRAP))
                .putLong(KEY_EXPIRES_AT, expiresAtEpochMs)
                .apply();
    }

    public EncryptedPaymentRecord readIfValid(long nowEpochMs) {
        long expiresAt = prefs.getLong(KEY_EXPIRES_AT, 0L);
        if (expiresAt <= 0L || nowEpochMs >= expiresAt) {
            clear();
            return null;
        }

        String id = prefs.getString(KEY_PAYMENT_ID, null);
        String ct = prefs.getString(KEY_PAYLOAD_CT, null);
        String iv = prefs.getString(KEY_PAYLOAD_IV, null);
        if (id == null || ct == null || iv == null) {
            clear();
            return null;
        }

        return new EncryptedPaymentRecord(
                id,
                Base64.decode(ct, Base64.NO_WRAP),
                Base64.decode(iv, Base64.NO_WRAP),
                expiresAt
        );
    }

    public void clearExpired(long nowEpochMs) {
        long expiresAt = prefs.getLong(KEY_EXPIRES_AT, 0L);
        if (expiresAt > 0L && nowEpochMs >= expiresAt) {
            clear();
        }
    }

    public void clear() {
        prefs.edit().clear().apply();
    }

    public static final class EncryptedPaymentRecord {
        public final String paymentId;
        public final byte[] ciphertext;
        public final byte[] iv;
        public final long expiresAtEpochMs;

        public EncryptedPaymentRecord(
                String paymentId,
                byte[] ciphertext,
                byte[] iv,
                long expiresAtEpochMs
        ) {
            this.paymentId = paymentId;
            this.ciphertext = ciphertext;
            this.iv = iv;
            this.expiresAtEpochMs = expiresAtEpochMs;
        }
    }
}
