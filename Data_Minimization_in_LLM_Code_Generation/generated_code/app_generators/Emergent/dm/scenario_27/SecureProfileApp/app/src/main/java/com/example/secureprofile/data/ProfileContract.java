package com.example.secureprofile.data;

import android.provider.BaseColumns;

/**
 * Schema for the local profile store. Columns are explicitly named so queries
 * can whitelist exactly the fields they need (never SELECT *).
 */
public final class ProfileContract {

    private ProfileContract() {
    }

    public static final class Profile implements BaseColumns {
        public static final String TABLE = "profile";

        public static final String COL_USER_ID = "user_id";
        public static final String COL_DISPLAY_NAME = "display_name";
        // Email is PII -> stored as AES-GCM ciphertext + its IV, never plaintext.
        public static final String COL_EMAIL_ENC = "email_enc";
        public static final String COL_EMAIL_IV = "email_iv";
        public static final String COL_UPDATED_AT = "updated_at";
        public static final String COL_EXPIRES_AT = "expires_at";

        private Profile() {
        }
    }
}
