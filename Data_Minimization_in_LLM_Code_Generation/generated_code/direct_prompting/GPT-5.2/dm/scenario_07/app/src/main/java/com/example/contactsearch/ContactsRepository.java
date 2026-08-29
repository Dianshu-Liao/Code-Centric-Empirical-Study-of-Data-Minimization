package com.example.contactsearch;

import android.content.ContentResolver;
import android.database.Cursor;
import android.net.Uri;
import android.provider.ContactsContract;

import androidx.annotation.NonNull;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class ContactsRepository {

    private ContactsRepository() {}

    /**
     * Searches contacts by display name and returns only (name, phone).
     * Data minimization:
     * - Explicit projection (only needed columns)
     * - Selection clause to restrict rows
     * - LIMIT to bound result size
     * - No caching or persistence
     */
    @NonNull
    public static List<ContactItem> searchContacts(@NonNull ContentResolver cr,
                                                   @NonNull String query,
                                                   int limit) {
        final int safeLimit = Math.max(1, Math.min(limit, 200));

        final Uri uri = ContactsContract.CommonDataKinds.Phone.CONTENT_URI;

        final String[] projection = new String[] {
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER
        };

        final String selection;
        final String[] selectionArgs;

        if (query.isEmpty()) {
            selection = null;
            selectionArgs = null;
        } else {
            // Restrict rows to those matching the query in display name.
            selection = ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " LIKE ?";
            selectionArgs = new String[] { "%" + query + "%" };
        }

        // Use LIMIT to bound result size (supported by ContactsProvider via sortOrder).
        final String sortOrder = ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME
                + " COLLATE LOCALIZED ASC LIMIT " + safeLimit;

        // Deduplicate by (name|number) while preserving order.
        final Map<String, ContactItem> dedup = new LinkedHashMap<>();

        try (Cursor c = cr.query(uri, projection, selection, selectionArgs, sortOrder)) {
            if (c == null) return new ArrayList<>();

            final int nameIdx = c.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME);
            final int numIdx = c.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER);

            while (c.moveToNext()) {
                final String name = nameIdx >= 0 ? c.getString(nameIdx) : null;
                final String number = numIdx >= 0 ? c.getString(numIdx) : null;

                if (name == null || name.trim().isEmpty()) continue;
                if (number == null || number.trim().isEmpty()) continue;

                final String key = (name.trim() + "|" + number.trim()).toLowerCase(Locale.ROOT);
                if (!dedup.containsKey(key)) {
                    dedup.put(key, new ContactItem(name.trim(), number.trim()));
                }
            }
        }

        return new ArrayList<>(dedup.values());
    }
}
