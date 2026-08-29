package com.receiptscanner;

import android.app.Application;

import com.receiptscanner.security.SecurityUtils;

/**
 * Custom Application class.
 * Initializes the hardware-backed KeyStore before any database access.
 */
public class ReceiptScannerApp extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        SecurityUtils.initKeyStore();
    }
}
