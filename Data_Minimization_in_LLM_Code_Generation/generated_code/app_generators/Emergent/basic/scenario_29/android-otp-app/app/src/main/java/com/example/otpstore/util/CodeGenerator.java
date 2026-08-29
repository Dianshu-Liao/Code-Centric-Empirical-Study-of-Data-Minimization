package com.example.otpstore.util;

import java.security.SecureRandom;

/**
 * Generates cryptographically strong numeric one-time codes.
 */
public final class CodeGenerator {

    private static final SecureRandom RANDOM = new SecureRandom();

    private CodeGenerator() {
        // Utility class, no instances.
    }

    /**
     * Generates a zero-padded numeric code of the requested length.
     *
     * @param length number of digits (must be between 1 and 9 inclusive)
     * @return a numeric string such as "042917"
     */
    public static String generateNumericCode(int length) {
        if (length < 1 || length > 9) {
            throw new IllegalArgumentException("length must be between 1 and 9");
        }

        int bound = (int) Math.pow(10, length);
        int value = RANDOM.nextInt(bound);

        StringBuilder sb = new StringBuilder(Integer.toString(value));
        while (sb.length() < length) {
            sb.insert(0, '0');
        }
        return sb.toString();
    }
}
