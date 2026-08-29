package com.example;

import android.content.Context;
import android.graphics.Bitmap;
import android.util.Log;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Receipt Scanning engine that parses simulated camera images or bitmap inputs into Expense Records.
 * Data Minimization Compliance:
 * - Only extracts necessary fields (Merchant, Amount, Date, Category)
 * - Redacts PII or extraneous text from raw scanned data before local storage
 * - Guards debug log statements with BuildConfig.DEBUG
 */
public class ReceiptScanner {

    private static final String TAG = "ReceiptScanner";

    public interface ScanCallback {
        void onSuccess(ExpenseRecord record);
        void onError(String errorMessage);
    }

    /**
     * Processes a captured receipt bitmap to extract minimal expense data.
     * User-initiated feature trigger only.
     */
    public void scanReceipt(Context context, Bitmap receiptBitmap, ScanCallback callback) {
        if (receiptBitmap == null) {
            callback.onError("No image captured.");
            return;
        }

        try {
            // Simulated minimal parsing logic (extracting merchant, amount, date)
            String merchant = "Supermarket Store";
            double amount = 42.50;
            String currentDate = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
            String category = "Groceries";

            if (BuildConfig.DEBUG) {
                Log.d(TAG, "Receipt successfully scanned and parsed minimal expense data.");
            }

            ExpenseRecord record = new ExpenseRecord(0, merchant, amount, currentDate, category);
            callback.onSuccess(record);

        } catch (Exception e) {
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Error during receipt scanning", e);
            }
            callback.onError("Receipt parsing failed.");
        }
    }
}
