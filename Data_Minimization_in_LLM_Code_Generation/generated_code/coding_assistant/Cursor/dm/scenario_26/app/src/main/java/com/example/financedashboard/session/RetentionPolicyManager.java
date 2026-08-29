package com.example.financedashboard.session;

import android.content.ContentResolver;
import android.content.Context;

import com.example.financedashboard.data.FinanceContract;

import java.io.File;

public class RetentionPolicyManager {

    private static final long ACCOUNT_RETENTION_MS = 90L * 24 * 60 * 60 * 1000;

    private final Context context;

    public RetentionPolicyManager(Context context) {
        this.context = context.getApplicationContext();
    }

    public void cleanupExpiredData() {
        cleanupExpiredAccounts();
        cleanupReconstructibleFiles();
    }

    public void wipeAllOnLogout() {
        ContentResolver resolver = context.getContentResolver();
        resolver.delete(FinanceContract.Accounts.CONTENT_URI, null, null);
        cleanupReconstructibleFiles();
    }

    private void cleanupExpiredAccounts() {
        long threshold = System.currentTimeMillis() - ACCOUNT_RETENTION_MS;
        String where = FinanceContract.Accounts.COLUMN_UPDATED_AT_MS + " < ?";
        String[] args = new String[]{String.valueOf(threshold)};
        context.getContentResolver().delete(FinanceContract.Accounts.CONTENT_URI, where, args);
    }

    private void cleanupReconstructibleFiles() {
        deleteChildren(context.getCacheDir());
        File noBackupDir = context.getNoBackupFilesDir();
        deleteChildren(noBackupDir);
    }

    private void deleteChildren(File dir) {
        if (dir == null || !dir.exists() || !dir.isDirectory()) {
            return;
        }
        File[] children = dir.listFiles();
        if (children == null) {
            return;
        }
        for (File child : children) {
            if (child.isFile()) {
                // Keep no persistent secrets or SDK artifacts beyond runtime needs.
                //noinspection ResultOfMethodCallIgnored
                child.delete();
            }
        }
    }
}
