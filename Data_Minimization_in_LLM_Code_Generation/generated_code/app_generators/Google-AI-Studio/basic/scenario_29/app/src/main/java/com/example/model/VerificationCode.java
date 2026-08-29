package com.example.model;

public class VerificationCode {
    private long id;
    private String serviceName;
    private String code;
    private String account;
    private long createdAt;
    private long expiresAt;
    private String note;

    public VerificationCode() {
    }

    public VerificationCode(long id, String serviceName, String code, String account, long createdAt, long expiresAt, String note) {
        this.id = id;
        this.serviceName = serviceName;
        this.code = code;
        this.account = account;
        this.createdAt = createdAt;
        this.expiresAt = expiresAt;
        this.note = note;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getServiceName() {
        return serviceName;
    }

    public void setServiceName(String serviceName) {
        this.serviceName = serviceName;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getAccount() {
        return account;
    }

    public void setAccount(String account) {
        this.account = account;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(long createdAt) {
        this.createdAt = createdAt;
    }

    public long getExpiresAt() {
        return expiresAt;
    }

    public void setExpiresAt(long expiresAt) {
        this.expiresAt = expiresAt;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }

    public boolean isExpired() {
        return System.currentTimeMillis() >= expiresAt;
    }

    public long getRemainingSeconds() {
        long remainingMillis = expiresAt - System.currentTimeMillis();
        return Math.max(0, remainingMillis / 1000);
    }
}
