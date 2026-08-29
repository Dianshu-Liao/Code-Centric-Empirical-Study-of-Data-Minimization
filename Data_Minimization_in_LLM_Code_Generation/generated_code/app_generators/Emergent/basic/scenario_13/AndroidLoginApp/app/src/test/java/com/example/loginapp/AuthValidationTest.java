package com.example.loginapp;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.example.loginapp.auth.AuthError;

import org.junit.Test;

/**
 * Unit tests covering the authentication error codes used in debug logging.
 */
public class AuthValidationTest {

    @Test
    public void errorCodesAreUnique() {
        AuthError[] values = AuthError.values();
        for (int i = 0; i < values.length; i++) {
            for (int j = i + 1; j < values.length; j++) {
                assertFalse("Duplicate code: " + values[i].getCode(),
                        values[i].getCode().equals(values[j].getCode()));
            }
        }
    }

    @Test
    public void everyErrorHasCodeAndMessage() {
        for (AuthError error : AuthError.values()) {
            assertTrue(error.getCode() != null && error.getCode().startsWith("AUTH_ERR_"));
            assertTrue(error.getDefaultMessage() != null && !error.getDefaultMessage().isEmpty());
        }
    }
}
