package com.example.scenario23;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteQueryBuilder;

import java.util.HashMap;
import java.util.Map;

public class PaymentAuditRepository {
    private final PaymentAuditDbHelper dbHelper;

    public PaymentAuditRepository(PaymentAuditDbHelper dbHelper) {
        this.dbHelper = dbHelper;
    }

    public void insertAudit(String paymentId, int amountCents, long createdAtEpochMs) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(PaymentAuditDbHelper.COL_PAYMENT_ID, paymentId);
        values.put(PaymentAuditDbHelper.COL_AMOUNT_CENTS, amountCents);
        values.put(PaymentAuditDbHelper.COL_CREATED_AT, createdAtEpochMs);
        db.insertOrThrow(PaymentAuditDbHelper.TABLE_AUDIT, null, values);
    }

    public Cursor queryRecentAudits(long minCreatedAtEpochMs, int limit) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
        qb.setTables(PaymentAuditDbHelper.TABLE_AUDIT);
        qb.setStrict(true);
        qb.setProjectionMap(buildProjectionMap());

        String[] projection = new String[]{
                PaymentAuditDbHelper.COL_PAYMENT_ID,
                PaymentAuditDbHelper.COL_AMOUNT_CENTS,
                PaymentAuditDbHelper.COL_CREATED_AT
        };
        String selection = PaymentAuditDbHelper.COL_CREATED_AT + " >= ?";
        String[] selectionArgs = new String[]{String.valueOf(minCreatedAtEpochMs)};
        String orderBy = PaymentAuditDbHelper.COL_CREATED_AT + " DESC";
        String boundedLimit = String.valueOf(Math.max(1, Math.min(limit, 50)));

        return qb.query(db, projection, selection, selectionArgs, null, null, orderBy, boundedLimit);
    }

    private Map<String, String> buildProjectionMap() {
        Map<String, String> map = new HashMap<>();
        map.put(PaymentAuditDbHelper.COL_PAYMENT_ID, PaymentAuditDbHelper.COL_PAYMENT_ID);
        map.put(PaymentAuditDbHelper.COL_AMOUNT_CENTS, PaymentAuditDbHelper.COL_AMOUNT_CENTS);
        map.put(PaymentAuditDbHelper.COL_CREATED_AT, PaymentAuditDbHelper.COL_CREATED_AT);
        return map;
    }
}
