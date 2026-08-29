package com.example.finance.model;

public class Account {
    private final long id;
    private final String accountNumber;
    private final String balance;

    public Account(long id, String accountNumber, String balance) {
        this.id = id;
        this.accountNumber = accountNumber;
        this.balance = balance;
    }

    public long getId() {
        return id;
    }

    public String getAccountNumber() {
        return accountNumber;
    }

    public String getBalance() {
        return balance;
    }
}
