package com.example.draftmessages.data;

import android.provider.BaseColumns;

/**
 * Schema definition for the local drafts database.
 * Columns are explicitly named so queries can request a minimal projection
 * instead of relying on "SELECT *".
 */
public final class DraftContract {

    private DraftContract() {
    }

    public static final class DraftEntry implements BaseColumns {
        public static final String TABLE_NAME = "drafts";
        /** Encrypted draft body (AES-GCM ciphertext), stored as BLOB. */
        public static final String COLUMN_CONTENT = "content_cipher";
        public static final String COLUMN_CREATED_AT = "created_at";
        public static final String COLUMN_UPDATED_AT = "updated_at";

        private DraftEntry() {
        }
    }
}
