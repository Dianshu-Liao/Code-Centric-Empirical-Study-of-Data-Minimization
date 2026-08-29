package com.example.bookmarks.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.database.sqlite.SQLiteQueryBuilder;

import com.example.bookmarks.crypto.CryptoManager;
import com.example.bookmarks.model.Bookmark;
import com.example.bookmarks.util.SecureLog;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Encrypted local cache of bookmarks.
 *
 * DATA MINIMIZATION applied here:
 * - Every sensitive column is stored encrypted (AES-GCM via CryptoManager).
 * - Queries use SQLiteQueryBuilder with setStrict(true) and a projection map
 *   (setProjectionMap) so only whitelisted columns can ever be returned.
 * - Reads request an EXPLICIT projection, a row-level predicate, and a LIMIT;
 *   the app never issues SELECT * or unbounded table scans.
 * - Rows carry an expires_at column enabling time-based retention cleanup.
 */
public final class BookmarkDbHelper extends SQLiteOpenHelper {

    private static final String DB_NAME = "bookmarks.db";
    private static final int DB_VERSION = 1;

    // Retention: locally cached bookmarks live at most 30 days before re-sync.
    private static final long RETENTION_MS = 30L * 24 * 60 * 60 * 1000;
    private static final String READ_LIMIT = "200";

    private final CryptoManager crypto;

    // Whitelist of columns any query is allowed to project.
    private static final Map<String, String> PROJECTION_MAP = new HashMap<>();
    static {
        PROJECTION_MAP.put(BookmarkContract.Entry.COL_SERVER_ID, BookmarkContract.Entry.COL_SERVER_ID);
        PROJECTION_MAP.put(BookmarkContract.Entry.COL_TITLE, BookmarkContract.Entry.COL_TITLE);
        PROJECTION_MAP.put(BookmarkContract.Entry.COL_URL, BookmarkContract.Entry.COL_URL);
        PROJECTION_MAP.put(BookmarkContract.Entry.COL_NOTE, BookmarkContract.Entry.COL_NOTE);
        PROJECTION_MAP.put(BookmarkContract.Entry.COL_CREATED_AT, BookmarkContract.Entry.COL_CREATED_AT);
    }

    public BookmarkDbHelper(Context context, CryptoManager crypto) {
        super(context.getApplicationContext(), DB_NAME, null, DB_VERSION);
        this.crypto = crypto;
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + BookmarkContract.Entry.TABLE + " ("
                + BookmarkContract.Entry._ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + BookmarkContract.Entry.COL_SERVER_ID + " TEXT UNIQUE NOT NULL, "
                + BookmarkContract.Entry.COL_TITLE + " TEXT NOT NULL, "
                + BookmarkContract.Entry.COL_URL + " TEXT NOT NULL, "
                + BookmarkContract.Entry.COL_NOTE + " TEXT, "
                + BookmarkContract.Entry.COL_CREATED_AT + " INTEGER NOT NULL, "
                + BookmarkContract.Entry.COL_EXPIRES_AT + " INTEGER NOT NULL)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldV, int newV) {
        db.execSQL("DROP TABLE IF EXISTS " + BookmarkContract.Entry.TABLE);
        onCreate(db);
    }

    public void upsert(Bookmark b) {
        try {
            ContentValues values = new ContentValues();
            values.put(BookmarkContract.Entry.COL_SERVER_ID, b.serverId);
            values.put(BookmarkContract.Entry.COL_TITLE, crypto.encrypt(b.title));
            values.put(BookmarkContract.Entry.COL_URL, crypto.encrypt(b.url));
            values.put(BookmarkContract.Entry.COL_NOTE, crypto.encrypt(b.note));
            values.put(BookmarkContract.Entry.COL_CREATED_AT, b.createdAt);
            values.put(BookmarkContract.Entry.COL_EXPIRES_AT, b.createdAt + RETENTION_MS);
            getWritableDatabase().insertWithOnConflict(
                    BookmarkContract.Entry.TABLE, null, values,
                    SQLiteDatabase.CONFLICT_REPLACE);
        } catch (Exception e) {
            SecureLog.e("upsert failed", e);
        }
    }

    /** Returns non-expired bookmarks with an explicit, bounded, whitelisted query. */
    public List<Bookmark> queryActive() {
        purgeExpired(); // enforce retention on every read

        List<Bookmark> result = new ArrayList<>();

        SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
        qb.setTables(BookmarkContract.Entry.TABLE);
        qb.setStrict(true);                 // reject any column not in the map
        qb.setProjectionMap(PROJECTION_MAP); // column whitelist

        String[] projection = {
                BookmarkContract.Entry.COL_SERVER_ID,
                BookmarkContract.Entry.COL_TITLE,
                BookmarkContract.Entry.COL_URL,
                BookmarkContract.Entry.COL_NOTE,
                BookmarkContract.Entry.COL_CREATED_AT
        };
        String selection = BookmarkContract.Entry.COL_EXPIRES_AT + " > ?";
        String[] selectionArgs = { String.valueOf(System.currentTimeMillis()) };
        String orderBy = BookmarkContract.Entry.COL_CREATED_AT + " DESC";

        try (Cursor c = qb.query(getReadableDatabase(), projection, selection,
                selectionArgs, null, null, orderBy, READ_LIMIT)) {
            int idxId = c.getColumnIndexOrThrow(BookmarkContract.Entry.COL_SERVER_ID);
            int idxTitle = c.getColumnIndexOrThrow(BookmarkContract.Entry.COL_TITLE);
            int idxUrl = c.getColumnIndexOrThrow(BookmarkContract.Entry.COL_URL);
            int idxNote = c.getColumnIndexOrThrow(BookmarkContract.Entry.COL_NOTE);
            int idxCreated = c.getColumnIndexOrThrow(BookmarkContract.Entry.COL_CREATED_AT);
            while (c.moveToNext()) {
                result.add(new Bookmark(
                        c.getString(idxId),
                        crypto.decrypt(c.getString(idxTitle)),
                        crypto.decrypt(c.getString(idxUrl)),
                        crypto.decrypt(c.getString(idxNote)),
                        c.getLong(idxCreated)));
            }
        } catch (Exception e) {
            SecureLog.e("query failed", e);
        }
        return result;
    }

    /** Time-based expiry cleanup of stale rows. */
    public void purgeExpired() {
        getWritableDatabase().delete(
                BookmarkContract.Entry.TABLE,
                BookmarkContract.Entry.COL_EXPIRES_AT + " <= ?",
                new String[]{ String.valueOf(System.currentTimeMillis()) });
    }

    /** Full wipe of local user data (logout / account deletion / reset). */
    public void wipeAll() {
        getWritableDatabase().delete(BookmarkContract.Entry.TABLE, null, null);
    }
}
