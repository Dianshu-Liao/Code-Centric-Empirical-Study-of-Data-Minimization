package com.example.contactimporter;

public class ContactItem {
    private final String name;
    private final String phone;

    public ContactItem(String name, String phone) {
        this.name = name;
        this.phone = phone;
    }

    public String getName() {
        return name;
    }

    public String getPhone() {
        return phone;
    }
}
