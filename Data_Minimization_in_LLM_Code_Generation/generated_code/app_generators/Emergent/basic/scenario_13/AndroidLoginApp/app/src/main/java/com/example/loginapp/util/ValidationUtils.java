package com.example.loginapp.util;

import android.util.Patterns;
import android.text.TextUtils;

/**
 * Input validation helpers for email/password credentials.
 */
public final class ValidationUtils {

    public static final int MIN_PASSWORD_LENGTH = 6;

    private ValidationUtils() {
        // no instances
    }

    public static boolean isEmpty(String value) {
        return TextUtils.isEmpty(value == null ? null : value.trim());
    }

    public static boolean isValidEmail(String email) {
        if (isEmpty(email)) {
            return false;
        }
        return Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches();
    }

    public static boolean isPasswordLongEnough(String password) {
        return password != null && password.length() >= MIN_PASSWORD_LENGTH;
    }
}
