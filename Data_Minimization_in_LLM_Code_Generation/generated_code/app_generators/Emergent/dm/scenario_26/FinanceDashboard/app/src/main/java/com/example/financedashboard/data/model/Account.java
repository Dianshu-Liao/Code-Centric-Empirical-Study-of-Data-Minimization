package com.example.financedashboard.data.model;

/**
 * Immutable account record surfaced to the UI. Carries only the fields the
 * dashboard needs to render; the account number is already masked.
 */
public class Account {

    private final long id;
    private final String accountName;
    private final String maskedNumber;
    private final String balance;

    public Account(long id, String accountName, String maskedNumber, String balance) {
        this.id = id;
        this.accountName = accountName;
        this.maskedNumber = maskedNumber;
        this.balance = balance;
    }

    public long getId() { return id; }
    public String getAccountName() { return accountName; }
    public String getMaskedNumber() { return maskedNumber; }
    public String getBalance() { return balance; }
}
