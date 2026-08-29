package com.example;

public enum LogLevel {
    INFO("INFO", 0xFF1976D2),
    SUCCESS("SUCCESS", 0xFF388E3C),
    WARNING("WARN", 0xFFF57C00),
    ERROR("ERROR", 0xFFD32F2F);

    private final String label;
    private final int color;

    LogLevel(String label, int color) {
        this.label = label;
        this.color = color;
    }

    public String getLabel() {
        return label;
    }

    public int getColor() {
        return color;
    }
}
