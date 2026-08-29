package com.example.encryptednotes.data;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

/**
 * SQLite helper. The database stores ONLY encrypted blobs plus non-sensitive
 * timestamps — no plaintext note content is ever written to disk.
 */
public final class NoteDbHelper extends SQLiteOpenHelper {

    public static final String DB_NAME = "notes.db";
    private static final int DB_VERSION = 1;

    public NoteDbHelper(Context context) {
        super(context.getApplicationContext(), DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(NoteContract.CREATE_TABLE);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Encrypted content is not migratable in a lightweight demo; recreate.
        db.execSQL("DROP TABLE IF EXISTS " + NoteContract.TABLE);
        onCreate(db);
    }
}
