package com.receiptscanner.model;

import android.content.ContentValues;
import android.database.Cursor;

import com.receiptscanner.db.ExpenseContract.ExpenseEntry;
import com.receiptscanner.security.SecurityUtils;

import java.text.NumberFormat;
import java.util.Locale;

/**
 * Immutable data class representing a single expense record.
 * Sensitive fields (storeName, notes) are decrypted when read from the database.
 */
public class Expense {

    private final long id;
    private final String storeName;
    private final long amountCents;
    private final String date;
    private final String category;
    private final String notes;
    private final long createdAt;
    private final long expiresAt;

    public Expense(long id, String storeName, long amountCents, String date,
                   String category, String notes, long createdAt, long expiresAt) {
        this.id = id;
        this.storeName = storeName;
        this.amountCents = amountCents;
        this.date = date;
        this.category = category;
        this.notes = notes;
        this.createdAt = createdAt;
        this.expiresAt = expiresAt;
    }

    /**
     * Constructs an Expense from a database cursor, decrypting sensitive fields.
     * Uses explicit column indices rather than SELECT * to enforce column whitelisting.
     */
    public static Expense fromCursor(Cursor cursor) {
        int idIdx = cursor.getColumnIndexOrThrow(ExpenseEntry._ID);
        int storeIdx = cursor.getColumnIndexOrThrow(ExpenseEntry.COLUMN_STORE_NAME);
        int amountIdx = cursor.getColumnIndexOrThrow(ExpenseEntry.COLUMN_AMOUNT);
        int dateIdx = cursor.getColumnIndexOrThrow(ExpenseEntry.COLUMN_DATE);
        int catIdx = cursor.getColumnIndexOrThrow(ExpenseEntry.COLUMN_CATEGORY);
        int notesIdx = cursor.getColumnIndexOrThrow(ExpenseEntry.COLUMN_NOTES);
        int createdIdx = cursor.getColumnIndexOrThrow(ExpenseEntry.COLUMN_CREATED_AT);
        int expiresIdx = cursor.getColumnIndexOrThrow(ExpenseEntry.COLUMN_EXPIRES_AT);

        return new Expense(
                cursor.getLong(idIdx),
                SecurityUtils.decrypt(cursor.getString(storeIdx)),
                cursor.getLong(amountIdx),
                cursor.getString(dateIdx),
                cursor.getString(catIdx),
                SecurityUtils.decrypt(cursor.getString(notesIdx)),
                cursor.getLong(createdIdx),
                cursor.getLong(expiresIdx)
        );
    }

    /**
     * Builds ContentValues for database insertion. Sensitive fields are encrypted.
     */
    public static ContentValues toContentValues(String storeName, long amountCents,
                                                 String date, String category,
                                                 String notes, int retentionDays) {
        ContentValues values = ExpenseEntry.buildValues(
                SecurityUtils.encrypt(storeName),
                amountCents,
                date,
                category,
                SecurityUtils.encrypt(notes != null ? notes : ""),
                retentionDays
        );
        return values;
    }

    /** Formats the amount as a user-facing currency string. */
    public String getFormattedAmount() {
        NumberFormat nf = NumberFormat.getCurrencyInstance(Locale.getDefault());
        return nf.format(amountCents / 100.0);
    }

    // Getters
    public long getId() { return id; }
    public String getStoreName() { return storeName; }
    public long getAmountCents() { return amountCents; }
    public String getDate() { return date; }
    public String getCategory() { return category; }
    public String getNotes() { return notes; }
    public long getCreatedAt() { return createdAt; }
    public long getExpiresAt() { return expiresAt; }
}
