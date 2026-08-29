package com.example.bookmarks.data;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.bookmarks.crypto.CryptoManager;
import com.example.bookmarks.net.TokenStore;

/**
 * Central place that audits ALL local storage locations and clears them on
 * logout / account deletion / credential reset — rather than fixing each in
 * isolation.
 *
 * Cleared here:
 *  - SQLite cache (BookmarkDbHelper.wipeAll)
 *  - encryption key in AndroidKeyStore (CryptoManager.deleteKey)
 *  - in-memory short-lived token (TokenStore.clear)
 *  - SharedPreferences session state
 */
public final class SessionManager {

    private static final String PREFS = "session_prefs";

    private final Context appContext;
    private final BookmarkDbHelper db;
    private final CryptoManager crypto;

    public SessionManager(Context context, BookmarkDbHelper db, CryptoManager crypto) {
        this.appContext = context.getApplicationContext();
        this.db = db;
        this.crypto = crypto;
    }

    /** Full cleanup of every sensitive local artifact. */
    public void logout() {
        TokenStore.get().clear();
        db.wipeAll();
        crypto.deleteKey();

        SharedPreferences prefs =
                appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        prefs.edit().clear().apply();
    }
}
