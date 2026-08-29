package com.example.securelogin.auth;

/** Outcome of an authentication attempt. Deliberately coarse to avoid leaking detail. */
public enum AuthResult {
    SUCCESS,
    EMPTY_INPUT,
    MALFORMED_EMAIL,
    ACCOUNT_EXISTS,
    /** Generic failure surfaced to the UI for both unknown-account and wrong-password. */
    FAILURE
}
