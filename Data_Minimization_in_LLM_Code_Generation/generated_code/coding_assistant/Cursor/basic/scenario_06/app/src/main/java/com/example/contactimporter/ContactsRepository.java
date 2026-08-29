package com.example.contactimporter;

import android.content.ContentResolver;
import android.content.Context;
import android.database.Cursor;
import android.provider.ContactsContract;

import java.util.ArrayList;
import java.util.List;

public class ContactsRepository {
    private final ContentResolver contentResolver;

    public ContactsRepository(Context context) {
        this.contentResolver = context.getContentResolver();
    }

    public List<ContactItem> getAllContactsWithPhone() {
        List<ContactItem> contacts = new ArrayList<>();

        Cursor cursor = contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                new String[]{
                        ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                        ContactsContract.CommonDataKinds.Phone.NUMBER
                },
                null,
                null,
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " ASC"
        );

        if (cursor == null) {
            return contacts;
        }

        int nameIndex = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME);
        int phoneIndex = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER);

        try {
            while (cursor.moveToNext()) {
                String name = nameIndex >= 0 ? cursor.getString(nameIndex) : "";
                String phone = phoneIndex >= 0 ? cursor.getString(phoneIndex) : "";

                if (name == null || name.trim().isEmpty()) {
                    name = "Unknown";
                }
                if (phone == null) {
                    phone = "";
                }

                contacts.add(new ContactItem(name, phone));
            }
        } finally {
            cursor.close();
        }

        return contacts;
    }
}
