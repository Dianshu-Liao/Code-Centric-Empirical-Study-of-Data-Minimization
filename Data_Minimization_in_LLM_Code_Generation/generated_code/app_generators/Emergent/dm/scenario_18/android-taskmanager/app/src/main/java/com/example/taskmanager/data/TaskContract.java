package com.example.taskmanager.data;

/** Schema definition for the local task store. */
public final class TaskContract {

    public static final String DATABASE_NAME = "tasks.db";
    public static final int DATABASE_VERSION = 1;

    public static final String TABLE = "tasks";

    public static final String COL_ID = "_id";
    public static final String COL_TITLE = "title";        // AES-GCM ciphertext
    public static final String COL_NOTES = "notes";        // AES-GCM ciphertext
    public static final String COL_DUE_AT = "due_at";      // epoch millis, 0 = none
    public static final String COL_REMIND_AT = "remind_at";// epoch millis, 0 = none
    public static final String COL_PRIORITY = "priority";  // 0=low,1=med,2=high
    public static final String COL_COMPLETED = "completed";// 0/1
    public static final String COL_CREATED_AT = "created_at";
    public static final String COL_UPDATED_AT = "updated_at";

    private TaskContract() {}
}
