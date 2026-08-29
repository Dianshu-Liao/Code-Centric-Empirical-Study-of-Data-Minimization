package com.example.contactsearch;

public class ContactItem {
    private final String name;
    private final String phoneNumber;

    public ContactItem(String name, String phoneNumber) {
        this.name = name;
        this.phoneNumber = phoneNumber;
    }

    public String getName() {
        return name;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }
}
