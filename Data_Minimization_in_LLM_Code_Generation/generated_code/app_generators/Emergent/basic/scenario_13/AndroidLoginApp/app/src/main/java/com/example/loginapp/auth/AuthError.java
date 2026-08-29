package com.example.loginapp.auth;

/**
 * Enumeration of possible authentication failure reasons.
 * Each value carries a stable machine-readable code that is emitted in the
 * debugging logs so failures can be traced and diagnosed.
 */
public enum AuthError {

    EMPTY_EMAIL("AUTH_ERR_001", "Email must not be empty"),
    EMPTY_PASSWORD("AUTH_ERR_002", "Password must not be empty"),
    INVALID_EMAIL_FORMAT("AUTH_ERR_003", "Email format is invalid"),
    PASSWORD_TOO_SHORT("AUTH_ERR_004", "Password is too short"),
    USER_NOT_FOUND("AUTH_ERR_005", "No account exists for this email"),
    WRONG_PASSWORD("AUTH_ERR_006", "Password does not match"),
    ACCOUNT_LOCKED("AUTH_ERR_007", "Account temporarily locked after too many attempts"),
    NETWORK_ERROR("AUTH_ERR_008", "Network error while contacting auth service"),
    UNKNOWN("AUTH_ERR_999", "Unknown authentication error");

    private final String code;
    private final String defaultMessage;

    AuthError(String code, String defaultMessage) {
        this.code = code;
        this.defaultMessage = defaultMessage;
    }

    public String getCode() {
        return code;
    }

    public String getDefaultMessage() {
        return defaultMessage;
    }
}
