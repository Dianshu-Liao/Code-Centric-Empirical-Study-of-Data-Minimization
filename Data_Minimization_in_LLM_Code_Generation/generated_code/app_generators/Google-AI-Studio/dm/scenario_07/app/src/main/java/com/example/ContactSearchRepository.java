package com.example;

import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.ContactsContract;
import android.util.Log;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Repository responsible for querying system Contacts ContentProvider
 * while strictly adhering to Data Minimization and Privacy standards.
 */
public class ContactSearchRepository {

    private static final String TAG = "ContactRepository";
    private static final int MAX_RESULTS_LIMIT = 100;

    /**
     * Explicit column projection whitelisting ONLY display name and phone number.
     * Prevents querying extraneous fields like emails, postal addresses, or photos.
     */
    private static final String[] PROJECTION = new String[]{
            ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY,
            ContactsContract.CommonDataKinds.Phone.NUMBER
    };

    /**
     * Searches contacts based on the user's explicit query string.
     *
     * @param context Application/Activity context
     * @param query   User's search string
     * @return List of matching Contact objects containing only name and phone number
     */
    public static List<Contact> searchContacts(Context context, String query) {
        List<Contact> contacts = new ArrayList<>();
        if (context == null) {
            return contacts;
        }

        String searchQuery = query != null ? query.trim() : "";
        Uri uri;
        String selection = null;
        String[] selectionArgs = null;

        if (!searchQuery.isEmpty()) {
            // Use ContentProvider filter URI for sanitized query searching
            uri = Uri.withAppendedPath(
                    ContactsContract.CommonDataKinds.Phone.CONTENT_FILTER_URI,
                    Uri.encode(searchQuery)
            );
        } else {
            // If query is empty, query base URI bounded by limit
            uri = ContactsContract.CommonDataKinds.Phone.CONTENT_URI;
        }

        // Bounding result size using sort order with explicit SQL LIMIT
        String sortOrder = ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY 
                + " ASC LIMIT " + MAX_RESULTS_LIMIT;

        Set<String> seenEntries = new HashSet<>();

        try (Cursor cursor = context.getContentResolver().query(
                uri,
                PROJECTION, // Explicit Projection Whitelist
                selection,
                selectionArgs,
                sortOrder
        )) {
            if (cursor != null) {
                int nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY);
                int numberIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER);

                while (cursor.moveToNext() && contacts.size() < MAX_RESULTS_LIMIT) {
                    String name = nameIdx != -1 ? cursor.getString(nameIdx) : "";
                    String number = numberIdx != -1 ? cursor.getString(numberIdx) : "";

                    if (name == null) name = "";
                    if (number == null) number = "";

                    // Deduplicate identical name+number pairs
                    String key = name.toLowerCase() + "|" + number.replaceAll("[^0-9+]", "");
                    if (!seenEntries.contains(key)) {
                        seenEntries.add(key);
                        contacts.add(new Contact(name, number));
                    }
                }
            }
        } catch (SecurityException e) {
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Permission error when accessing contacts provider.");
            }
        } catch (Exception e) {
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Error performing contact search: " + e.getMessage());
            }
        }

        return contacts;
    }
}
