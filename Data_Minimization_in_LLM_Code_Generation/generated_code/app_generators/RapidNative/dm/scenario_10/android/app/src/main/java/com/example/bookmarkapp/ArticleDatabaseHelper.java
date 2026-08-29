package com.example.bookmarkapp;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.database.sqlite.SQLiteQueryBuilder;
import android.util.Log;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Local SQLite store for articles.
 *
 * Data minimization:
 * - Only the columns defined in Article.ALL_COLUMNS are stored.
 * - SQLiteQueryBuilder.setProjectionMap() enforces column whitelisting.
 * - setStrict(true) prevents unrecognized columns in queries.
 * - Queries specify explicit projections and apply row-level predicates.
 */
public class ArticleDatabaseHelper extends SQLiteOpenHelper {

    private static final String TAG = "ArticleDB";
    private static final String DB_NAME = "articles.db";
    private static final int DB_VERSION = 1;

    private static final String CREATE_TABLE =
            "CREATE TABLE " + Article.TABLE_NAME + " ("
                    + Article.COL_ID        + " TEXT PRIMARY KEY,"
                    + Article.COL_TITLE     + " TEXT NOT NULL,"
                    + Article.COL_URL       + " TEXT NOT NULL,"
                    + Article.COL_SUMMARY   + " TEXT,"
                    + Article.COL_SAVED_AT  + " INTEGER NOT NULL,"
                    + Article.COL_REMOTE_ID + " TEXT"
                    + ")";

    // Column whitelist for SQLiteQueryBuilder
    private final Map<String, String> projectionMap;

    public ArticleDatabaseHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
        projectionMap = new HashMap<>();
        for (String col : Article.ALL_COLUMNS) {
            projectionMap.put(col, Article.TABLE_NAME + "." + col);
        }
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(CREATE_TABLE);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + Article.TABLE_NAME);
        onCreate(db);
    }

    /**
     * Insert a single article. Returns the row id.
     */
    public long insert(Article article) {
        SQLiteDatabase db = getWritableDatabase();
        return db.insert(Article.TABLE_NAME, null, article.toContentValues());
    }

    /**
     * Update remote_id after successful sync.
     */
    public int updateRemoteId(String localId, String remoteId) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(Article.COL_REMOTE_ID, remoteId);
        return db.update(Article.TABLE_NAME, cv,
                Article.COL_ID + " = ?", new String[]{localId});
    }

    /**
     * Query all articles ordered by saved_at descending.
     * Uses SQLiteQueryBuilder with strict column whitelisting.
     */
    public List<Article> getAllArticles() {
        SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
        qb.setTables(Article.TABLE_NAME);
        qb.setProjectionMap(projectionMap);
        qb.setStrict(true); // reject unknown columns

        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = qb.query(db,
                Article.ALL_COLUMNS,   // explicit projection
                null,                   // no selection — all rows owned by this user
                null,                   // no selection args
                null,                   // no groupBy
                null,                   // no having
                Article.COL_SAVED_AT + " DESC",
                "100"                   // LIMIT to bound result size
        );

        List<Article> articles = new ArrayList<>();
        try {
            while (cursor.moveToNext()) {
                articles.add(Article.fromCursor(cursor));
            }
        } finally {
            cursor.close();
        }
        return articles;
    }

    /**
     * Query a single article by local id with explicit projection.
     */
    public Article getArticleById(String id) {
        SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
        qb.setTables(Article.TABLE_NAME);
        qb.setProjectionMap(projectionMap);
        qb.setStrict(true);

        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = qb.query(db,
                Article.ALL_COLUMNS,
                Article.COL_ID + " = ?",
                new String[]{id},
                null, null, null, "1"
        );

        try {
            if (cursor.moveToFirst()) {
                return Article.fromCursor(cursor);
            }
            return null;
        } finally {
            cursor.close();
        }
    }

    /**
     * Delete an article by id.
     */
    public int delete(String id) {
        SQLiteDatabase db = getWritableDatabase();
        return db.delete(Article.TABLE_NAME,
                Article.COL_ID + " = ?", new String[]{id});
    }

    /**
     * Get articles not yet synced (remote_id IS NULL).
     */
    public List<Article> getUnsyncedArticles() {
        SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
        qb.setTables(Article.TABLE_NAME);
        qb.setProjectionMap(projectionMap);
        qb.setStrict(true);

        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = qb.query(db,
                Article.ALL_COLUMNS,
                Article.COL_REMOTE_ID + " IS NULL",
                null, null, null,
                Article.COL_SAVED_AT + " ASC",
                "50"
        );

        List<Article> articles = new ArrayList<>();
        try {
            while (cursor.moveToNext()) {
                articles.add(Article.fromCursor(cursor));
            }
        } finally {
            cursor.close();
        }
        return articles;
    }
}
