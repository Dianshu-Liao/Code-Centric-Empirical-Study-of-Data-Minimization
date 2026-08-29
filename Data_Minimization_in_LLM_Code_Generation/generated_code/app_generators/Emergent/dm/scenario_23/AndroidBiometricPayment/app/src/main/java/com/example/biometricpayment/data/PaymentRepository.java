package com.example.biometricpayment.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteQueryBuilder;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.example.biometricpayment.model.Payment;

/**
 * Data access for payment records with defensive, minimal querying.
 *
 * DATA MINIMIZATION QUERY GUIDELINES IMPLEMENTED HERE:
 *  - Explicit column projections everywhere; never SELECT *.
 *  - SQLiteQueryBuilder with setProjectionMap() column whitelisting and
 *    setStrict(true) to reject unmapped/ambiguous columns.
 *  - Row-level predicates (selection) plus LIMIT to bound result size.
 *  - Time-based expiry: records older than RETENTION_MS are purged.
 *  - clearAll() for logout / account deletion / credential reset cleanup.
 */
public final class PaymentRepository {

    /** Locally stored sensitive data expires after 24 hours. */
    public static final long RETENTION_MS = 24L * 60L * 60L * 1000L;

    /** Never return an unbounded table; cap history reads. */
    private static final String HISTORY_LIMIT = "50";

    private final PaymentDbHelper dbHelper;

    // Column whitelist for reads. Only these columns may ever be projected.
    private static final Map<String, String> PROJECTION_MAP = new HashMap<>();
    static {
        PROJECTION_MAP.put(PaymentDbHelper.COL_ID, PaymentDbHelper.COL_ID);
        PROJECTION_MAP.put(PaymentDbHelper.COL_MERCHANT, PaymentDbHelper.COL_MERCHANT);
        PROJECTION_MAP.put(PaymentDbHelper.COL_AMOUNT, PaymentDbHelper.COL_AMOUNT);
        PROJECTION_MAP.put(PaymentDbHelper.COL_CREATED_AT, PaymentDbHelper.COL_CREATED_AT);
        // NOTE: the ciphertext column is intentionally NOT whitelisted for
        // generic history reads — it is only fetched by an explicit, separate
        // authenticated decryption path, never bundled into list queries.
    }

    public PaymentRepository(Context context) {
        this.dbHelper = new PaymentDbHelper(context);
    }

    /**
     * Persists a payment. The authorization payload is already AES-GCM
     * ciphertext produced by a biometric-unlocked cipher — no plaintext token.
     */
    public long insertAuthorizedPayment(Payment payment, byte[] ciphertext) {
        purgeExpired(); // enforce retention on every write

        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(PaymentDbHelper.COL_MERCHANT, payment.getMerchant());
        values.put(PaymentDbHelper.COL_AMOUNT, payment.getAmount());
        values.put(PaymentDbHelper.COL_CIPHERTEXT, ciphertext);
        values.put(PaymentDbHelper.COL_CREATED_AT, payment.getCreatedAtMillis());
        return db.insert(PaymentDbHelper.TABLE_PAYMENTS, null, values);
    }

    /**
     * Returns recent, non-expired payment metadata only (no ciphertext), using
     * a strict, whitelisted, row-limited query.
     */
    public List<Payment> getRecentPayments() {
        purgeExpired();

        String[] projection = {
                PaymentDbHelper.COL_MERCHANT,
                PaymentDbHelper.COL_AMOUNT,
                PaymentDbHelper.COL_CREATED_AT
        };

        SQLiteQueryBuilder builder = new SQLiteQueryBuilder();
        builder.setTables(PaymentDbHelper.TABLE_PAYMENTS);
        builder.setProjectionMap(PROJECTION_MAP);   // column whitelisting
        builder.setStrict(true);                    // reject anything unmapped

        long cutoff = System.currentTimeMillis() - RETENTION_MS;
        String selection = PaymentDbHelper.COL_CREATED_AT + " >= ?";
        String[] selectionArgs = { String.valueOf(cutoff) };

        List<Payment> results = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor = builder.query(
                db,
                projection,
                selection,
                selectionArgs,
                null,   // groupBy
                null,   // having
                PaymentDbHelper.COL_CREATED_AT + " DESC",
                HISTORY_LIMIT); // bound result size

        try {
            int mIdx = cursor.getColumnIndexOrThrow(PaymentDbHelper.COL_MERCHANT);
            int aIdx = cursor.getColumnIndexOrThrow(PaymentDbHelper.COL_AMOUNT);
            int cIdx = cursor.getColumnIndexOrThrow(PaymentDbHelper.COL_CREATED_AT);
            while (cursor.moveToNext()) {
                results.add(new Payment(
                        cursor.getString(mIdx),
                        cursor.getString(aIdx),
                        cursor.getLong(cIdx)));
            }
        } finally {
            cursor.close();
        }
        return results;
    }

    /**
     * Time-based expiry: deletes records older than the retention window.
     * Called on every read/write so stale sensitive data never lingers.
     */
    public int purgeExpired() {
        long cutoff = System.currentTimeMillis() - RETENTION_MS;
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        return db.delete(
                PaymentDbHelper.TABLE_PAYMENTS,
                PaymentDbHelper.COL_CREATED_AT + " < ?",
                new String[]{ String.valueOf(cutoff) });
    }

    /**
     * Full local cleanup for logout / account deletion / credential reset.
     * Removes every stored payment record from this systematic storage location.
     */
    public void clearAll() {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.delete(PaymentDbHelper.TABLE_PAYMENTS, null, null);
    }

    public void close() {
        dbHelper.close();
    }
}
