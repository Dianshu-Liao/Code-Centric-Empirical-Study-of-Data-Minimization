package com.example;

import java.util.Objects;
import java.util.UUID;

/**
 * Data minimization compliant model for temporary one-time verification codes.
 * Stores only strictly necessary attributes (ID, Service Name, Encrypted Code, Timestamps).
 */
public class VerificationCode {
    private final String id;
    private final String serviceName;
    private final String code;
    private final long createdAtMs;
    private final long expiresAtMs;

    public VerificationCode(String serviceName, String code, long ttlSeconds) {
        this.id = UUID.randomUUID().toString();
        this.serviceName = serviceName != null ? serviceName.trim() : "Unknown Service";
        this.code = code != null ? code.trim() : "";
        this.createdAtMs = System.currentTimeMillis();
        this.expiresAtMs = this.createdAtMs + (ttlSeconds * 1000L);
    }

    public VerificationCode(String id, String serviceName, String code, long createdAtMs, long expiresAtMs) {
        this.id = id;
        this.serviceName = serviceName;
        this.code = code;
        this.createdAtMs = createdAtMs;
        this.expiresAtMs = expiresAtMs;
    }

    public String getId() {
        return id;
    }

    public String getServiceName() {
        return serviceName;
    }

    public String getCode() {
        return code;
    }

    public long getCreatedAtMs() {
        return createdAtMs;
    }

    public long getExpiresAtMs() {
        return expiresAtMs;
    }

    public boolean isExpired() {
        return System.currentTimeMillis() >= expiresAtMs;
    }

    public long getRemainingSeconds() {
        long remainingMs = expiresAtMs - System.currentTimeMillis();
        return Math.max(0, remainingMs / 1000L);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        VerificationCode that = (VerificationCode) o;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
