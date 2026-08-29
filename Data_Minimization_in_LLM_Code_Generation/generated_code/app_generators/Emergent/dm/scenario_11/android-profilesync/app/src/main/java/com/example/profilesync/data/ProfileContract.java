package com.example.profilesync.data;

/**
 * Schema definition for the local profile store.
 *
 * Data-minimization: the profile itself is stored as a single AES-GCM ciphertext blob
 * ({@code payload}) alongside only the metadata required for decryption ({@code iv}),
 * time-based expiry ({@code expires_at}) and sync bookkeeping. No PII is stored in plaintext.
 */
public final class ProfileContract {

    private ProfileContract() {
    }

    public static final class Profile {
        public static final String TABLE = "profile";

        public static final String COL_ID = "_id";
        public static final String COL_IV = "iv";                 // BLOB: per-record GCM IV
        public static final String COL_PAYLOAD = "payload";       // BLOB: AES-GCM ciphertext
        public static final String COL_UPDATED_AT = "updated_at"; // INTEGER: epoch millis
        public static final String COL_EXPIRES_AT = "expires_at"; // INTEGER: epoch millis (TTL)
        public static final String COL_SYNCED = "synced";         // INTEGER: 0/1

        /** There is exactly one profile row for the local user. */
        public static final String SINGLE_ROW_ID = "1";

        private Profile() {
        }
    }
}
