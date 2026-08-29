package com.contactimporter;

/**
 * Minimal model holding only the display name of a contact.
 * No phone numbers, emails, addresses, or other PII are stored.
 */
public class ContactModel {

    private final String displayName;

    public ContactModel(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        ContactModel that = (ContactModel) o;
        return displayName != null
                ? displayName.equals(that.displayName)
                : that.displayName == null;
    }

    @Override
    public int hashCode() {
        return displayName != null ? displayName.hashCode() : 0;
    }
}
