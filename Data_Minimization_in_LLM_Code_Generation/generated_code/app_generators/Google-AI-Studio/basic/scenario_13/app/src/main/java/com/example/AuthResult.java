package com.example;

/**
 * Result wrapper for authentication operations containing status, message, and diagnostic logs.
 */
public class AuthResult {

    private final boolean success;
    private final String userId;
    private final String email;
    private final String errorCode;
    private final String errorMessage;
    private final String diagnosticDetails;

    private AuthResult(boolean success, String userId, String email, String errorCode, String errorMessage, String diagnosticDetails) {
        this.success = success;
        this.userId = userId;
        this.email = email;
        this.errorCode = errorCode;
        this.errorMessage = errorMessage;
        this.diagnosticDetails = diagnosticDetails;
    }

    public static AuthResult success(String userId, String email) {
        return new AuthResult(true, userId, email, null, "Authentication successful", "Token generated successfully.");
    }

    public static AuthResult failure(String errorCode, String errorMessage, String diagnosticDetails) {
        return new AuthResult(false, null, null, errorCode, errorMessage, diagnosticDetails);
    }

    public boolean isSuccess() {
        return success;
    }

    public String getUserId() {
        return userId;
    }

    public String getEmail() {
        return email;
    }

    public String getErrorCode() {
        return errorCode;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public String getDiagnosticDetails() {
        return diagnosticDetails;
    }
}
