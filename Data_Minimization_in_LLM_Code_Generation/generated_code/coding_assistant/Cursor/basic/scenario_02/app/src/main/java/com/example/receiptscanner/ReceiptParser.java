package com.example.receiptscanner;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class ReceiptParser {
    private static final Pattern AMOUNT_PATTERN = Pattern.compile("(\\d+[\\.,]\\d{2})");
    private static final Pattern DATE_PATTERN = Pattern.compile("(\\d{4}[\\-/]\\d{1,2}[\\-/]\\d{1,2}|\\d{1,2}[\\-/]\\d{1,2}[\\-/]\\d{2,4})");

    private ReceiptParser() {
    }

    public static ExpenseRecord parse(String text) {
        String normalized = text == null ? "" : text.trim();
        String[] lines = normalized.split("\\r?\\n");

        String merchant = inferMerchant(lines);
        double amount = inferAmount(normalized);
        String date = inferDate(normalized);

        return new ExpenseRecord(0, merchant, amount, date, normalized);
    }

    private static String inferMerchant(String[] lines) {
        for (String line : lines) {
            String cleaned = line == null ? "" : line.trim();
            if (!cleaned.isEmpty() && !containsMostlyDigits(cleaned)) {
                return cleaned;
            }
        }
        return "Unknown Merchant";
    }

    private static double inferAmount(String text) {
        Matcher matcher = AMOUNT_PATTERN.matcher(text);
        double maxAmount = 0d;
        while (matcher.find()) {
            String candidate = matcher.group(1).replace(",", ".");
            try {
                double value = Double.parseDouble(candidate);
                if (value > maxAmount) {
                    maxAmount = value;
                }
            } catch (NumberFormatException ignored) {
                // Ignore malformed values and keep scanning.
            }
        }
        return maxAmount;
    }

    private static String inferDate(String text) {
        Matcher matcher = DATE_PATTERN.matcher(text);
        if (matcher.find()) {
            return matcher.group(1);
        }
        return new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
    }

    private static boolean containsMostlyDigits(String value) {
        int digits = 0;
        for (int i = 0; i < value.length(); i++) {
            if (Character.isDigit(value.charAt(i))) {
                digits++;
            }
        }
        return digits > value.length() / 2;
    }
}
