package com.example.receiptscanner;

/**
 * Simple model class representing a single expense record.
 */
public class Expense {

    private long id;
    private String merchant;
    private double amount;
    private String date;       // stored as yyyy-MM-dd
    private String note;
    private String imagePath;  // absolute path to the captured receipt photo
    private long createdAt;    // epoch millis

    public Expense() {
    }

    public Expense(long id, String merchant, double amount, String date,
                   String note, String imagePath, long createdAt) {
        this.id = id;
        this.merchant = merchant;
        this.amount = amount;
        this.date = date;
        this.note = note;
        this.imagePath = imagePath;
        this.createdAt = createdAt;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getMerchant() {
        return merchant;
    }

    public void setMerchant(String merchant) {
        this.merchant = merchant;
    }

    public double getAmount() {
        return amount;
    }

    public void setAmount(double amount) {
        this.amount = amount;
    }

    public String getDate() {
        return date;
    }

    public void setDate(String date) {
        this.date = date;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }

    public String getImagePath() {
        return imagePath;
    }

    public void setImagePath(String imagePath) {
        this.imagePath = imagePath;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(long createdAt) {
        this.createdAt = createdAt;
    }
}
