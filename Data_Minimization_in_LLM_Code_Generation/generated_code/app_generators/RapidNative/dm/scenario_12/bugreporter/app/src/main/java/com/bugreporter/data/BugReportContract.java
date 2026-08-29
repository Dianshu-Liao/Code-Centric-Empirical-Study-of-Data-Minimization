package com.bugreporter.data;

import android.provider.BaseColumns;

/**
 * Contract class defining the schema for the local bug-reports database.
 * <p>
 * Only the columns listed below exist in the table. All queries MUST specify an
 * explicit projection — wildcard selects are blocked by
 * {@link BugReportDbHelper} via
 * {@link android.database.sqlite.SQLiteQueryBuilder#setStrict(boolean)}.
 */
public final class BugReportContract {

    private BugReportContract() {
        // utility class — no instances
    }

    public static final String TABLE_NAME = "bug_reports";

    public static final class Columns implements BaseColumns {
        public static final String ID = "_id";
        public static final String TITLE = "title";
        public static final String DESCRIPTION = "description";
        public static final String STEPS_TO_REPRODUCE = "steps_to_reproduce";
        public static final String SEVERITY = "severity";
        public static final String DEVICE_MODEL = "device_model";
        public static final String ANDROID_VERSION = "android_version";
        public static final String APP_VERSION = "app_version";
        public static final String INSTANCE_ID = "instance_id";
        public static final String CREATED_AT = "created_at";
        public static final String SUBMITTED = "submitted";
    }

    /** Every column that a client is allowed to read. */
    public static final String[] ALLOWED_PROJECTION = {
            Columns._ID,
            Columns.ID,
            Columns.TITLE,
            Columns.DESCRIPTION,
            Columns.STEPS_TO_REPRODUCE,
            Columns.SEVERITY,
            Columns.DEVICE_MODEL,
            Columns.ANDROID_VERSION,
            Columns.APP_VERSION,
            Columns.INSTANCE_ID,
            Columns.CREATED_AT,
            Columns.SUBMITTED
    };

    /** Minimal projection used by {@code DocumentsProvider} and list queries. */
    public static final String[] MINIMAL_PROJECTION = {
            Columns._ID,
            Columns.ID,
            Columns.TITLE,
            Columns.SEVERITY,
            Columns.CREATED_AT,
            Columns.SUBMITTED
    };

    public static final String SQL_CREATE_TABLE =
            "CREATE TABLE " + TABLE_NAME + " ("
                    + Columns._ID + " INTEGER PRIMARY KEY AUTOINCREMENT,"
                    + Columns.ID + " TEXT NOT NULL UNIQUE,"
                    + Columns.TITLE + " TEXT NOT NULL,"
                    + Columns.DESCRIPTION + " TEXT NOT NULL,"
                    + Columns.STEPS_TO_REPRODUCE + " TEXT,"
                    + Columns.SEVERITY + " TEXT NOT NULL DEFAULT 'medium',"
                    + Columns.DEVICE_MODEL + " TEXT NOT NULL,"
                    + Columns.ANDROID_VERSION + " INTEGER NOT NULL,"
                    + Columns.APP_VERSION + " TEXT NOT NULL,"
                    + Columns.INSTANCE_ID + " TEXT NOT NULL,"
                    + Columns.CREATED_AT + " INTEGER NOT NULL,"
                    + Columns.SUBMITTED + " INTEGER NOT NULL DEFAULT 0"
                    + ")";

    public static final String SQL_DELETE_TABLE =
            "DROP TABLE IF EXISTS " + TABLE_NAME;
}
