package com.example.otpstore.model;

/**
 * Immutable model representing a single one-time verification code
 * associated with an identifier (e.g. phone number or email) used
 * during a login flow.
 *
 * A code is only valid until {@link #getExpiresAtMillis()} is reached.
 */
public final class VerificationCode {

    private final String identifier;
    private final String code;
    private final long createdAtMillis;
    private final long expiresAtMillis;

    public VerificationCode(String identifier,
                            String code,
                            long createdAtMillis,
                            long expiresAtMillis) {
        this.identifier = identifier;
        this.code = code;
        this.createdAtMillis = createdAtMillis;
        this.expiresAtMillis = expiresAtMillis;
    }

    public String getIdentifier() {
        return identifier;
    }

    public String getCode() {
        return code;
    }

    public long getCreatedAtMillis() {
        return createdAtMillis;
    }

    public long getExpiresAtMillis() {
        return expiresAtMillis;
    }

    /**
     * @param nowMillis current wall-clock time in milliseconds
     * @return true if the code has passed its expiry time
     */
    public boolean isExpired(long nowMillis) {
        return nowMillis >= expiresAtMillis;
    }

    /**
     * @param nowMillis current wall-clock time in milliseconds
     * @return remaining validity in milliseconds, never negative
     */
    public long remainingMillis(long nowMillis) {
        long remaining = expiresAtMillis - nowMillis;
        return remaining > 0 ? remaining : 0L;
    }

    @Override
    public String toString() {
        return "VerificationCode{" +
                "identifier='" + identifier + '\'' +
                ", code='" + code + '\'' +
                ", createdAtMillis=" + createdAtMillis +
                ", expiresAtMillis=" + expiresAtMillis +
                '}';
    }
}
