package com.example.otpcache;

public class VerificationCodeRecord {
    private final long id;
    private final String target;
    private final String code;
    private final long createdAtMs;
    private final long expiresAtMs;

    public VerificationCodeRecord(long id, String target, String code, long createdAtMs, long expiresAtMs) {
        this.id = id;
        this.target = target;
        this.code = code;
        this.createdAtMs = createdAtMs;
        this.expiresAtMs = expiresAtMs;
    }

    public long getId() {
        return id;
    }

    public String getTarget() {
        return target;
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
}
