package com.example.loginapp.auth;

/**
 * Exception describing an authentication failure. It wraps an {@link AuthError}
 * so callers (and the debug logger) can react to the specific failure reason.
 */
public class AuthException extends Exception {

    private final AuthError error;

    public AuthException(AuthError error) {
        super(error.getDefaultMessage());
        this.error = error;
    }

    public AuthException(AuthError error, String message) {
        super(message);
        this.error = error;
    }

    public AuthException(AuthError error, String message, Throwable cause) {
        super(message, cause);
        this.error = error;
    }

    public AuthError getError() {
        return error;
    }
}
