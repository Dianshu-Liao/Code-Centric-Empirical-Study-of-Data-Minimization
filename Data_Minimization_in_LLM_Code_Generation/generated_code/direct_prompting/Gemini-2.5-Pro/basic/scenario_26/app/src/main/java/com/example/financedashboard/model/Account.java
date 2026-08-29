package com.example.financedashboard.model;

public class Account {
    private String userId;
    private String userName;
    private String email;
    private double accountBalance;

    public Account(String userId, String userName, String email, double accountBalance) {
        this.userId = userId;
        this.userName = userName;
        this.email = email;
        this.accountBalance = accountBalance;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getUserName() {
        return userName;
    }

    public void setUserName(String userName) {
        this.userName = userName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public double getAccountBalance() {
        return accountBalance;
    }

    public void setAccountBalance(double accountBalance) {
        this.accountBalance = accountBalance;
    }
}
