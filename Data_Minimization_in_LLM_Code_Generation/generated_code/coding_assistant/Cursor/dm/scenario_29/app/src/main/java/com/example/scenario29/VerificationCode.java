package com.example.scenario29;

public final class VerificationCode {
    private final long id;
    private final String flowId;
    private final String code;
    private final long createdAtMillis;
    private final long expiresAtMillis;

    public VerificationCode(long id, String flowId, String code, long createdAtMillis, long expiresAtMillis) {
        this.id = id;
        this.flowId = flowId;
        this.code = code;
        this.createdAtMillis = createdAtMillis;
        this.expiresAtMillis = expiresAtMillis;
    }

    public long getId() {
        return id;
    }

    public String getFlowId() {
        return flowId;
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
}
