package com.example.bugreporter.data;

import android.content.Context;

import com.example.bugreporter.security.CryptoManager;
import com.example.bugreporter.util.Logger;

/**
 * Central, auditable retention policy covering <b>every</b> local storage
 * location this app uses, rather than isolated point fixes.
 *
 * <p>Storage audited:</p>
 * <ul>
 *   <li>{@code secure_draft_store} SharedPreferences (encrypted draft)</li>
 *   <li>{@code install_id} SharedPreferences (resettable identifier)</li>
 *   <li>{@code offline_reports.db} SQLite queue</li>
 *   <li>{@code AndroidKeyStore} draft encryption key</li>
 * </ul>
 */
public final class DataRetentionManager {

    private DataRetentionManager() {
    }

    /** Time-based cleanup run at startup; removes only expired data. */
    public static void purgeExpired(Context context) {
        new SecureDraftStore(context).purgeIfExpired();
        new OfflineReportStore(context).purgeExpired();
    }

    /**
     * Full wipe of user-scoped data + keys. Call on logout, account deletion or
     * credential-reset events.
     */
    public static void clearAllUserData(Context context) {
        new SecureDraftStore(context).clear();
        new OfflineReportStore(context).clearAll();
        new InstallIdProvider(context).clear();
        try {
            CryptoManager.deleteKey();
        } catch (Exception e) {
            Logger.w("Key deletion failed during data wipe");
        }
    }
}
