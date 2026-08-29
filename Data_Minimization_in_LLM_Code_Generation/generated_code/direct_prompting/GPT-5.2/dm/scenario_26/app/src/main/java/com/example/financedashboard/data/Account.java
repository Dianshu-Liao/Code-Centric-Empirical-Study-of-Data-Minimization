package com.example.financedashboard.data;

public final class Account {
    public final long id;
    public final String displayName;
    public final String accountAlias;

    public Account(long id, String displayName, String accountAlias) {
        this.id = id;
        this.displayName = displayName;
        this.accountAlias = accountAlias;
    }

    public Account(String displayName, String accountAlias) {
        this(0L, displayName, accountAlias);
    }
}
