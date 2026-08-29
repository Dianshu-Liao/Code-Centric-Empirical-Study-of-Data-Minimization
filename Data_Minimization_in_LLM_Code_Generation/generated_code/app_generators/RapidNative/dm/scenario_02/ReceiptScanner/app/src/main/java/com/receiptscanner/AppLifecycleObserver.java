package com.receiptscanner;

import androidx.annotation.NonNull;
import androidx.lifecycle.DefaultLifecycleObserver;
import androidx.lifecycle.LifecycleOwner;

import com.receiptscanner.db.ExpenseDatabaseHelper;

/**
 * Lifecycle observer enforcing the data retention policy.
 * On every app foreground event, expired records are purged.
 */
public class AppLifecycleObserver implements DefaultLifecycleObserver {

    private final ExpenseDatabaseHelper dbHelper;

    public AppLifecycleObserver(ExpenseDatabaseHelper dbHelper) {
        this.dbHelper = dbHelper;
    }

    @Override
    public void onStart(@NonNull LifecycleOwner owner) {
        dbHelper.purgeExpiredRecords();
    }
}
