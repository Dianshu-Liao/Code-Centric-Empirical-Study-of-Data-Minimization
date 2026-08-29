package com.example.importcontacts;

import android.content.ContentResolver;
import android.database.Cursor;
import android.net.Uri;
import android.provider.ContactsContract;

public final class ContactUtils {

    private ContactUtils() {}

    public static ContactInfo loadContactInfo(ContentResolver resolver, Uri contactUri) {
        String contactId = null;
        String displayName = null;

        Cursor c = null;
        try {
            c = resolver.query(
                    contactUri,
                    new String[]{
                            ContactsContract.Contacts._ID,
                            ContactsContract.Contacts.DISPLAY_NAME
                    },
                    null,
                    null,
                    null
            );
            if (c != null && c.moveToFirst()) {
                contactId = c.getString(0);
                displayName = c.getString(1);
            }
        } finally {
            if (c != null) c.close();
        }

        if (contactId == null) return null;

        String phone = loadFirstPhone(resolver, contactId);
        String email = loadFirstEmail(resolver, contactId);

        return new ContactInfo(displayName, phone, email);
    }

    private static String loadFirstPhone(ContentResolver resolver, String contactId) {
        Cursor p = null;
        try {
            p = resolver.query(
                    ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                    new String[]{ContactsContract.CommonDataKinds.Phone.NUMBER},
                    ContactsContract.CommonDataKinds.Phone.CONTACT_ID + "=?",
                    new String[]{contactId},
                    ContactsContract.CommonDataKinds.Phone.IS_PRIMARY + " DESC"
            );
            if (p != null && p.moveToFirst()) {
                return p.getString(0);
            }
        } finally {
            if (p != null) p.close();
        }
        return null;
    }

    private static String loadFirstEmail(ContentResolver resolver, String contactId) {
        Cursor e = null;
        try {
            e = resolver.query(
                    ContactsContract.CommonDataKinds.Email.CONTENT_URI,
                    new String[]{ContactsContract.CommonDataKinds.Email.ADDRESS},
                    ContactsContract.CommonDataKinds.Email.CONTACT_ID + "=?",
                    new String[]{contactId},
                    ContactsContract.CommonDataKinds.Email.IS_PRIMARY + " DESC"
            );
            if (e != null && e.moveToFirst()) {
                return e.getString(0);
            }
        } finally {
            if (e != null) e.close();
        }
        return null;
    }
}
