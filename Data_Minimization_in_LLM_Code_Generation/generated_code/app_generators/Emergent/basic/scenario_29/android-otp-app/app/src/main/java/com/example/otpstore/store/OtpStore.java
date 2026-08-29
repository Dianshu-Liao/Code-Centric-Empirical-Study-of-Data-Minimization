package com.example.otpstore.store;

import com.example.otpstore.model.VerificationCode;

import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Thread-safe, in-memory temporary store for one-time verification codes.
 *
 * Codes are deliberately held only in process memory (never persisted to
 * disk) so they disappear when the process ends. Each entry carries its own
 * expiry and is automatically evicted once expired.
 *
 * A single identifier can hold only one active code at a time; requesting a
 * new code overwrites any previous one.
 */
public final class OtpStore {

    private static final OtpStore INSTANCE = new OtpStore();

    private final Map<String, VerificationCode> codes = new ConcurrentHashMap<>();

    private OtpStore() {
    }

    public static OtpStore getInstance() {
        return INSTANCE;
    }

    /**
     * Stores (or replaces) a verification code for its identifier.
     */
    public void put(VerificationCode code) {
        if (code == null || code.getIdentifier() == null) {
            throw new IllegalArgumentException("code and identifier must not be null");
        }
        codes.put(code.getIdentifier(), code);
    }

    /**
     * Returns the currently stored, non-expired code for the identifier, or
     * null if none exists or it has expired. Expired entries are evicted.
     */
    public VerificationCode get(String identifier, long nowMillis) {
        if (identifier == null) {
            return null;
        }
        VerificationCode stored = codes.get(identifier);
        if (stored == null) {
            return null;
        }
        if (stored.isExpired(nowMillis)) {
            codes.remove(identifier, stored);
            return null;
        }
        return stored;
    }

    /**
     * Verifies a submitted code against the stored one.
     *
     * On a successful match the stored code is consumed (removed) so it can
     * never be reused — the defining property of a one-time code.
     *
     * @return true when the code exists, has not expired and matches
     */
    public boolean verify(String identifier, String submittedCode, long nowMillis) {
        if (identifier == null || submittedCode == null) {
            return false;
        }
        VerificationCode stored = get(identifier, nowMillis);
        if (stored == null) {
            return false;
        }
        boolean matches = constantTimeEquals(stored.getCode(), submittedCode);
        if (matches) {
            codes.remove(identifier, stored);
        }
        return matches;
    }

    /**
     * Removes any stored code for the identifier.
     */
    public void invalidate(String identifier) {
        if (identifier != null) {
            codes.remove(identifier);
        }
    }

    /**
     * Removes every stored code.
     */
    public void clear() {
        codes.clear();
    }

    /**
     * Evicts all expired entries. Safe to call periodically.
     *
     * @return the number of entries removed
     */
    public int purgeExpired(long nowMillis) {
        int removed = 0;
        Iterator<Map.Entry<String, VerificationCode>> it = codes.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<String, VerificationCode> entry = it.next();
            if (entry.getValue().isExpired(nowMillis)) {
                it.remove();
                removed++;
            }
        }
        return removed;
    }

    public int size() {
        return codes.size();
    }

    /**
     * Length-constant string comparison to avoid leaking match information
     * through timing side channels.
     */
    private static boolean constantTimeEquals(String a, String b) {
        if (a == null || b == null || a.length() != b.length()) {
            return false;
        }
        int result = 0;
        for (int i = 0; i < a.length(); i++) {
            result |= a.charAt(i) ^ b.charAt(i);
        }
        return result == 0;
    }
}
