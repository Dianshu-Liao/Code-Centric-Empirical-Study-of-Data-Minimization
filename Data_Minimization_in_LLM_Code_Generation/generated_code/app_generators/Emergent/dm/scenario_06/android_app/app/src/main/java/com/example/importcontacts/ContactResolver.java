package com.example.importcontacts;

import android.content.ContentResolver;
import android.database.Cursor;
import android.net.Uri;
import android.provider.ContactsContract;
import android.util.Log;

/**
 * Resolves the minimal set of fields needed to display an imported friend.
 *
 * Data minimization:
 *  - Explicit projection with only DISPLAY_NAME and LOOKUP_KEY. No phone,
 *    email, photo, or other PII columns are ever queried.
 *  - Selection is applied to the specific contact URI returned by the picker,
 *    which is inherently row-scoped; LIMIT 1 is additionally enforced.
 *  - No caching of the raw cursor or extra fields beyond what is returned.
 *  - Logs are guarded by BuildConfig.DEBUG and never include raw PII.
 */
final class ContactResolver {

    private static final String TAG = "ContactResolver";

    /** Only the columns strictly required by the feature. */
    private static final String[] PROJECTION = new String[] {
            ContactsContract.Contacts.DISPLAY_NAME,
            ContactsContract.Contacts.LOOKUP_KEY
    };

    private ContactResolver() { }

    static Friend resolve(ContentResolver resolver, Uri contactUri) {
        if (resolver == null || contactUri == null) {
            return null;
        }

        // LIMIT 1: the picker returns a single contact URI; do not fetch more.
        Uri boundedUri = contactUri.buildUpon()
                .appendQueryParameter(ContactsContract.LIMIT_PARAM_KEY, "1")
                .build();

        Cursor cursor = null;
        try {
            cursor = resolver.query(
                    boundedUri,
                    PROJECTION,
                    /* selection */ null,
                    /* selectionArgs */ null,
                    /* sortOrder */ null);

            if (cursor != null && cursor.moveToFirst()) {
                int nameIdx = cursor.getColumnIndex(
                        ContactsContract.Contacts.DISPLAY_NAME);
                int lookupIdx = cursor.getColumnIndex(
                        ContactsContract.Contacts.LOOKUP_KEY);

                String name = nameIdx >= 0 ? cursor.getString(nameIdx) : null;
                String lookup = lookupIdx >= 0 ? cursor.getString(lookupIdx) : null;

                if (name == null || lookup == null) {
                    return null;
                }
                return new Friend(lookup, name, System.currentTimeMillis());
            }
        } catch (SecurityException se) {
            if (BuildConfig.DEBUG) {
                // Do not log the URI or exception message which may contain PII.
                Log.d(TAG, "Picker URI not readable in this scope.");
            }
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }
        return null;
    }
}
