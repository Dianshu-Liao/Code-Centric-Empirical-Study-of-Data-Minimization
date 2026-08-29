package com.example.receiptscanner.model;

/**
 * In-memory expense record.
 *
 * Fields are held decrypted ONLY for display during an authenticated session.
 * At rest (SQLite) the sensitive fields are individually encrypted — see
 * {@link com.example.receiptscanner.data.ExpenseRepository}.
 */
public class Expense {

    public long id = -1L;
    /** Merchant / vendor name (sensitive → encrypted at rest). */
    public String merchant;
    /** Amount in minor units (e.g. cents) (sensitive → encrypted at rest). */
    public long amountMinor;
    /** ISO currency code, e.g. "USD". */
    public String currency = "USD";
    /** Absolute path to the app-internal receipt image (sensitive → encrypted at rest). */
    public String imagePath;
    /** Creation time in epoch millis. Kept in clear only to drive ordering + retention. */
    public long createdAt;

    public Expense() { }

    public Expense(String merchant, long amountMinor, String currency,
                   String imagePath, long createdAt) {
        this.merchant = merchant;
        this.amountMinor = amountMinor;
        this.currency = currency;
        this.imagePath = imagePath;
        this.createdAt = createdAt;
    }
}
