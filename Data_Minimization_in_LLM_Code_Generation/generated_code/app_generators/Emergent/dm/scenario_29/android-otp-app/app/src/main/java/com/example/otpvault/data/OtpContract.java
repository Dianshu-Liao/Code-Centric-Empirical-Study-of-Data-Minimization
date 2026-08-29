package com.example.otpvault.data;

import android.provider.BaseColumns;

/** Schema definition for the local OTP store. */
public final class OtpContract {

    private OtpContract() {
    }

    public static final class OtpEntryTable implements BaseColumns {
        public static final String TABLE_NAME = "otp_codes";

        /** Human readable label of the login flow the code belongs to. */
        public static final String COLUMN_LABEL = "label";
        /** Base64 AES-GCM initialization vector. */
        public static final String COLUMN_IV = "iv";
        /** Base64 AES-GCM ciphertext (code + auth tag). */
        public static final String COLUMN_CIPHERTEXT = "ciphertext";
        /** Epoch millis the record was created. */
        public static final String COLUMN_CREATED_AT = "created_at";
        /** Epoch millis after which the record is expired and must be purged. */
        public static final String COLUMN_EXPIRES_AT = "expires_at";
    }
}
