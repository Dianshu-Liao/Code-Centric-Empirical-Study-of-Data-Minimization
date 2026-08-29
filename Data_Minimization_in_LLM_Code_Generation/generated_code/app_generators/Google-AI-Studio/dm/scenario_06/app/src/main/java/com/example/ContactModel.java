package com.example;

import java.util.Objects;

/**
 * Data model for imported contacts following Data Minimization Principles.
 * Stores only essential fields required for user identification in UI.
 */
public class ContactModel {
    private final String contactId;
    private final String displayName;
    private final String phoneNumber;

    public ContactModel(String contactId, String displayName, String phoneNumber) {
        this.contactId = contactId != null ? contactId : "";
        this.displayName = displayName != null ? displayName : "Unknown";
        this.phoneNumber = phoneNumber != null ? phoneNumber : "";
    }

    public String getContactId() {
        return contactId;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public String getAvatarInitial() {
        if (displayName != null && !displayName.trim().isEmpty()) {
            return displayName.trim().substring(0, 1).toUpperCase();
        }
        return "?";
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        ContactModel that = (ContactModel) o;
        return Objects.equals(contactId, that.contactId) || Objects.equals(phoneNumber, that.phoneNumber);
    }

    @Override
    public int hashCode() {
        return Objects.hash(contactId, phoneNumber);
    }
}
