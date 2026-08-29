package com.secureapp.data;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.secureapp.util.Logger;

/**
 * Data-access layer for user profile data.
 *
 * Every query uses explicit column projection, row-level predicates,
 * and LIMIT bounds. No "SELECT *" queries exist in this class.
 */
public class UserDao {

    // Column whitelist — only these columns are ever projected
    static final String[] ALLOWED_COLUMNS = {
            AppDatabase.COL_ID,
            AppDatabase.COL_USERNAME,
            AppDatabase.COL_DISPLAY_NAME,
            AppDatabase.COL_CREATED_AT,
            AppDatabase.COL_LAST_LOGIN_AT
    };

    private final SQLiteDatabase db;

    public UserDao(SQLiteDatabase db) {
        this.db = db;
    }

    /**
     * Fetch the user profile for the given session user.
     * Uses explicit projection + row predicate + LIMIT 1.
     */
    public Cursor getUserByUsername(String username) {
        if (username == null || username.isEmpty()) {
            return null;
        }

        return db.query(
                AppDatabase.TABLE_USERS,
                ALLOWED_COLUMNS,                    // explicit projection
                AppDatabase.COL_USERNAME + " = ?",  // row predicate
                new String[]{username},
                null,                                // no GROUP BY
                null,                                // no HAVING
                AppDatabase.COL_CREATED_AT + " DESC",
                "1"                                  // LIMIT
        );
    }

    /**
     * Update the last-login timestamp for a user.
     * Updates a single column in a single row.
     */
    public boolean updateLastLogin(String username) {
        if (username == null || username.isEmpty()) {
            return false;
        }

        ContentValues values = new ContentValues();
        values.put(AppDatabase.COL_LAST_LOGIN_AT, System.currentTimeMillis());

        int rows = db.update(
                AppDatabase.TABLE_USERS,
                values,
                AppDatabase.COL_USERNAME + " = ?",
                new String[]{username}
        );

        return rows > 0;
    }

    /**
     * Insert a new user profile.
     * Only stores the minimum required fields — no PII beyond what's needed.
     */
    public long insertUser(String username, String displayName) {
        if (username == null || username.isEmpty()) {
            return -1;
        }

        ContentValues values = new ContentValues();
        values.put(AppDatabase.COL_ID, java.util.UUID.randomUUID().toString());
        values.put(AppDatabase.COL_USERNAME, username);
        values.put(AppDatabase.COL_DISPLAY_NAME,
                displayName != null ? displayName : username);
        values.put(AppDatabase.COL_CREATED_AT, System.currentTimeMillis());
        values.put(AppDatabase.COL_LAST_LOGIN_AT, System.currentTimeMillis());

        long id = db.insertOrThrow(AppDatabase.TABLE_USERS, null, values);
        Logger.debug("User inserted: id=" + id);
        return id;
    }

    /**
     * Delete a user and all associated data on account deletion.
     */
    public boolean deleteUser(String username) {
        if (username == null || username.isEmpty()) {
            return false;
        }

        int rows = db.delete(
                AppDatabase.TABLE_USERS,
                AppDatabase.COL_USERNAME + " = ?",
                new String[]{username}
        );

        Logger.debug("User deleted, rows affected: " + rows);
        return rows > 0;
    }
}
