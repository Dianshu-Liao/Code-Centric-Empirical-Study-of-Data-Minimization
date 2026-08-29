package com.contactimporter;

import android.Manifest;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.ContactsContract;
import android.util.Log;
import android.widget.Button;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "ContactImporter";
    private static final int MAX_CONTACT_RESULTS = 500;

    private RecyclerView contactsRecyclerView;
    private ContactAdapter contactAdapter;
    private Button importButton;

    /**
     * ActivityResultLauncher bound to the READ_CONTACTS permission request.
     * Tied exclusively to the user tapping the "Import Contacts" button.
     */
    private final ActivityResultLauncher<String> requestPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (isGranted) {
                    loadContacts();
                } else {
                    Toast.makeText(this,
                            R.string.permission_denied,
                            Toast.LENGTH_SHORT).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        contactsRecyclerView = findViewById(R.id.contacts_recycler);
        importButton = findViewById(R.id.btn_import_contacts);

        contactAdapter = new ContactAdapter(new ArrayList<>());
        contactsRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        contactsRecyclerView.setAdapter(contactAdapter);

        importButton.setOnClickListener(v -> onImportContactsClicked());
    }

    /**
     * Triggered only by user-initiated button tap.
     * Checks/requests the READ_CONTACTS permission before proceeding.
     */
    private void onImportContactsClicked() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS)
                == PackageManager.PERMISSION_GRANTED) {
            loadContacts();
        } else {
            requestPermissionLauncher.launch(Manifest.permission.READ_CONTACTS);
        }
    }

    /**
     * Queries the ContactsContract provider with an explicit projection,
     * a row-level selection clause, and a bounded result set.
     *
     * Data minimization:
     * - Explicit projection: only DISPLAY_NAME is retrieved.
     * - Selection clause: only contacts with a phone number.
     * - LIMIT applied to bound result size.
     * - No contact data persisted to a local database.
     */
    private void loadContacts() {
        Uri uri = ContactsContract.Contacts.CONTENT_URI;

        // Explicit projection — only the columns strictly needed.
        String[] projection = {
                ContactsContract.Contacts._ID,
                ContactsContract.Contacts.DISPLAY_NAME,
                ContactsContract.Contacts.HAS_PHONE_NUMBER
        };

        // Row-level selection: only contacts that have at least one phone number.
        String selection = ContactsContract.Contacts.HAS_PHONE_NUMBER + " = ?";
        String[] selectionArgs = {"1"};

        // Bound via LIMIT to avoid unbounded result growth.
        String sortOrder = ContactsContract.Contacts.DISPLAY_NAME + " ASC"
                + " LIMIT " + MAX_CONTACT_RESULTS;

        Cursor cursor = null;
        try {
            cursor = getContentResolver().query(
                    uri,
                    projection,
                    selection,
                    selectionArgs,
                    sortOrder
            );

            if (cursor == null) {
                showError("Failed to query contacts.");
                return;
            }

            List<ContactModel> contacts = new ArrayList<>();

            int nameIndex = cursor.getColumnIndex(ContactsContract.Contacts.DISPLAY_NAME);

            while (cursor.moveToNext()) {
                String displayName = cursor.getString(nameIndex);
                contacts.add(new ContactModel(displayName));
            }

            contactAdapter.updateContacts(contacts);

            if (BuildConfig.DEBUG) {
                Log.d(TAG, "Loaded " + contacts.size() + " contacts for display only.");
            }

        } catch (SecurityException e) {
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Permission not granted for reading contacts.", e);
            }
            showError("Permission required to read contacts.");
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }
    }

    private void showError(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    @Override
    protected void onPause() {
        super.onPause();
        // Clear in-memory contact data when leaving the screen.
        contactAdapter.clear();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        contactAdapter.clear();
    }
}
