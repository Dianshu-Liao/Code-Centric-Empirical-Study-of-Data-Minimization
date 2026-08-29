package com.example.authapp;

public class AuthError {

    public enum Code {
        EMPTY_EMAIL,
        INVALID_EMAIL_FORMAT,
        EMPTY_PASSWORD,
        WEAK_PASSWORD,
        USER_NOT_FOUND,
        WRONG_PASSWORD,
        UNKNOWN
    }

    private final Code code;
    private final String debugMessage;
    private final String userMessage;
    private final Throwable cause;

    public AuthError(Code code, String debugMessage, String userMessage, Throwable cause) {
        this.code = code == null ? Code.UNKNOWN : code;
        this.debugMessage = debugMessage == null ? "" : debugMessage;
        this.userMessage = userMessage == null ? "Authentication failed." : userMessage;
        this.cause = cause;
    }

    public Code getCode() {
        return code;
    }

    public String getDebugMessage() {
        return debugMessage;
    }

    public String getUserMessage() {
        return userMessage;
    }

    public Throwable getCause() {
        return cause;
    }
}
