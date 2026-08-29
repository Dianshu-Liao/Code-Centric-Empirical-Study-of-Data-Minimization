package com.example.receiptscanner;

public class Expense {
    private final long id;
    private final String title;
    private final double amount;
    private final long date;
    private final String imageUri;

    public Expense(long id, String title, double amount, long date, String imageUri) {
        this.id = id;
        this.title = title;
        this.amount = amount;
        this.date = date;
        this.imageUri = imageUri;
    }

    public long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public double getAmount() {
        return amount;
    }

    public long getDate() {
        return date;
    }

    public String getImageUri() {
        return imageUri;
    }
}
