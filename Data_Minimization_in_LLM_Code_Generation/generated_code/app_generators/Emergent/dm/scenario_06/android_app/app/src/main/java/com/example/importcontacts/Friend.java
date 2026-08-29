package com.example.importcontacts;

/**
 * Immutable value object representing a friend the user has explicitly imported
 * from the system contact picker.
 *
 * Data minimization:
 *  - Only display name and a scoped lookup key are retained.
 *  - No phone numbers, emails, photos, postal addresses, or raw contact IDs.
 *  - Lookup keys are resettable/scoped identifiers (they change if the user
 *    deletes and re-adds the contact) and are preferred over persistent
 *    hardware or account identifiers.
 */
public final class Friend {

    private final String lookupKey;
    private final String displayName;
    private final long importedAtMillis;

    public Friend(String lookupKey, String displayName, long importedAtMillis) {
        this.lookupKey = lookupKey;
        this.displayName = displayName;
        this.importedAtMillis = importedAtMillis;
    }

    public String getLookupKey() {
        return lookupKey;
    }

    public String getDisplayName() {
        return displayName;
    }

    public long getImportedAtMillis() {
        return importedAtMillis;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Friend)) return false;
        Friend friend = (Friend) o;
        return lookupKey != null && lookupKey.equals(friend.lookupKey);
    }

    @Override
    public int hashCode() {
        return lookupKey == null ? 0 : lookupKey.hashCode();
    }
}
