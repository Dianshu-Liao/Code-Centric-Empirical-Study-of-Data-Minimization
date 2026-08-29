package com.example.profilecloudsync.network;

public class SyncResult {
    private final boolean success;
    private final int statusCode;
    private final String message;

    public SyncResult(boolean success, int statusCode, String message) {
        this.success = success;
        this.statusCode = statusCode;
        this.message = message;
    }

    public boolean isSuccess() {
        return success;
    }

    public int getStatusCode() {
        return statusCode;
    }

    public String getMessage() {
        return message;
    }
}
