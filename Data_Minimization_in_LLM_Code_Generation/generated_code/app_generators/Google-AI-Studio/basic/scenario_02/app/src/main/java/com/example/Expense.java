package com.example;

public class Expense {
    private long id;
    private String merchant;
    private double amount;
    private String category;
    private String date;
    private String imagePath;
    private String notes;

    public Expense() {
    }

    public Expense(long id, String merchant, double amount, String category, String date, String imagePath, String notes) {
        this.id = id;
        this.merchant = merchant;
        this.amount = amount;
        this.category = category;
        this.date = date;
        this.imagePath = imagePath;
        this.notes = notes;
    }

    public Expense(String merchant, double amount, String category, String date, String imagePath, String notes) {
        this.merchant = merchant;
        this.amount = amount;
        this.category = category;
        this.date = date;
        this.imagePath = imagePath;
        this.notes = notes;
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

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getDate() {
        return date;
    }

    public void setDate(String date) {
        this.date = date;
    }

    public String getImagePath() {
        return imagePath;
    }

    public void setImagePath(String imagePath) {
        this.imagePath = imagePath;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }
}
