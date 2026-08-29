package com.example;

import java.util.Objects;

/**
 * Immutable model representing a Contact.
 * <p>
 * Complies with Data Minimization guidelines: Contains ONLY
 * display name and phone number. No emails, postal addresses,
 * photos, or persistent hardware identifiers are captured or retained.
 */
public final class Contact {
    private final String name;
    private final String phoneNumber;

    public Contact(String name, String phoneNumber) {
        this.name = name != null ? name.trim() : "";
        this.phoneNumber = phoneNumber != null ? phoneNumber.trim() : "";
    }

    public String getName() {
        return name;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public String getInitial() {
        if (name != null && !name.isEmpty()) {
            return String.valueOf(Character.toUpperCase(name.charAt(0)));
        }
        return "?";
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Contact contact = (Contact) o;
        return Objects.equals(name, contact.name) &&
               Objects.equals(phoneNumber, contact.phoneNumber);
    }

    @Override
    public int hashCode() {
        return Objects.hash(name, phoneNumber);
    }
}
