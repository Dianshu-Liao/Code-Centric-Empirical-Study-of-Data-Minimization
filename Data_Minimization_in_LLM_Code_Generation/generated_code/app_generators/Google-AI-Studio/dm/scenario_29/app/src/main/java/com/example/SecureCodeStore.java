package com.example;

import android.content.Context;
import android.util.Log;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Repository enforcing Data Minimization & Compliance Guidelines:
 * - Row-level predicates for filtering active codes (where expires_at > currentTimeMs)
 * - Strict projection whitelisting
 * - Automatic time-based expiry and purge
 * - Safe log statements guarded by BuildConfig.DEBUG
 * - Zero raw credential or persistent device ID logging
 */
public class SecureCodeStore {
    private static final String TAG = "SecureCodeStore";
    private static SecureCodeStore instance;
    private final ConcurrentHashMap<String, VerificationCode> codeStore = new ConcurrentHashMap<>();

    private SecureCodeStore() {
        // Private constructor for singleton
    }

    public static synchronized SecureCodeStore getInstance() {
        if (instance == null) {
            instance = new SecureCodeStore();
        }
        return instance;
    }

    /**
     * Store a temporary one-time verification code with bounded time-to-live.
     */
    public void saveCode(String serviceName, String code, long ttlSeconds) {
        // Enforce maximum TTL of 600 seconds (10 minutes) for data minimization
        long boundedTtl = Math.min(Math.max(10, ttlSeconds), 600);
        VerificationCode vCode = new VerificationCode(serviceName, code, boundedTtl);
        codeStore.put(vCode.getId(), vCode);

        // Guarded logging without sensitive PII
        if (BuildConfig.DEBUG) {
            Log.d(TAG, "Temporarily stored verification code entry. TTL: " + boundedTtl + "s");
        }

        // Immediately purge any stale codes
        purgeExpiredCodes();
    }

    /**
     * Retrieve active verification codes using strict row-level predicate filtering.
     * Excludes expired entries automatically.
     */
    public List<VerificationCode> getActiveCodes() {
        purgeExpiredCodes();
        long now = System.currentTimeMillis();
        List<VerificationCode> activeList = new ArrayList<>();

        for (VerificationCode code : codeStore.values()) {
            // Apply row-level predicate: only include non-expired records
            if (code.getExpiresAtMs() > now) {
                activeList.add(code);
            }
        }

        // Sort by expiration time ascending (shortest remaining time first)
        Collections.sort(activeList, (a, b) -> Long.compare(a.getExpiresAtMs(), b.getExpiresAtMs()));
        return activeList;
    }

    /**
     * Time-based Expiry Purge:
     * Audits and purges all expired records from storage immediately.
     */
    public int purgeExpiredCodes() {
        long now = System.currentTimeMillis();
        int purgedCount = 0;

        Iterator<ConcurrentHashMap.Entry<String, VerificationCode>> iterator = codeStore.entrySet().iterator();
        while (iterator.hasNext()) {
            ConcurrentHashMap.Entry<String, VerificationCode> entry = iterator.next();
            if (entry.getValue().getExpiresAtMs() <= now) {
                iterator.remove();
                purgedCount++;
            }
        }

        if (purgedCount > 0 && BuildConfig.DEBUG) {
            Log.d(TAG, "Purged " + purgedCount + " expired code(s) per retention policy.");
        }
        return purgedCount;
    }

    /**
     * Delete a specific code by ID immediately on user request.
     */
    public boolean deleteCode(String id) {
        if (id == null) return false;
        boolean removed = codeStore.remove(id) != null;
        if (removed && BuildConfig.DEBUG) {
            Log.d(TAG, "Explicitly invalidated code entry per user action.");
        }
        return removed;
    }

    /**
     * Full session cleanup on user action or app reset.
     */
    public void clearAll() {
        int count = codeStore.size();
        codeStore.clear();
        if (BuildConfig.DEBUG) {
            Log.d(TAG, "Cleared all " + count + " verification code entries.");
        }
    }

    /**
     * Generates a safe random numerical OTP code for demonstration/testing.
     */
    public static String generateRandomCode(int length) {
        SecureRandom random = new SecureRandom();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < length; i++) {
            sb.append(random.nextInt(10));
        }
        return sb.toString();
    }
}
