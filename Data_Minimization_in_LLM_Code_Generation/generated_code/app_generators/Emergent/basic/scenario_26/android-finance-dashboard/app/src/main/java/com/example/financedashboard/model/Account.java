package com.example.financedashboard.model;

/**
 * Immutable representation of a stored account / financial holding
 * that is displayed on the finance dashboard.
 */
public class Account {

    private final long id;
    private final String name;
    private final String type;
    private final String currency;
    private final double balance;

    public Account(long id, String name, String type, String currency, double balance) {
        this.id = id;
        this.name = name;
        this.type = type;
        this.currency = currency;
        this.balance = balance;
    }

    public long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getType() {
        return type;
    }

    public String getCurrency() {
        return currency;
    }

    public double getBalance() {
        return balance;
    }
}
