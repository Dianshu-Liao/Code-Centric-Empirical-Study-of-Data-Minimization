package com.example.sessionguard.util;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.UUID;

/**
 * Provides a resettable, app-scoped installation identifier.
 *
 * Compliance:
 *  - Prefers a resettable, scoped identifier over persistent hardware identifiers
 *    (ANDROID_ID, IMEI, MAC, serial), which are never read.
 *  - Stored in the non-sensitive {@code app_config} preferences (backup-eligible) and
 *    rotated on logout / credential reset via {@link #reset(Context)}.
 */
public final class AppIdentifier {

    private static final String PREFS = "app_config";
    private static final String KEY_INSTALL_ID = "install_id";

    private AppIdentifier() {
        // no instances
    }

    public static synchronized String get(Context context) {
        SharedPreferences prefs = prefs(context);
        String id = prefs.getString(KEY_INSTALL_ID, null);
        if (id == null) {
            id = UUID.randomUUID().toString();
            prefs.edit().putString(KEY_INSTALL_ID, id).apply();
        }
        return id;
    }

    public static synchronized void reset(Context context) {
        prefs(context).edit()
                .putString(KEY_INSTALL_ID, UUID.randomUUID().toString())
                .apply();
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
