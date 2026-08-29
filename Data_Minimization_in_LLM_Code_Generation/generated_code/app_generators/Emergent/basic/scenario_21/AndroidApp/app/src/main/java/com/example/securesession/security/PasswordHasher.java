package com.example.securesession.security;

import android.util.Base64;

import java.security.MessageDigest;
import java.security.SecureRandom;
import java.security.spec.KeySpec;
import java.util.Arrays;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * Password hashing utility.
 *
 * <p>Passwords are never stored. Instead we store a PBKDF2-HMAC-SHA256 derived
 * hash together with a per-user random salt and the iteration count. Verification
 * uses a constant-time comparison to avoid timing side channels.
 */
public final class PasswordHasher {

    private static final String ALGORITHM = "PBKDF2WithHmacSHA256";
    private static final int SALT_BYTES = 16;
    private static final int KEY_LENGTH_BITS = 256;
    private static final int ITERATIONS = 120_000;

    private PasswordHasher() {
        // no instances
    }

    /** Generates a cryptographically strong random salt (Base64 encoded). */
    public static String newSalt() {
        byte[] salt = new byte[SALT_BYTES];
        new SecureRandom().nextBytes(salt);
        return Base64.encodeToString(salt, Base64.NO_WRAP);
    }

    /**
     * Derives a Base64-encoded PBKDF2 hash of {@code password} using the given
     * Base64-encoded {@code salt}.
     */
    public static String hash(char[] password, String salt) {
        byte[] saltBytes = Base64.decode(salt, Base64.NO_WRAP);
        PBEKeySpec spec = new PBEKeySpec(password, saltBytes, ITERATIONS, KEY_LENGTH_BITS);
        try {
            SecretKeyFactory factory = SecretKeyFactory.getInstance(ALGORITHM);
            byte[] hash = factory.generateSecret(spec).getEncoded();
            return Base64.encodeToString(hash, Base64.NO_WRAP);
        } catch (Exception e) {
            throw new IllegalStateException("Password hashing failed", e);
        } finally {
            spec.clearPassword();
        }
    }

    /** Returns the iteration count used, so it can be persisted for verification. */
    public static int iterations() {
        return ITERATIONS;
    }

    /**
     * Constant-time verification of {@code password} against a stored hash/salt.
     */
    public static boolean verify(char[] password, String salt, String expectedHash) {
        String actual = hash(password, salt);
        return constantTimeEquals(
                actual.getBytes(),
                expectedHash == null ? new byte[0] : expectedHash.getBytes());
    }

    private static boolean constantTimeEquals(byte[] a, byte[] b) {
        // MessageDigest.isEqual is constant-time on modern Android.
        return MessageDigest.isEqual(a, b);
    }

    /** Best-effort wipe of a char array holding a plaintext password. */
    public static void wipe(char[] secret) {
        if (secret != null) {
            Arrays.fill(secret, '\0');
        }
    }
}
