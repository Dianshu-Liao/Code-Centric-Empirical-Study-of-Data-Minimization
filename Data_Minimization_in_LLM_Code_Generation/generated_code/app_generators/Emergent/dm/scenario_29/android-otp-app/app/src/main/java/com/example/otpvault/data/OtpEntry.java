package com.example.otpvault.data;

/**
 * Immutable value object for a stored OTP record.
 *
 * For list rendering only {@link #id}, {@link #label} and {@link #expiresAt} are
 * populated (minimal projection). The encrypted payload fields ({@link #ivBase64},
 * {@link #ciphertextBase64}) are only loaded on an explicit, authenticated reveal.
 */
public final class OtpEntry {

    public final long id;
    public final String label;
    public final long expiresAt;
    public final String ivBase64;
    public final String ciphertextBase64;

    public OtpEntry(long id, String label, long expiresAt) {
        this(id, label, expiresAt, null, null);
    }

    public OtpEntry(long id, String label, long expiresAt, String ivBase64, String ciphertextBase64) {
        this.id = id;
        this.label = label;
        this.expiresAt = expiresAt;
        this.ivBase64 = ivBase64;
        this.ciphertextBase64 = ciphertextBase64;
    }
}
