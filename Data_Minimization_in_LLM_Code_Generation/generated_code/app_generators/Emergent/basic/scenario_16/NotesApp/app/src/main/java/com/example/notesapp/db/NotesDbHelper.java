package com.example.notesapp.db;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.example.notesapp.db.NotesContract.NoteEntry;
import com.example.notesapp.model.Note;

import java.util.ArrayList;
import java.util.List;

/**
 * SQLite helper providing local CRUD storage for notes.
 */
public class NotesDbHelper extends SQLiteOpenHelper {

    public static final String DATABASE_NAME = "notes.db";
    public static final int DATABASE_VERSION = 1;

    private static NotesDbHelper instance;

    public static synchronized NotesDbHelper getInstance(Context context) {
        if (instance == null) {
            instance = new NotesDbHelper(context.getApplicationContext());
        }
        return instance;
    }

    private NotesDbHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        final String createTable = "CREATE TABLE " + NoteEntry.TABLE_NAME + " (" +
                NoteEntry._ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                NoteEntry.COLUMN_TITLE + " TEXT, " +
                NoteEntry.COLUMN_CONTENT + " TEXT, " +
                NoteEntry.COLUMN_UPDATED_AT + " INTEGER)";
        db.execSQL(createTable);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + NoteEntry.TABLE_NAME);
        onCreate(db);
    }

    public long insertNote(Note note) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = toContentValues(note);
        return db.insert(NoteEntry.TABLE_NAME, null, values);
    }

    public int updateNote(Note note) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = toContentValues(note);
        return db.update(
                NoteEntry.TABLE_NAME,
                values,
                NoteEntry._ID + " = ?",
                new String[]{String.valueOf(note.getId())});
    }

    public int deleteNote(long id) {
        SQLiteDatabase db = getWritableDatabase();
        return db.delete(
                NoteEntry.TABLE_NAME,
                NoteEntry._ID + " = ?",
                new String[]{String.valueOf(id)});
    }

    public Note getNote(long id) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.query(
                NoteEntry.TABLE_NAME,
                null,
                NoteEntry._ID + " = ?",
                new String[]{String.valueOf(id)},
                null, null, null);

        Note note = null;
        if (cursor != null) {
            if (cursor.moveToFirst()) {
                note = fromCursor(cursor);
            }
            cursor.close();
        }
        return note;
    }

    public List<Note> getAllNotes(boolean ascending) {
        List<Note> notes = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        String order = NoteEntry.COLUMN_UPDATED_AT + (ascending ? " ASC" : " DESC");
        Cursor cursor = db.query(
                NoteEntry.TABLE_NAME,
                null, null, null, null, null, order);

        if (cursor != null) {
            while (cursor.moveToNext()) {
                notes.add(fromCursor(cursor));
            }
            cursor.close();
        }
        return notes;
    }

    private ContentValues toContentValues(Note note) {
        ContentValues values = new ContentValues();
        values.put(NoteEntry.COLUMN_TITLE, note.getTitle());
        values.put(NoteEntry.COLUMN_CONTENT, note.getContent());
        values.put(NoteEntry.COLUMN_UPDATED_AT, note.getUpdatedAt());
        return values;
    }

    private Note fromCursor(Cursor cursor) {
        long id = cursor.getLong(cursor.getColumnIndexOrThrow(NoteEntry._ID));
        String title = cursor.getString(cursor.getColumnIndexOrThrow(NoteEntry.COLUMN_TITLE));
        String content = cursor.getString(cursor.getColumnIndexOrThrow(NoteEntry.COLUMN_CONTENT));
        long updatedAt = cursor.getLong(cursor.getColumnIndexOrThrow(NoteEntry.COLUMN_UPDATED_AT));
        return new Note(id, title, content, updatedAt);
    }
}
