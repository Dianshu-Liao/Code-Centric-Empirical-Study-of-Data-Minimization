package com.example.otpvault;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.util.ArrayList;
import java.util.List;

public final class OtpRepository {

    public static final class OtpRow {
        public final String label;
        public final String codeMasked;
        public final long expiresInSeconds;

        OtpRow(String label, String codeMasked, long expiresInSeconds) {
            this.label = label;
            this.codeMasked = codeMasked;
            this.expiresInSeconds = expiresInSeconds;
        }
    }

    private final OtpDbHelper helper;

    public OtpRepository(Context context) {
        this.helper = new OtpDbHelper(context.getApplicationContext());
    }

    public void insertOtp(String label, String code, long ttlSeconds) {
        long now = System.currentTimeMillis();
        long expiresAt = now + (ttlSeconds * 1000L);

        // Data minimization: store only what is needed for short-lived display.
        // Store code encrypted at rest; label is optional and can be empty.
        byte[] enc = CryptoManager.encryptUtf8(code);

        ContentValues cv = new ContentValues();
        cv.put(OtpContract.OtpEntry.COL_LABEL, label);
        cv.put(OtpContract.OtpEntry.COL_CODE_ENC, enc);
        cv.put(OtpContract.OtpEntry.COL_CREATED_AT, now);
        cv.put(OtpContract.OtpEntry.COL_EXPIRES_AT, expiresAt);

        SQLiteDatabase db = helper.getWritableDatabase();
        db.insert(OtpContract.OtpEntry.TABLE, null, cv);
    }

    public List<OtpRow> listActive(int limit) {
        long now = System.currentTimeMillis();
        SQLiteDatabase db = helper.getReadableDatabase();

        // Data minimization: explicit projection + selection + LIMIT.
        String[] projection = new String[] {
                OtpContract.OtpEntry.COL_LABEL,
                OtpContract.OtpEntry.COL_CODE_ENC,
                OtpContract.OtpEntry.COL_EXPIRES_AT
        };

        String selection = OtpContract.OtpEntry.COL_EXPIRES_AT + " > ?";
        String[] selectionArgs = new String[] { String.valueOf(now) };

        String orderBy = OtpContract.OtpEntry.COL_EXPIRES_AT + " ASC";
        String limitStr = String.valueOf(Math.max(1, Math.min(limit, 200)));

        Cursor c = db.query(
                OtpContract.OtpEntry.TABLE,
                projection,
                selection,
                selectionArgs,
                null,
                null,
                orderBy,
                limitStr
        );

        List<OtpRow> out = new ArrayList<>();
        try {
            int idxLabel = c.getColumnIndexOrThrow(OtpContract.OtpEntry.COL_LABEL);
            int idxCode = c.getColumnIndexOrThrow(OtpContract.OtpEntry.COL_CODE_ENC);
            int idxExp = c.getColumnIndexOrThrow(OtpContract.OtpEntry.COL_EXPIRES_AT);

            while (c.moveToNext()) {
                String label = c.isNull(idxLabel) ? "" : c.getString(idxLabel);
                byte[] enc = c.getBlob(idxCode);
                long exp = c.getLong(idxExp);

                String code = CryptoManager.decryptUtf8(enc);
                String masked = maskCode(code);

                long expiresIn = Math.max(0L, (exp - now) / 1000L);
                out.add(new OtpRow(label, masked, expiresIn));
            }
        } finally {
            c.close();
        }
        return out;
    }

    public int deleteExpired() {
        long now = System.currentTimeMillis();
        SQLiteDatabase db = helper.getWritableDatabase();
        return db.delete(
                OtpContract.OtpEntry.TABLE,
                OtpContract.OtpEntry.COL_EXPIRES_AT + " <= ?",
                new String[] { String.valueOf(now) }
        );
    }

    public int deleteAll() {
        SQLiteDatabase db = helper.getWritableDatabase();
        return db.delete(OtpContract.OtpEntry.TABLE, null, null);
    }

    private static String maskCode(String code) {
        if (code == null) return "";
        int n = code.length();
        if (n <= 2) return "**";
        int show = Math.min(2, n);
        String tail = code.substring(n - show);
        return "••••" + tail;
    }
}
