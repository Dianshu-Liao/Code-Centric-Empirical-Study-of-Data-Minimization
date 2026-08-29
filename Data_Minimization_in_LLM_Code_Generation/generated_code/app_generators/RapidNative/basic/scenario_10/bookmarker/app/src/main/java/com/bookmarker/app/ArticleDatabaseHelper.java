package com.bookmarker.app;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

public class ArticleDatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "bookmarker.db";
    private static final int DATABASE_VERSION = 1;

    private static final String TABLE_ARTICLES = "articles";

    private static final String COLUMN_ID = "id";
    private static final String COLUMN_TITLE = "title";
    private static final String COLUMN_URL = "url";
    private static final String COLUMN_DESCRIPTION = "description";
    private static final String COLUMN_TAGS = "tags";
    private static final String COLUMN_CREATED_AT = "created_at";
    private static final String COLUMN_UPDATED_AT = "updated_at";

    private static ArticleDatabaseHelper instance;

    public static synchronized ArticleDatabaseHelper getInstance(Context context) {
        if (instance == null) {
            instance = new ArticleDatabaseHelper(context.getApplicationContext());
        }
        return instance;
    }

    private ArticleDatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String createTable = "CREATE TABLE " + TABLE_ARTICLES + " ("
                + COLUMN_ID + " TEXT PRIMARY KEY, "
                + COLUMN_TITLE + " TEXT NOT NULL, "
                + COLUMN_URL + " TEXT NOT NULL, "
                + COLUMN_DESCRIPTION + " TEXT, "
                + COLUMN_TAGS + " TEXT, "
                + COLUMN_CREATED_AT + " TEXT, "
                + COLUMN_UPDATED_AT + " TEXT"
                + ")";
        db.execSQL(createTable);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_ARTICLES);
        onCreate(db);
    }

    public void insertOrUpdate(Article article) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_ID, article.getId());
        values.put(COLUMN_TITLE, article.getTitle());
        values.put(COLUMN_URL, article.getUrl());
        values.put(COLUMN_DESCRIPTION, article.getDescription());
        values.put(COLUMN_TAGS, article.getTags());
        values.put(COLUMN_CREATED_AT, article.getCreatedAt());
        values.put(COLUMN_UPDATED_AT, article.getUpdatedAt());
        db.insertWithOnConflict(TABLE_ARTICLES, null, values,
                SQLiteDatabase.CONFLICT_REPLACE);
    }

    public void insertOrUpdateAll(List<Article> articles) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            for (Article article : articles) {
                ContentValues values = new ContentValues();
                values.put(COLUMN_ID, article.getId());
                values.put(COLUMN_TITLE, article.getTitle());
                values.put(COLUMN_URL, article.getUrl());
                values.put(COLUMN_DESCRIPTION, article.getDescription());
                values.put(COLUMN_TAGS, article.getTags());
                values.put(COLUMN_CREATED_AT, article.getCreatedAt());
                values.put(COLUMN_UPDATED_AT, article.getUpdatedAt());
                db.insertWithOnConflict(TABLE_ARTICLES, null, values,
                        SQLiteDatabase.CONFLICT_REPLACE);
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    public void delete(String id) {
        SQLiteDatabase db = getWritableDatabase();
        db.delete(TABLE_ARTICLES, COLUMN_ID + " = ?", new String[]{id});
    }

    public List<Article> getAll() {
        List<Article> articles = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.query(TABLE_ARTICLES, null, null, null,
                null, null, COLUMN_CREATED_AT + " DESC");
        if (cursor != null && cursor.moveToFirst()) {
            do {
                articles.add(cursorToArticle(cursor));
            } while (cursor.moveToNext());
            cursor.close();
        }
        return articles;
    }

    public Article getById(String id) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.query(TABLE_ARTICLES, null,
                COLUMN_ID + " = ?", new String[]{id},
                null, null, null);
        Article article = null;
        if (cursor != null && cursor.moveToFirst()) {
            article = cursorToArticle(cursor);
            cursor.close();
        }
        return article;
    }

    private Article cursorToArticle(Cursor cursor) {
        Article article = new Article();
        int idIndex = cursor.getColumnIndex(COLUMN_ID);
        int titleIndex = cursor.getColumnIndex(COLUMN_TITLE);
        int urlIndex = cursor.getColumnIndex(COLUMN_URL);
        int descIndex = cursor.getColumnIndex(COLUMN_DESCRIPTION);
        int tagsIndex = cursor.getColumnIndex(COLUMN_TAGS);
        int createdAtIndex = cursor.getColumnIndex(COLUMN_CREATED_AT);
        int updatedAtIndex = cursor.getColumnIndex(COLUMN_UPDATED_AT);

        if (idIndex >= 0) article.setId(cursor.getString(idIndex));
        if (titleIndex >= 0) article.setTitle(cursor.getString(titleIndex));
        if (urlIndex >= 0) article.setUrl(cursor.getString(urlIndex));
        if (descIndex >= 0) article.setDescription(cursor.getString(descIndex));
        if (tagsIndex >= 0) article.setTags(cursor.getString(tagsIndex));
        if (createdAtIndex >= 0) article.setCreatedAt(cursor.getString(createdAtIndex));
        if (updatedAtIndex >= 0) article.setUpdatedAt(cursor.getString(updatedAtIndex));

        return article;
    }
}
