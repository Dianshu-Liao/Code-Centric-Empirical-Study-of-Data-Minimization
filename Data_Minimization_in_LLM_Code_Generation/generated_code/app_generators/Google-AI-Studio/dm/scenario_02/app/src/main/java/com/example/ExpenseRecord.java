package com.example;

/**
 * Model class representing a minimal local expense record.
 * Data Minimization Compliance: Only contains strictly necessary fields required for user expense tracking.
 */
public class ExpenseRecord {
    private long id;
    private String merchant;
    private double amount;
    private String date;
    private String category;

    public ExpenseRecord(long id, String merchant, double amount, String date, String category) {
        this.id = id;
        this.merchant = merchant;
        this.amount = amount;
        this.date = date;
        this.category = category;
    }

    public long getId() {
        return id;
    }

    public String getMerchant() {
        return merchant;
    }

    public double getAmount() {
        return amount;
    }

    public String getDate() {
        return date;
    }

    public String getCategory() {
        return category;
    }
}
