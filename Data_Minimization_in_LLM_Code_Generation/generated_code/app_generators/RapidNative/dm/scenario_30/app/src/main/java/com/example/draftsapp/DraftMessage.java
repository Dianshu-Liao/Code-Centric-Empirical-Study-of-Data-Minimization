package com.example.draftsapp;

import android.content.ContentValues;
import android.database.Cursor;
import android.provider.BaseColumns;

import java.util.Objects;
import java.util.UUID;

/**
 * Minimal data class representing a draft message.
 *
 * No PII beyond what the user explicitly types is stored.
 * The id is a random UUID — never a hardware identifier.
 */
public final class DraftMessage {

    /** Provider contract constants. */
    public static final class Contract implements BaseColumns {

        public static final String TABLE_NAME = "drafts";

        // ---- column names (explicit whitelist) -----------------------
        public static final String COLUMN_ID          = _ID;
        public static final String COLUMN_RECIPIENT   = "recipient";
        public static final String COLUMN_SUBJECT     = "subject";
        public static final String COLUMN_BODY        = "body";
        public static final String COLUMN_CREATED_AT  = "created_at";
        public static final String COLUMN_EXPIRES_AT  = "expires_at";

        // ---- default projection — minimal metadata only --------------
        public static final String[] DEFAULT_PROJECTION = {
            COLUMN_ID,
            COLUMN_RECIPIENT,
            COLUMN_SUBJECT,
            COLUMN_CREATED_AT,
            COLUMN_EXPIRES_AT
        };

        // ---- full projection (used only on explicit user open) -------
        public static final String[] FULL_PROJECTION = {
            COLUMN_ID,
            COLUMN_RECIPIENT,
            COLUMN_SUBJECT,
            COLUMN_BODY,
            COLUMN_CREATED_AT,
            COLUMN_EXPIRES_AT
        };

        private Contract() {}
    }

    // ---- fields ------------------------------------------------------
    public final String id;
    public final String recipient;
    public final String subject;
    public final String body;
    public final long   createdAt;   // epoch millis
    public final long   expiresAt;   // epoch millis

    public DraftMessage(String id,
                        String recipient,
                        String subject,
                        String body,
                        long   createdAt,
                        long   expiresAt) {
        this.id         = id;
        this.recipient  = recipient;
        this.subject    = subject;
        this.body       = body;
        this.createdAt  = createdAt;
        this.expiresAt  = expiresAt;
    }

    // ---- factory -----------------------------------------------------

    public static DraftMessage createNew(String recipient,
                                         String subject,
                                         String body,
                                         long   ttlMillis) {
        long now = System.currentTimeMillis();
        return new DraftMessage(
            UUID.randomUUID().toString(),
            recipient,
            subject,
            body,
            now,
            now + ttlMillis
        );
    }

    // ---- content-values / cursor helpers -----------------------------

    public ContentValues toContentValues() {
        ContentValues cv = new ContentValues();
        cv.put(Contract.COLUMN_ID,          id);
        cv.put(Contract.COLUMN_RECIPIENT,   recipient);
        cv.put(Contract.COLUMN_SUBJECT,     subject);
        cv.put(Contract.COLUMN_BODY,        body);
        cv.put(Contract.COLUMN_CREATED_AT,  createdAt);
        cv.put(Contract.COLUMN_EXPIRES_AT,  expiresAt);
        return cv;
    }

    public static DraftMessage fromCursor(Cursor c) {
        return new DraftMessage(
            c.getString(c.getColumnIndexOrThrow(Contract.COLUMN_ID)),
            c.getString(c.getColumnIndexOrThrow(Contract.COLUMN_RECIPIENT)),
            c.getString(c.getColumnIndexOrThrow(Contract.COLUMN_SUBJECT)),
            c.getString(c.getColumnIndexOrThrow(Contract.COLUMN_BODY)),
            c.getLong  (c.getColumnIndexOrThrow(Contract.COLUMN_CREATED_AT)),
            c.getLong  (c.getColumnIndexOrThrow(Contract.COLUMN_EXPIRES_AT))
        );
    }

    @Override public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof DraftMessage)) return false;
        DraftMessage that = (DraftMessage) o;
        return id.equals(that.id);
    }

    @Override public int hashCode() {
        return Objects.hashCode(id);
    }
}
