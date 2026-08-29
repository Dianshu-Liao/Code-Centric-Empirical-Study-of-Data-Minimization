package com.example.contacts;

/**
 * Immutable value object holding ONLY the fields required by the UI:
 * display name and phone number.
 *
 * No emails, addresses, photos, contact IDs, lookup keys, account types,
 * or any other PII is retained. This enforces data minimization at the
 * in-memory model level.
 */
public final class Contact {

    private final String name;
    private final String phoneNumber;

    public Contact(String name, String phoneNumber) {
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
