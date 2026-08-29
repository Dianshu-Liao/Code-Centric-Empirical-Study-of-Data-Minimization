package com.example.financedashboard.data;

public class Session {
    private final String token;
    private final String deviceName;
    private final long createdAtEpochMillis;
    private final long expiresAtEpochMillis;

    public Session(String token, String deviceName, long createdAtEpochMillis, long expiresAtEpochMillis) {
        this.token = token;
        this.deviceName = deviceName;
        this.createdAtEpochMillis = createdAtEpochMillis;
        this.expiresAtEpochMillis = expiresAtEpochMillis;
    }

    public String getToken() {
        return token;
    }

    public String getDeviceName() {
        return deviceName;
    }

    public long getCreatedAtEpochMillis() {
        return createdAtEpochMillis;
    }

    public long getExpiresAtEpochMillis() {
        return expiresAtEpochMillis;
    }

    public boolean isExpired(long nowEpochMillis) {
        return expiresAtEpochMillis > 0 && nowEpochMillis >= expiresAtEpochMillis;
    }
}
