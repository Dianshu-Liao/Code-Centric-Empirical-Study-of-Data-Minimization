package com.example.securesession.security;

import android.util.Base64;

import java.security.SecureRandom;

/**
 * Generates opaque, high-entropy session tokens using {@link SecureRandom}.
 */
public final class TokenGenerator {

    private static final int TOKEN_BYTES = 32; // 256 bits of entropy

    private TokenGenerator() {
        // no instances
    }

    public static String newToken() {
        byte[] raw = new byte[TOKEN_BYTES];
        new SecureRandom().nextBytes(raw);
        return Base64.encodeToString(raw, Base64.NO_WRAP | Base64.URL_SAFE);
    }
}
