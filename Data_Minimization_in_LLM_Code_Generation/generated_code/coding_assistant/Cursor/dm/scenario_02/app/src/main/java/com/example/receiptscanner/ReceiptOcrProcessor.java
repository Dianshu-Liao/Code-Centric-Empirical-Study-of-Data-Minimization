package com.example.receiptscanner;

import android.graphics.Bitmap;

import com.google.android.gms.tasks.Task;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.Text;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ReceiptOcrProcessor {
    public static class ParsedReceipt {
        public final String merchant;
        public final String amountText;
        public final String currency;
        public final String expenseDate;
        public final String category;

        public ParsedReceipt(String merchant, String amountText, String currency, String expenseDate, String category) {
            this.merchant = merchant;
            this.amountText = amountText;
            this.currency = currency;
            this.expenseDate = expenseDate;
            this.category = category;
        }
    }

    public interface Callback {
        void onSuccess(String rawText, ParsedReceipt parsedReceipt);
        void onError(Exception exception);
    }

    private final TextRecognizer textRecognizer;

    public ReceiptOcrProcessor() {
        this.textRecognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
    }

    public void process(Bitmap bitmap, Callback callback) {
        InputImage image = InputImage.fromBitmap(bitmap, 0);
        Task<Text> task = textRecognizer.process(image);
        task.addOnSuccessListener(result -> {
            String raw = result.getText() == null ? "" : result.getText();
            callback.onSuccess(raw, parse(raw));
        }).addOnFailureListener(callback::onError);
    }

    private ParsedReceipt parse(String rawText) {
        String merchant = "Unknown Merchant";
        String amountText = "0.00";
        String currency = detectCurrency(rawText);
        String expenseDate = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
        String category = "General";

        String[] lines = rawText.split("\\r?\\n");
        for (String line : lines) {
            String normalized = line.trim();
            if (!normalized.isEmpty() && normalized.length() >= 2 && !normalized.toLowerCase(Locale.US).contains("total")) {
                merchant = normalized;
                break;
            }
        }

        Pattern amountPattern = Pattern.compile("(?i)(?:total|amount|sum)?[^0-9]*([0-9]+(?:[\\.,][0-9]{2}))");
        Matcher matcher = amountPattern.matcher(rawText);
        double maxAmount = 0.0;
        while (matcher.find()) {
            String candidate = matcher.group(1).replace(',', '.');
            try {
                double value = Double.parseDouble(candidate);
                if (value > maxAmount) {
                    maxAmount = value;
                    amountText = String.format(Locale.US, "%.2f", value);
                }
            } catch (NumberFormatException ignored) {
            }
        }

        return new ParsedReceipt(merchant, amountText, currency, expenseDate, category);
    }

    private String detectCurrency(String rawText) {
        if (rawText.contains("$") || rawText.toUpperCase(Locale.US).contains("USD")) {
            return "USD";
        }
        if (rawText.contains("€") || rawText.toUpperCase(Locale.US).contains("EUR")) {
            return "EUR";
        }
        if (rawText.contains("£") || rawText.toUpperCase(Locale.US).contains("GBP")) {
            return "GBP";
        }
        return "USD";
    }

    public void close() {
        textRecognizer.close();
    }
}
