package com.example.encryptednotes.data;

import android.provider.BaseColumns;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * Schema contract with an explicit column whitelist / projection map used to
 * enforce column-level data minimization on every query
 * (see {@link NoteRepository}).
 */
public final class NoteContract {

    private NoteContract() {}

    public static final String TABLE = "notes";

    public static final String _ID = BaseColumns._ID;
    public static final String COL_TITLE_ENC = "title_enc";   // AES-GCM blob
    public static final String COL_BODY_ENC = "body_enc";     // AES-GCM blob
    public static final String COL_CREATED_AT = "created_at";
    public static final String COL_UPDATED_AT = "updated_at";
    public static final String COL_EXPIRES_AT = "expires_at"; // retention/TTL

    /** Columns returned when rendering the list — body is intentionally excluded. */
    public static final String[] LIST_PROJECTION = new String[] {
            _ID, COL_TITLE_ENC, COL_UPDATED_AT
    };

    /** Columns returned when opening a single note for editing. */
    public static final String[] DETAIL_PROJECTION = new String[] {
            _ID, COL_TITLE_ENC, COL_BODY_ENC, COL_CREATED_AT, COL_UPDATED_AT
    };

    /**
     * Whitelist of queryable columns. SQLiteQueryBuilder.setProjectionMap()
     * combined with setStrict(true) rejects any attempt to select or filter on
     * columns outside this map.
     */
    public static final Map<String, String> PROJECTION_MAP;
    static {
        Map<String, String> map = new HashMap<>();
        map.put(_ID, _ID);
        map.put(COL_TITLE_ENC, COL_TITLE_ENC);
        map.put(COL_BODY_ENC, COL_BODY_ENC);
        map.put(COL_CREATED_AT, COL_CREATED_AT);
        map.put(COL_UPDATED_AT, COL_UPDATED_AT);
        map.put(COL_EXPIRES_AT, COL_EXPIRES_AT);
        PROJECTION_MAP = Collections.unmodifiableMap(map);
    }

    public static final String CREATE_TABLE =
            "CREATE TABLE " + TABLE + " (" +
                    _ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    COL_TITLE_ENC + " BLOB NOT NULL, " +
                    COL_BODY_ENC + " BLOB NOT NULL, " +
                    COL_CREATED_AT + " INTEGER NOT NULL, " +
                    COL_UPDATED_AT + " INTEGER NOT NULL, " +
                    COL_EXPIRES_AT + " INTEGER NOT NULL)";
}
