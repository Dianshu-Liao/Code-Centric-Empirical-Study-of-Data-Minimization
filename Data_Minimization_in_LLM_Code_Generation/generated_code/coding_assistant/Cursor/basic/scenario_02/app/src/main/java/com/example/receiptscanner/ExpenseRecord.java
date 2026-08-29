package com.example.receiptscanner;

public class ExpenseRecord {
    private long id;
    private String merchant;
    private double amount;
    private String dateText;
    private String note;

    public ExpenseRecord(long id, String merchant, double amount, String dateText, String note) {
        this.id = id;
        this.merchant = merchant;
        this.amount = amount;
        this.dateText = dateText;
        this.note = note;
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

    public String getDateText() {
        return dateText;
    }

    public void setDateText(String dateText) {
        this.dateText = dateText;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }
}
