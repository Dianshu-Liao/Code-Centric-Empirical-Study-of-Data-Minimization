package com.example.financedashboard.data;

public class Account {
    private final String accountId;
    private final String name;
    private final String email;
    private final String currency;

    public Account(String accountId, String name, String email, String currency) {
        this.accountId = accountId;
        this.name = name;
        this.email = email;
        this.currency = currency;
    }

    public String getAccountId() {
        return accountId;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public String getCurrency() {
        return currency;
    }
}
