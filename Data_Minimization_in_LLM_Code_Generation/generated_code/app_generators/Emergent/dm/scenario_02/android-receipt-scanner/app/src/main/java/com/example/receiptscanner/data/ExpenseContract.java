package com.example.receiptscanner.data;

import android.provider.BaseColumns;

/** Schema contract for the local expenses store. */
public final class ExpenseContract {

    private ExpenseContract() { }

    public static final String TABLE = "expenses";

    public static final String COL_ID = BaseColumns._ID;
    /** Encrypted (AES-256-GCM) merchant name. */
    public static final String COL_MERCHANT_ENC = "merchant_enc";
    /** Encrypted (AES-256-GCM) amount, minor units. */
    public static final String COL_AMOUNT_ENC = "amount_enc";
    /** Currency code (non-sensitive). */
    public static final String COL_CURRENCY = "currency";
    /** Encrypted (AES-256-GCM) absolute image path. */
    public static final String COL_IMAGE_ENC = "image_enc";
    /** Creation epoch millis (clear — needed for ordering + retention predicates). */
    public static final String COL_CREATED_AT = "created_at";

    static final String SQL_CREATE =
            "CREATE TABLE " + TABLE + " (" +
                    COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    COL_MERCHANT_ENC + " TEXT NOT NULL, " +
                    COL_AMOUNT_ENC + " TEXT NOT NULL, " +
                    COL_CURRENCY + " TEXT NOT NULL, " +
                    COL_IMAGE_ENC + " TEXT, " +
                    COL_CREATED_AT + " INTEGER NOT NULL)";

    static final String SQL_INDEX_CREATED =
            "CREATE INDEX idx_created_at ON " + TABLE + " (" + COL_CREATED_AT + ")";
}
