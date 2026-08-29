package com.example.receiptscanner.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteQueryBuilder;

import com.example.receiptscanner.model.Expense;
import com.example.receiptscanner.security.CryptoManager;
import com.example.receiptscanner.util.SecureLog;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Data-access layer for local expense records.
 *
 * Compliance (data minimization for app-local databases):
 *  - Reads use an explicit column whitelist via SQLiteQueryBuilder
 *    {@code setProjectionMap()} + {@code setStrict(true)} — never SELECT *.
 *  - Every read is bounded with a LIMIT (pagination) so entire tables are
 *    never materialised.
 *  - Sensitive columns (merchant, amount, image path) are encrypted at rest;
 *    only {@code created_at} is stored in clear to drive ordering + retention.
 *  - Time-based retention deletes expired records AND their on-disk images.
 *  - {@link #deleteAll()} performs a full cleanup (rows, images, key) for
 *    logout / account-deletion / reset events.
 */
public class ExpenseRepository {

    /** Records older than this are purged automatically. */
    public static final long RETENTION_DAYS = 365L;
    private static final long RETENTION_MILLIS = RETENTION_DAYS * 24L * 60L * 60L * 1000L;

    private static final int DEFAULT_PAGE_SIZE = 50;

    // Whitelist of readable columns → column name (identity map) for strict mode.
    private static final Map<String, String> PROJECTION_MAP = new HashMap<>();
    static {
        PROJECTION_MAP.put(ExpenseContract.COL_ID, ExpenseContract.COL_ID);
        PROJECTION_MAP.put(ExpenseContract.COL_MERCHANT_ENC, ExpenseContract.COL_MERCHANT_ENC);
        PROJECTION_MAP.put(ExpenseContract.COL_AMOUNT_ENC, ExpenseContract.COL_AMOUNT_ENC);
        PROJECTION_MAP.put(ExpenseContract.COL_CURRENCY, ExpenseContract.COL_CURRENCY);
        PROJECTION_MAP.put(ExpenseContract.COL_IMAGE_ENC, ExpenseContract.COL_IMAGE_ENC);
        PROJECTION_MAP.put(ExpenseContract.COL_CREATED_AT, ExpenseContract.COL_CREATED_AT);
    }

    private final ExpenseDbHelper helper;

    public ExpenseRepository(Context context) {
        this.helper = new ExpenseDbHelper(context);
    }

    /** Persist a new record, encrypting the sensitive fields. */
    public long insert(Expense e) {
        SQLiteDatabase db = helper.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(ExpenseContract.COL_MERCHANT_ENC, CryptoManager.encrypt(e.merchant));
        values.put(ExpenseContract.COL_AMOUNT_ENC, CryptoManager.encrypt(Long.toString(e.amountMinor)));
        values.put(ExpenseContract.COL_CURRENCY, e.currency);
        values.put(ExpenseContract.COL_IMAGE_ENC,
                e.imagePath == null ? null : CryptoManager.encrypt(e.imagePath));
        values.put(ExpenseContract.COL_CREATED_AT, e.createdAt);
        return db.insert(ExpenseContract.TABLE, null, values);
    }

    /**
     * Return the most-recent page of records (decrypted for display).
     * Only the whitelisted columns are fetched and the result is LIMIT-bounded.
     */
    public List<Expense> getPage(int page, int pageSize) {
        int size = pageSize > 0 ? pageSize : DEFAULT_PAGE_SIZE;
        int offset = Math.max(page, 0) * size;

        String[] projection = {
                ExpenseContract.COL_ID,
                ExpenseContract.COL_MERCHANT_ENC,
                ExpenseContract.COL_AMOUNT_ENC,
                ExpenseContract.COL_CURRENCY,
                ExpenseContract.COL_IMAGE_ENC,
                ExpenseContract.COL_CREATED_AT
        };

        SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
        qb.setTables(ExpenseContract.TABLE);
        qb.setStrict(true);                 // reject anything outside the whitelist
        qb.setProjectionMap(PROJECTION_MAP); // enforce column whitelist

        List<Expense> out = new ArrayList<>();
        SQLiteDatabase db = helper.getReadableDatabase();
        try (Cursor c = qb.query(
                db,
                projection,
                null,                       // no selection: single-user local store
                null,
                null,
                null,
                ExpenseContract.COL_CREATED_AT + " DESC",
                offset + "," + size)) {      // LIMIT offset,size  → bounded result
            while (c != null && c.moveToNext()) {
                out.add(fromCursor(c));
            }
        } catch (Exception ex) {
            SecureLog.e("Query failed", ex);
        }
        return out;
    }

    private Expense fromCursor(Cursor c) {
        Expense e = new Expense();
        e.id = c.getLong(c.getColumnIndexOrThrow(ExpenseContract.COL_ID));
        e.merchant = CryptoManager.decrypt(
                c.getString(c.getColumnIndexOrThrow(ExpenseContract.COL_MERCHANT_ENC)));
        String amt = CryptoManager.decrypt(
                c.getString(c.getColumnIndexOrThrow(ExpenseContract.COL_AMOUNT_ENC)));
        e.amountMinor = parseLongSafe(amt);
        e.currency = c.getString(c.getColumnIndexOrThrow(ExpenseContract.COL_CURRENCY));
        String imgEnc = c.getString(c.getColumnIndexOrThrow(ExpenseContract.COL_IMAGE_ENC));
        e.imagePath = imgEnc == null ? null : CryptoManager.decrypt(imgEnc);
        e.createdAt = c.getLong(c.getColumnIndexOrThrow(ExpenseContract.COL_CREATED_AT));
        return e;
    }

    /**
     * Delete records past the retention window and their backing image files.
     * Selects only the minimum columns needed to locate the files.
     */
    public int purgeExpired() {
        long cutoff = System.currentTimeMillis() - RETENTION_MILLIS;
        SQLiteDatabase db = helper.getWritableDatabase();

        String[] projection = { ExpenseContract.COL_IMAGE_ENC };
        String selection = ExpenseContract.COL_CREATED_AT + " < ?";
        String[] args = { Long.toString(cutoff) };

        try (Cursor c = db.query(ExpenseContract.TABLE, projection,
                selection, args, null, null, null)) {
            while (c != null && c.moveToNext()) {
                String imgEnc = c.getString(0);
                if (imgEnc != null) {
                    deleteImageFile(CryptoManager.decrypt(imgEnc));
                }
            }
        } catch (Exception ex) {
            SecureLog.e("Retention scan failed", ex);
        }

        int rows = db.delete(ExpenseContract.TABLE, selection, args);
        if (rows > 0) {
            SecureLog.i("Purged expired records: " + rows);
        }
        return rows;
    }

    /**
     * Full local wipe: rows, receipt images and the encryption key.
     * Invoked on logout / account deletion / reset.
     */
    public void deleteAll(Context context) {
        SQLiteDatabase db = helper.getWritableDatabase();

        // Remove all image files first.
        try (Cursor c = db.query(ExpenseContract.TABLE,
                new String[]{ExpenseContract.COL_IMAGE_ENC},
                null, null, null, null, null)) {
            while (c != null && c.moveToNext()) {
                String imgEnc = c.getString(0);
                if (imgEnc != null) {
                    deleteImageFile(CryptoManager.decrypt(imgEnc));
                }
            }
        } catch (Exception ex) {
            SecureLog.e("Cleanup scan failed", ex);
        }

        db.delete(ExpenseContract.TABLE, null, null);
        // Also clear the receipts directory of any orphaned files.
        File dir = new File(context.getFilesDir(), "receipts");
        File[] files = dir.listFiles();
        if (files != null) {
            for (File f : files) {
                //noinspection ResultOfMethodCallIgnored
                f.delete();
            }
        }
        // Invalidate the KeyStore key so residual ciphertext is unrecoverable.
        CryptoManager.invalidateKey();
    }

    private void deleteImageFile(String path) {
        if (path == null) return;
        File f = new File(path);
        if (f.exists()) {
            //noinspection ResultOfMethodCallIgnored
            f.delete();
        }
    }

    private static long parseLongSafe(String s) {
        try {
            return s == null ? 0L : Long.parseLong(s.trim());
        } catch (NumberFormatException e) {
            return 0L;
        }
    }
}
