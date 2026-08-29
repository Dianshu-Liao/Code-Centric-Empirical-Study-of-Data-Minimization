package com.example.drafts.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.example.drafts.model.Draft;

import java.util.ArrayList;
import java.util.List;

public final class DraftRepository {
    // Retention policy: drafts expire after 7 days.
    public static final long DRAFT_TTL_MS = 7L * 24L * 60L * 60L * 1000L;

    private final DraftsDbHelper dbHelper;
    private final CryptoManager crypto;

    public DraftRepository(Context context) {
        this.dbHelper = new DraftsDbHelper(context.getApplicationContext());
        this.crypto = new CryptoManager();
    }

    public void cleanupExpired() {
        long now = System.currentTimeMillis();
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.delete(
                DbContract.Drafts.TABLE,
                DbContract.Drafts.COL_EXPIRES_AT + " <= ?",
                new String[]{String.valueOf(now)}
        );
    }

    public long saveDraft(String message) throws Exception {
        long now = System.currentTimeMillis();
        long expires = now + DRAFT_TTL_MS;

        CryptoManager.EncryptedPayload payload = crypto.encryptToBytes(message);

        // Store as base64-ish via BLOB columns? We keep schema minimal; use BLOB in ContentValues.
        // Data minimization: only store encrypted message + timestamps.
        ContentValues cv = new ContentValues();
        cv.put(DbContract.Drafts.COL_MESSAGE, encode(payload.iv, payload.ciphertext));
        cv.put(DbContract.Drafts.COL_CREATED_AT, now);
        cv.put(DbContract.Drafts.COL_EXPIRES_AT, expires);

        SQLiteDatabase db = dbHelper.getWritableDatabase();
        return db.insertOrThrow(DbContract.Drafts.TABLE, null, cv);
    }

    public List<Draft> listDrafts(int limit) throws Exception {
        cleanupExpired();

        SQLiteDatabase db = dbHelper.getReadableDatabase();

        // Data minimization: explicit projection + bounded result size.
        String[] projection = new String[]{
                DbContract.Drafts._ID,
                DbContract.Drafts.COL_MESSAGE,
                DbContract.Drafts.COL_CREATED_AT,
                DbContract.Drafts.COL_EXPIRES_AT
        };

        Cursor c = db.query(
                DbContract.Drafts.TABLE,
                projection,
                null,
                null,
                null,
                null,
                DbContract.Drafts.COL_CREATED_AT + " DESC",
                String.valueOf(Math.max(1, Math.min(limit, 200)))
        );

        List<Draft> out = new ArrayList<>();
        try {
            int idxId = c.getColumnIndexOrThrow(DbContract.Drafts._ID);
            int idxMsg = c.getColumnIndexOrThrow(DbContract.Drafts.COL_MESSAGE);
            int idxCreated = c.getColumnIndexOrThrow(DbContract.Drafts.COL_CREATED_AT);
            int idxExpires = c.getColumnIndexOrThrow(DbContract.Drafts.COL_EXPIRES_AT);

            while (c.moveToNext()) {
                long id = c.getLong(idxId);
                String packed = c.getString(idxMsg);
                long created = c.getLong(idxCreated);
                long expires = c.getLong(idxExpires);

                Decoded decoded = decode(packed);
                String plaintext = crypto.decryptToString(decoded.iv, decoded.ciphertext);

                out.add(new Draft(id, plaintext, created, expires));
            }
        } finally {
            c.close();
        }
        return out;
    }

    public void deleteDraft(long id) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.delete(
                DbContract.Drafts.TABLE,
                DbContract.Drafts._ID + " = ?",
                new String[]{String.valueOf(id)}
        );
    }

    public void markSentAndDelete(long id) {
        // Data minimization: no "sent" history retained; delete immediately.
        deleteDraft(id);
    }

    // Simple packing to keep schema minimal (single TEXT column for encrypted payload).
    // Format: ivHex:cipherHex
    private static String encode(byte[] iv, byte[] ciphertext) {
        return toHex(iv) + ":" + toHex(ciphertext);
    }

    private static final class Decoded {
        final byte[] iv;
        final byte[] ciphertext;

        Decoded(byte[] iv, byte[] ciphertext) {
            this.iv = iv;
            this.ciphertext = ciphertext;
        }
    }

    private static Decoded decode(String packed) {
        int sep = packed.indexOf(':');
        if (sep <= 0) throw new IllegalArgumentException("Bad payload");
        String ivHex = packed.substring(0, sep);
        String ctHex = packed.substring(sep + 1);
        return new Decoded(fromHex(ivHex), fromHex(ctHex));
    }

    private static String toHex(byte[] bytes) {
        char[] hexArray = "0123456789abcdef".toCharArray();
        char[] hexChars = new char[bytes.length * 2];
        for (int j = 0; j < bytes.length; j++) {
            int v = bytes[j] & 0xFF;
            hexChars[j * 2] = hexArray[v >>> 4];
            hexChars[j * 2 + 1] = hexArray[v & 0x0F];
        }
        return new String(hexChars);
    }

    private static byte[] fromHex(String s) {
        int len = s.length();
        if ((len & 1) != 0) throw new IllegalArgumentException("Bad hex");
        byte[] data = new byte[len / 2];
        for (int i = 0; i < len; i += 2) {
            data[i / 2] = (byte) ((Character.digit(s.charAt(i), 16) << 4)
                    + Character.digit(s.charAt(i + 1), 16));
        }
        return data;
    }
}
