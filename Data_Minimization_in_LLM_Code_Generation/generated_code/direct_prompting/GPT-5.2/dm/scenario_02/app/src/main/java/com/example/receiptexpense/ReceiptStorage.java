package com.example.receiptexpense;

import android.content.Context;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public final class ReceiptStorage {
    private ReceiptStorage() {}

    public static File createNewReceiptImageFile(Context context) throws IOException {
        File dir = new File(context.getFilesDir(), "receipts");
        if (!dir.exists()) {
            //noinspection ResultOfMethodCallIgnored
            dir.mkdirs();
        }
        String ts = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
        return File.createTempFile("receipt_" + ts + "_", ".jpg", dir);
    }

    public static void safeDeleteFile(String path) {
        if (path == null) return;
        try {
            File f = new File(path);
            if (f.exists()) {
                //noinspection ResultOfMethodCallIgnored
                f.delete();
            }
        } catch (Exception ignored) {
        }
    }
}
