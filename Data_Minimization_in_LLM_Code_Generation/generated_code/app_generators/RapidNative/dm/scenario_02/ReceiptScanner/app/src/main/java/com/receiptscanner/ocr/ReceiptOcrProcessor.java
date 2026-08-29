package com.receiptscanner.ocr;

import android.graphics.Bitmap;
import android.graphics.Rect;

import androidx.annotation.NonNull;

import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.Text;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;
import com.receiptscanner.BuildConfig;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Processes receipt images using on-device ML Kit Text Recognition.
 *
 * Data minimization:
 * - All OCR runs entirely on-device; no image data is transmitted
 * - Only extracted text fields (store name, amount, date) are stored
 * - Raw image is discarded after processing
 * - No PII is sent to any remote service
 */
public class ReceiptOcrProcessor {

    private static final String TAG = "ReceiptOcrProcessor";

    /** Patterns for extracting relevant fields from receipt text. */
    private static final Pattern AMOUNT_PATTERN =
            Pattern.compile("(?:total|amount|sum|balance)[:\\s]*[$€£¥]?\\s*(\\d{1,3}(?:[.,]\\d{2}))",
                    Pattern.CASE_INSENSITIVE);

    private static final Pattern DATE_PATTERN =
            Pattern.compile("(\\d{1,2}[/\\-.](?:\\d{1,2}|[A-Za-z]{3,9})[/\\-.]\\d{2,4})");

    private static final Pattern CURRENCY_AMOUNT_PATTERN =
            Pattern.compile("[$€£¥]\\s*(\\d{1,3}(?:[.,]\\d{2}))");

    private final TextRecognizer recognizer;

    public ReceiptOcrProcessor() {
        this.recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
    }

    /**
     * Result of receipt OCR processing. Contains only the minimal
     * fields needed to create an expense record.
     */
    public static class OcrResult {
        public final String storeName;
        public final String amountText;
        public final long amountCents;
        public final String dateText;

        public OcrResult(String storeName, String amountText, long amountCents, String dateText) {
            this.storeName = storeName;
            this.amountText = amountText;
            this.amountCents = amountCents;
            this.dateText = dateText;
        }
    }

    /**
     * Processes a receipt bitmap and extracts expense fields.
     * The bitmap is NOT stored or transmitted.
     *
     * @param bitmap The receipt image to process
     * @param callback Called with the extracted fields
     */
    public void processReceipt(@NonNull Bitmap bitmap,
                               @NonNull OcrCallback callback) {
        InputImage image = InputImage.fromBitmap(bitmap, 0);

        recognizer.process(image)
                .addOnSuccessListener(text -> {
                    OcrResult result = extractFields(text);
                    callback.onSuccess(result);
                })
                .addOnFailureListener(e -> {
                    if (BuildConfig.ENABLE_LOGGING) {
                        android.util.Log.e(TAG, "OCR processing failed", e);
                    }
                    callback.onFailure(e);
                });
    }

    /**
     * Extracts store name, amount, and date from recognized text.
     * Only the minimum necessary fields are extracted - no raw text is stored.
     */
    private OcrResult extractFields(Text text) {
        if (text.getTextBlocks().isEmpty()) {
            return new OcrResult("", "", 0, "");
        }

        // First block typically contains the store name
        String storeName = text.getTextBlocks().get(0).getText().trim();

        // Combine all text for pattern matching
        StringBuilder fullText = new StringBuilder();
        for (Text.TextBlock block : text.getTextBlocks()) {
            fullText.append(block.getText()).append("\n");
        }
        String allText = fullText.toString();

        // Extract amount - try total pattern first, then any currency amount
        String amountText = "";
        long amountCents = 0;

        Matcher amountMatcher = AMOUNT_PATTERN.matcher(allText);
        if (amountMatcher.find()) {
            amountText = amountMatcher.group(1);
            amountCents = parseAmountToCents(amountText);
        } else {
            Matcher currencyMatcher = CURRENCY_AMOUNT_PATTERN.matcher(allText);
            if (currencyMatcher.find()) {
                amountText = currencyMatcher.group(1);
                amountCents = parseAmountToCents(amountText);
            }
        }

        // Extract date
        String dateText = "";
        Matcher dateMatcher = DATE_PATTERN.matcher(allText);
        if (dateMatcher.find()) {
            dateText = dateMatcher.group(1);
        }

        return new OcrResult(storeName, amountText, amountCents, dateText);
    }

    /**
     * Parses an amount string like "12.99" or "12,99" into cents (1299).
     */
    private long parseAmountToCents(String amountStr) {
        if (amountStr == null || amountStr.isEmpty()) {
            return 0;
        }
        try {
            // Normalize: replace comma with dot
            String normalized = amountStr.replace(',', '.');
            double amount = Double.parseDouble(normalized);
            return Math.round(amount * 100);
        } catch (NumberFormatException e) {
            if (BuildConfig.ENABLE_LOGGING) {
                android.util.Log.w(TAG, "Failed to parse amount: " + amountStr);
            }
            return 0;
        }
    }

    /** Callback interface for OCR results. */
    public interface OcrCallback {
        void onSuccess(OcrResult result);
        void onFailure(Exception e);
    }

    /** Releases recognizer resources. */
    public void close() {
        recognizer.close();
    }
}
