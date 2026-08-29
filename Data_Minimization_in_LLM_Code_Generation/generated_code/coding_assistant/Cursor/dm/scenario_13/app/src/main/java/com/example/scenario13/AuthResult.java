package com.example.scenario13;

public final class AuthResult {
    private final boolean success;
    private final String message;

    private AuthResult(boolean success, String message) {
        this.success = success;
        this.message = message;
    }

    public static AuthResult success() {
        return new AuthResult(true, "Login successful.");
    }

    public static AuthResult failure(String message) {
        return new AuthResult(false, message);
    }

    public boolean isSuccess() {
        return success;
    }

    public String getMessage() {
        return message;
    }
}
