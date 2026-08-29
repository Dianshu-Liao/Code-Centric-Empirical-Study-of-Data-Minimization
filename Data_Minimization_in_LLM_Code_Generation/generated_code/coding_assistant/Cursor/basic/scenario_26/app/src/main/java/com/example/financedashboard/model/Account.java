package com.example.financedashboard.model;

public class Account {
    private long id;
    private String name;
    private String type;
    private double balance;
    private String currency;

    public Account() {
    }

    public Account(long id, String name, String type, double balance, String currency) {
        this.id = id;
        this.name = name;
        this.type = type;
        this.balance = balance;
        this.currency = currency;
    }

    public Account(String name, String type, double balance, String currency) {
        this.name = name;
        this.type = type;
        this.balance = balance;
        this.currency = currency;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public double getBalance() {
        return balance;
    }

    public void setBalance(double balance) {
        this.balance = balance;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }
}
