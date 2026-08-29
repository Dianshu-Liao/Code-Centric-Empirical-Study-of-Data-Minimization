package com.example.profilesync.net;

public final class SyncResult {
    private final boolean success;
    private final String message;

    private SyncResult(boolean success, String message) {
        this.success = success;
        this.message = message;
    }

    public static SyncResult success() {
        return new SyncResult(true, "OK");
    }

    public static SyncResult failure(String message) {
        return new SyncResult(false, message == null ? "Error" : message);
    }

    public boolean isSuccess() {
        return success;
    }

    public String getMessage() {
        return message;
    }
}
