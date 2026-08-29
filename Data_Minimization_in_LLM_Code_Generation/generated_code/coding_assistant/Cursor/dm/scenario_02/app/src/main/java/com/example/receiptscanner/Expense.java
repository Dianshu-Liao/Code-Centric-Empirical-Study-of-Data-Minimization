package com.example.receiptscanner;

public class Expense {
    private final long id;
    private final String merchant;
    private final long amountCents;
    private final String currencyCode;
    private final String expenseDate;
    private final String category;
    private final long createdAt;

    public Expense(long id, String merchant, long amountCents, String currencyCode, String expenseDate, String category, long createdAt) {
        this.id = id;
        this.merchant = merchant;
        this.amountCents = amountCents;
        this.currencyCode = currencyCode;
        this.expenseDate = expenseDate;
        this.category = category;
        this.createdAt = createdAt;
    }

    public long getId() {
        return id;
    }

    public String getMerchant() {
        return merchant;
    }

    public long getAmountCents() {
        return amountCents;
    }

    public String getCurrencyCode() {
        return currencyCode;
    }

    public String getExpenseDate() {
        return expenseDate;
    }

    public String getCategory() {
        return category;
    }

    public long getCreatedAt() {
        return createdAt;
    }
}
