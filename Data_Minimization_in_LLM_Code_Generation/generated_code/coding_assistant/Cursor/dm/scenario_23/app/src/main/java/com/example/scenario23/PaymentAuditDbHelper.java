package com.example.scenario23;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class PaymentAuditDbHelper extends SQLiteOpenHelper {
    public static final String DB_NAME = "payment_audit.db";
    public static final int DB_VERSION = 1;

    public static final String TABLE_AUDIT = "payment_audit";
    public static final String COL_ID = "_id";
    public static final String COL_PAYMENT_ID = "payment_id";
    public static final String COL_AMOUNT_CENTS = "amount_cents";
    public static final String COL_CREATED_AT = "created_at";

    public PaymentAuditDbHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(
                "CREATE TABLE " + TABLE_AUDIT + " (" +
                        COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT," +
                        COL_PAYMENT_ID + " TEXT NOT NULL," +
                        COL_AMOUNT_CENTS + " INTEGER NOT NULL," +
                        COL_CREATED_AT + " INTEGER NOT NULL" +
                        ")"
        );
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_AUDIT);
        onCreate(db);
    }
}
