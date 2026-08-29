package com.example.otpvault;

import android.provider.BaseColumns;

public final class OtpContract {
    private OtpContract() {}

    public static final class OtpEntry implements BaseColumns {
        private OtpEntry() {}

        public static final String TABLE = "otp";

        public static final String COL_LABEL = "label";
        public static final String COL_CODE_ENC = "code_enc";
        public static final String COL_CREATED_AT = "created_at";
        public static final String COL_EXPIRES_AT = "expires_at";
    }
}
