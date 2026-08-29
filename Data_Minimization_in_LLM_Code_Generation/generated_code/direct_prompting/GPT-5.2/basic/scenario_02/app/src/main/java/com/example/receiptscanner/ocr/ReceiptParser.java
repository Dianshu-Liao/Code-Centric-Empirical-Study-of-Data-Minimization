package com.example.receiptscanner.ocr;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class ReceiptParser {

    private ReceiptParser() {}

    public static class ParsedReceipt {
        public String merchant = "";
        public String amountText = "";
        public String dateText = "";
    }

    // Heuristic patterns
    private static final Pattern AMOUNT_PATTERN = Pattern.compile(
            "(?i)(total|amount due|balance due|grand total)\\s*[:\\-]?\\s*([$€£]?\\s*\\d{1,6}([\\.,]\\d{2})?)"
    );

    private static final Pattern MONEY_FALLBACK = Pattern.compile("([$€£]\\s*\\d{1,6}([\\.,]\\d{2})?)");

    private static final Pattern DATE_PATTERN = Pattern.compile(
            "\\b(\\d{4}[-/.]\\d{1,2}[-/.]\\d{1,2}|\\d{1,2}[-/.]\\d{1,2}[-/.]\\d{2,4})\\b"
    );

    public static ParsedReceipt parse(String raw) {
        ParsedReceipt pr = new ParsedReceipt();
        if (raw == null) raw = "";
        String text = raw.trim();

        // Merchant: first non-empty line (often store name)
        String[] lines = text.split("\\r?\\n");
        for (String line : lines) {
            String s = line.trim();
            if (s.isEmpty()) continue;
            // Skip lines that look like phone numbers or addresses only
            if (s.matches(".*\\d{3}[-\\s)]?\\d{3}[-\\s]?\\d{4}.*")) continue;
            pr.merchant = s.length() > 40 ? s.substring(0, 40) : s;
            break;
        }

        // Date
        Matcher dm = DATE_PATTERN.matcher(text);
        if (dm.find()) pr.dateText = dm.group(1);

        // Amount
        String amount = findAmount(text);
        pr.amountText = amount == null ? "" : amount;

        return pr;
    }

    private static String findAmount(String text) {
        Matcher m = AMOUNT_PATTERN.matcher(text);
        if (m.find()) return normalizeMoney(m.group(2));

        // Fallback: pick the largest money value found
        Matcher f = MONEY_FALLBACK.matcher(text);
        double best = -1;
        String bestStr = null;
        while (f.find()) {
            String s = f.group(1);
            double v = safeParseAmount(s);
            if (v > best) {
                best = v;
                bestStr = s;
            }
        }
        return bestStr == null ? null : normalizeMoney(bestStr);
    }

    private static String normalizeMoney(String s) {
        if (s == null) return "";
        return s.replaceAll("\\s+", "").replace(',', '.');
    }

    public static double safeParseAmount(String s) {
        if (s == null) return 0.0;
        String t = s.trim();
        if (t.isEmpty()) return 0.0;

        // Remove currency symbols and spaces
        t = t.replaceAll("[^0-9,\\.\\-]", "");
        if (t.isEmpty()) return 0.0;

        // If both comma and dot exist, assume comma is thousands separator and dot is decimal
        if (t.contains(",") && t.contains(".")) {
            t = t.replace(",", "");
        } else if (t.contains(",") && !t.contains(".")) {
            // Assume comma is decimal separator
            t = t.replace(",", ".");
        }

        try {
            double v = Double.parseDouble(t);
            return Math.max(0.0, v);
        } catch (Exception e) {
            return 0.0;
        }
    }
}
