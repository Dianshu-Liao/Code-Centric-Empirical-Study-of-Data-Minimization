package com.example.financedashboard.util;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.UUID;

/**
 * Provides a resettable, app-scoped installation identifier.
 * Data minimization: persistent hardware identifiers (ANDROID_ID, IMEI, serial,
 * MAC) are deliberately NOT used. This identifier is a random UUID that the user
 * can reset (e.g. on logout), limiting long-term / cross-context tracking.
 */
public final class AppIdentity {

    private static final String PREFS = "user_prefs";
    private static final String KEY_INSTALL_ID = "install_id";

    private AppIdentity() { }

    public static synchronized String getInstallId(Context context) {
        SharedPreferences prefs = context.getApplicationContext()
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String id = prefs.getString(KEY_INSTALL_ID, null);
        if (id == null) {
            id = UUID.randomUUID().toString();
            prefs.edit().putString(KEY_INSTALL_ID, id).apply();
        }
        return id;
    }

    /** Reset the scoped identifier (logout / account reset). */
    public static synchronized void reset(Context context) {
        context.getApplicationContext()
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit()
                .remove(KEY_INSTALL_ID)
                .apply();
    }
}
