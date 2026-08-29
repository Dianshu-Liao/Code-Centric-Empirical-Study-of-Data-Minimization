package com.example.bugreporter.data;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.UUID;

/**
 * Supplies a <b>resettable, install-scoped</b> identifier used purely to
 * correlate multiple reports from the same install.
 *
 * <p>This is preferred over persistent hardware identifiers: it is a random
 * UUID that never leaves the app sandbox except inside a report payload, can be
 * regenerated with {@link #reset()}, and is fully cleared with {@link #clear()}
 * on logout / account-deletion / reset events.</p>
 */
public final class InstallIdProvider {

    private static final String PREFS = "install_id";
    private static final String KEY_INSTALL_ID = "install_id";

    private final SharedPreferences prefs;

    public InstallIdProvider(Context context) {
        this.prefs = context.getApplicationContext()
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public synchronized String get() {
        String id = prefs.getString(KEY_INSTALL_ID, null);
        if (id == null) {
            id = UUID.randomUUID().toString();
            prefs.edit().putString(KEY_INSTALL_ID, id).apply();
        }
        return id;
    }

    public synchronized String reset() {
        String id = UUID.randomUUID().toString();
        prefs.edit().putString(KEY_INSTALL_ID, id).apply();
        return id;
    }

    public void clear() {
        prefs.edit().remove(KEY_INSTALL_ID).apply();
    }
}
