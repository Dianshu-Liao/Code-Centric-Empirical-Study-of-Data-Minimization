package com.example.contactpicker;

public class Contact {

    private final String id;
    private final String displayName;
    private final String phoneNumber;
    private boolean selected;

    public Contact(String id, String displayName, String phoneNumber) {
        this.id = id;
        this.displayName = displayName;
        this.phoneNumber = phoneNumber;
        this.selected = false;
    }

    public String getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public boolean isSelected() {
        return selected;
    }

    public void setSelected(boolean selected) {
        this.selected = selected;
    }

    public String getInitial() {
        if (displayName != null && !displayName.isEmpty()) {
            return displayName.substring(0, 1).toUpperCase();
        }
        return "?";
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Contact contact = (Contact) o;
        return id.equals(contact.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }
}
