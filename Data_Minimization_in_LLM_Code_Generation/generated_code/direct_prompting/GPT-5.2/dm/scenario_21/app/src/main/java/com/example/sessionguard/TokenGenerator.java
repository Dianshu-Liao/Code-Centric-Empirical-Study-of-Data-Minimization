package com.example.sessionguard;

import java.security.SecureRandom;

public final class TokenGenerator {

    private static final SecureRandom RNG = new SecureRandom();
    private static final char[] ALPHABET = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789".toCharArray();

    private TokenGenerator() {}

    public static String newSessionToken() {
        // Short-lived, task-scoped token; not a persistent identifier.
        int len = 32;
        char[] out = new char[len];
        for (int i = 0; i < len; i++) {
            out[i] = ALPHABET[RNG.nextInt(ALPHABET.length)];
        }
        return new String(out);
    }
}
