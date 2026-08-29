package com.example.privatenotes;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class NotesDbHelper extends SQLiteOpenHelper {

    private static final String DB_NAME = "notes.db";
    private static final int DB_VERSION = 1;

    static final String TABLE = "notes";
    static final String COL_ID = "_id";
    static final String COL_CIPHERTEXT = "ciphertext";
    static final String COL_IV = "iv";
    static final String COL_CREATED_AT = "created_at";
    static final String COL_EXPIRES_AT = "expires_at";

    private static final String[] PROJECTION_LATEST = new String[] {
            COL_CIPHERTEXT, COL_IV
    };

    public NotesDbHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override public void onCreate(SQLiteDatabase db) {
        db.execSQL(
                "CREATE TABLE " + TABLE + " (" +
                        COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT," +
                        COL_CIPHERTEXT + " BLOB NOT NULL," +
                        COL_IV + " BLOB NOT NULL," +
                        COL_CREATED_AT + " INTEGER NOT NULL," +
                        COL_EXPIRES_AT + " INTEGER NOT NULL" +
                        ")"
        );
        db.execSQL("CREATE INDEX idx_notes_expires ON " + TABLE + "(" + COL_EXPIRES_AT + ")");
        db.execSQL("CREATE INDEX idx_notes_created ON " + TABLE + "(" + COL_CREATED_AT + ")");
    }

    @Override public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE);
        onCreate(db);
    }

    public void insertNote(byte[] ciphertext, byte[] iv, long createdAt, long expiresAt) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(COL_CIPHERTEXT, ciphertext);
        cv.put(COL_IV, iv);
        cv.put(COL_CREATED_AT, createdAt);
        cv.put(COL_EXPIRES_AT, expiresAt);
        db.insert(TABLE, null, cv);
    }

    public NoteRecord getLatestNote() {
        SQLiteDatabase db = getReadableDatabase();

        // Data minimization: explicit projection, bounded result (LIMIT 1), and selection to avoid expired rows.
        String selection = COL_EXPIRES_AT + " > ?";
        String[] selectionArgs = new String[] { String.valueOf(System.currentTimeMillis()) };
        String orderBy = COL_CREATED_AT + " DESC";
        String limit = "1";

        Cursor c = db.query(
                TABLE,
                PROJECTION_LATEST,
                selection,
                selectionArgs,
                null,
                null,
                orderBy,
                limit
        );

        try {
            if (!c.moveToFirst()) return null;
            byte[] ciphertext = c.getBlob(c.getColumnIndexOrThrow(COL_CIPHERTEXT));
            byte[] iv = c.getBlob(c.getColumnIndexOrThrow(COL_IV));
            return new NoteRecord(ciphertext, iv);
        } finally {
            c.close();
        }
    }

    public void deleteExpired(long now) {
        SQLiteDatabase db = getWritableDatabase();
        String where = COL_EXPIRES_AT + " <= ?";
        String[] args = new String[] { String.valueOf(now) };
        db.delete(TABLE, where, args);
    }

    public void deleteAll() {
        SQLiteDatabase db = getWritableDatabase();
        db.delete(TABLE, null, null);
    }

    public static final class NoteRecord {
        public final byte[] ciphertext;
        public final byte[] iv;

        public NoteRecord(byte[] ciphertext, byte[] iv) {
            this.ciphertext = ciphertext;
            this.iv = iv;
        }
    }
}
