package com.example;

import android.content.ContentResolver;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.ContactsContract;
import android.util.Log;

import java.util.ArrayList;
import java.util.List;

/**
 * Repository for querying address book contacts following Data Minimization Compliance Guidelines:
 * - Enforces explicit projections (never retrieves entire table)
 * - Applies row-level predicates and limit filters
 * - Suppresses raw user PII logging
 */
public class ContactRepository {

    private static final String TAG = "ContactRepository";
    private static final int MAX_CONTACTS_LIMIT = 100;

    // Explicit projection map restricting query strictly to required columns
    private static final String[] STRICT_PHONE_PROJECTION = new String[]{
            ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY,
            ContactsContract.CommonDataKinds.Phone.NUMBER
    };

    private final Context context;

    public ContactRepository(Context context) {
        this.context = context.getApplicationContext();
    }

    /**
     * Imports a single contact from a selected URI (from Contact Picker).
     * Minimizes scope by querying only the exact Uri returned by the system picker.
     */
    public ContactModel importSingleContactFromUri(Uri contactUri) {
        if (contactUri == null) return null;

        ContentResolver contentResolver = context.getContentResolver();
        ContactModel contact = null;

        try (Cursor cursor = contentResolver.query(
                contactUri,
                STRICT_PHONE_PROJECTION,
                null,
                null,
                null)) {

            if (cursor != null && cursor.moveToFirst()) {
                int idIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.CONTACT_ID);
                int nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY);
                int phoneIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER);

                String id = idIdx != -1 ? cursor.getString(idIdx) : "";
                String name = nameIdx != -1 ? cursor.getString(nameIdx) : "Unknown";
                String phone = phoneIdx != -1 ? cursor.getString(phoneIdx) : "";

                contact = new ContactModel(id, name, phone);

                if (BuildConfig.DEBUG) {
                    Log.d(TAG, "Successfully imported single contact (ID: " + id + ")");
                }
            }
        } catch (Exception e) {
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Error importing contact from URI", e);
            }
        }

        return contact;
    }

    /**
     * Imports contacts with explicit column projections, row filters, and bounded result size.
     */
    public List<ContactModel> importContactsList() {
        List<ContactModel> contacts = new ArrayList<>();
        ContentResolver contentResolver = context.getContentResolver();

        // Row-level predicate restricting query to valid contacts with phone numbers
        String selection = ContactsContract.CommonDataKinds.Phone.HAS_PHONE_NUMBER + " > 0 AND "
                + ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY + " IS NOT NULL";

        // Sort order with explicit LIMIT to prevent retrieving excessive records
        String sortOrder = ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY + " ASC LIMIT " + MAX_CONTACTS_LIMIT;

        try (Cursor cursor = contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                STRICT_PHONE_PROJECTION,
                selection,
                null,
                sortOrder)) {

            if (cursor != null) {
                int idIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.CONTACT_ID);
                int nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY);
                int phoneIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER);

                while (cursor.moveToNext() && contacts.size() < MAX_CONTACTS_LIMIT) {
                    String id = idIdx != -1 ? cursor.getString(idIdx) : "";
                    String name = nameIdx != -1 ? cursor.getString(nameIdx) : "Unknown";
                    String phone = phoneIdx != -1 ? cursor.getString(phoneIdx) : "";

                    ContactModel model = new ContactModel(id, name, phone);
                    if (!contacts.contains(model)) {
                        contacts.add(model);
                    }
                }

                if (BuildConfig.DEBUG) {
                    Log.d(TAG, "Imported " + contacts.size() + " contacts with data minimization bounds.");
                }
            }
        } catch (Exception e) {
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Error querying contacts content provider", e);
            }
        }

        return contacts;
    }
}
