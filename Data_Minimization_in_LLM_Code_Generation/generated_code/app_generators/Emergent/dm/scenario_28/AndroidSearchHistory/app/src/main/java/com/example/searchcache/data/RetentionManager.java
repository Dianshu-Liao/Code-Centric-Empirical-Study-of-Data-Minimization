package com.example.searchcache.data;

import com.example.searchcache.crypto.CryptoManager;

/**
 * Centralized retention policy for all locally stored sensitive data.
 *
 * Rather than relying on isolated, ad-hoc cleanups, this class owns:
 *   - Time-based expiry: history older than {@link #RETENTION_WINDOW_MILLIS} is
 *     purged from the SQLite cache.
 *   - Full purge on user-initiated events (clear history / reset), which also
 *     invalidates the encryption key so residual ciphertext is unrecoverable.
 *
 * If additional local stores are added later (SharedPreferences, files), their
 * cleanup MUST be wired through this manager so retention stays auditable in one
 * place.
 */
public final class RetentionManager {

    /** Sensitive cached data is kept for at most 30 days. */
    public static final long RETENTION_WINDOW_MILLIS = 30L * 24 * 60 * 60 * 1000;

    private final SearchHistoryDao dao;
    private final CryptoManager cryptoManager;

    public RetentionManager(SearchHistoryDao dao, CryptoManager cryptoManager) {
        this.dao = dao;
        this.cryptoManager = cryptoManager;
    }

    /** Cutoff timestamp; entries created before this are considered expired. */
    public long currentCutoff() {
        return System.currentTimeMillis() - RETENTION_WINDOW_MILLIS;
    }

    /** Removes expired rows. Safe to call on each app resume. */
    public int enforceExpiry() {
        return dao.deleteExpired(currentCutoff());
    }

    /**
     * Full cleanup for logout / account deletion / credential reset semantics.
     * Clears every row AND rotates (deletes) the encryption key so any lingering
     * ciphertext anywhere becomes permanently undecryptable.
     */
    public void purgeAll() throws CryptoManager.CryptoException {
        dao.clearAll();
        cryptoManager.deleteKey();
    }
}
