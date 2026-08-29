package com.example.profilesync;

public class SyncResult {
    private final boolean success;
    private final String message;
    private final int httpCode;

    public SyncResult(boolean success, String message, int httpCode) {
        this.success = success;
        this.message = message;
        this.httpCode = httpCode;
    }

    public boolean isSuccess() {
        return success;
    }

    public String getMessage() {
        return message;
    }

    public int getHttpCode() {
        return httpCode;
    }
}
