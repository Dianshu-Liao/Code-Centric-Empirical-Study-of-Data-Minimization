package com.example.diary.data;

import android.provider.BaseColumns;

/**
 * Schema contract for the local diary database.
 *
 * Only the columns strictly required by the diary feature are defined. Diary text
 * is stored exclusively as ciphertext ({@link #COLUMN_CIPHERTEXT}) alongside its
 * per-record IV ({@link #COLUMN_IV}); plaintext is never a column.
 */
public final class DiaryContract {

    private DiaryContract() {
    }

    public static final class Entry implements BaseColumns {
        public static final String TABLE_NAME = "diary_entries";

        public static final String COLUMN_CIPHERTEXT = "ciphertext"; // Base64, AES-GCM
        public static final String COLUMN_IV = "iv";                 // Base64 GCM nonce
        public static final String COLUMN_MOOD = "mood";             // non-PII token
        public static final String COLUMN_CREATED_AT = "created_at"; // epoch millis
        public static final String COLUMN_UPDATED_AT = "updated_at"; // epoch millis

        /**
         * Explicit projection used for list/read operations. We never select "*" so
         * that only the columns required by the current feature are retrieved.
         */
        public static final String[] PROJECTION = new String[]{
                _ID,
                COLUMN_CIPHERTEXT,
                COLUMN_IV,
                COLUMN_MOOD,
                COLUMN_CREATED_AT,
                COLUMN_UPDATED_AT
        };
    }
}
