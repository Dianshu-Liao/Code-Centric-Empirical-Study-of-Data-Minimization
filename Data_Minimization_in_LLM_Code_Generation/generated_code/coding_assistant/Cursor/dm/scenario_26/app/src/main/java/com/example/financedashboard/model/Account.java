package com.example.financedashboard.model;

public class Account {
    private final long id;
    private final String name;
    private final String type;
    private final long balanceCents;

    public Account(long id, String name, String type, long balanceCents) {
        this.id = id;
        this.name = name;
        this.type = type;
        this.balanceCents = balanceCents;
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

    public long getBalanceCents() {
        return balanceCents;
    }
}
