package com.contactsapp;

import android.Manifest;
import android.content.ContentResolver;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.ContactsContract;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "ContactsApp";

    private EditText searchInput;
    private ImageButton clearButton;
    private RecyclerView recyclerView;
    private ProgressBar progressBar;
    private TextView emptyView;
    private ContactAdapter adapter;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    private final List<ContactAdapter.ContactEntry> contactList = new ArrayList<>();

    private final ActivityResultLauncher<String> permissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) {
                    performSearch(searchInput.getText().toString());
                } else {
                    if (BuildConfig.DEBUG) {
                        Log.w(TAG, "READ_CONTACTS permission denied by user");
                    }
                    showEmptyState("Permission required to search contacts");
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        searchInput = findViewById(R.id.search_input);
        clearButton = findViewById(R.id.clear_button);
        recyclerView = findViewById(R.id.recycler_view);
        progressBar = findViewById(R.id.progress_bar);
        emptyView = findViewById(R.id.empty_view);

        adapter = new ContactAdapter(contactList);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        // User-initiated search: triggered only by typing, not on launch
        searchInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                clearButton.setVisibility(s.length() > 0 ? View.VISIBLE : View.GONE);
                if (s.length() > 0) {
                    searchContacts(s.toString().trim());
                } else {
                    contactList.clear();
                    adapter.notifyDataSetChanged();
                    emptyView.setVisibility(View.VISIBLE);
                }
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        clearButton.setOnClickListener(v -> {
            searchInput.setText("");
            contactList.clear();
            adapter.notifyDataSetChanged();
            emptyView.setVisibility(View.VISIBLE);
        });

        showEmptyState("Search for a contact by name");
    }

    private void searchContacts(String query) {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS)
                != PackageManager.PERMISSION_GRANTED) {
            // Permission request is tied to a user-initiated feature (typing in search)
            permissionLauncher.launch(Manifest.permission.READ_CONTACTS);
            return;
        }
        performSearch(query);
    }

    private void performSearch(String query) {
        progressBar.setVisibility(View.VISIBLE);
        emptyView.setVisibility(View.GONE);

        executor.execute(() -> {
            List<ContactAdapter.ContactEntry> results = queryContacts(query);

            runOnUiThread(() -> {
                progressBar.setVisibility(View.GONE);
                contactList.clear();
                contactList.addAll(results);
                adapter.notifyDataSetChanged();

                if (contactList.isEmpty()) {
                    showEmptyState("No contacts found for \"" + query + "\"");
                }
            });
        });
    }

    /**
     * Queries the Contacts Provider with explicit projection and selection,
     * minimizing the data retrieved to only DISPLAY_NAME and PHONE_NUMBER.
     */
    @NonNull
    private List<ContactAdapter.ContactEntry> queryContacts(String query) {
        List<ContactAdapter.ContactEntry> results = new ArrayList<>();
        ContentResolver resolver = getContentResolver();

        String selection = ContactsContract.Contacts.DISPLAY_NAME_PRIMARY
                + " LIKE ? AND " + ContactsContract.Contacts.HAS_PHONE_NUMBER + " = 1";
        String[] selectionArgs = new String[]{"%" + query + "%"};
        String sortOrder = ContactsContract.Contacts.DISPLAY_NAME_PRIMARY + " ASC";

        // Explicit projection: retrieve only the columns strictly necessary
        String[] contactProjection = {
                ContactsContract.Contacts._ID,
                ContactsContract.Contacts.DISPLAY_NAME_PRIMARY
        };

        Cursor contactCursor = null;
        Cursor phoneCursor = null;

        try {
            contactCursor = resolver.query(
                    ContactsContract.Contacts.CONTENT_URI,
                    contactProjection,
                    selection,
                    selectionArgs,
                    sortOrder + " LIMIT 50"
            );

            if (contactCursor == null || !contactCursor.moveToFirst()) {
                return results;
            }

            int idIndex = contactCursor.getColumnIndex(ContactsContract.Contacts._ID);
            int nameIndex = contactCursor.getColumnIndex(ContactsContract.Contacts.DISPLAY_NAME_PRIMARY);

            // Explicit projection for phone query: only NUMBER
            String[] phoneProjection = {
                    ContactsContract.CommonDataKinds.Phone.NUMBER
            };

            do {
                String contactId = contactCursor.getString(idIndex);
                String displayName = contactCursor.getString(nameIndex);

                // Query phone numbers with explicit projection and row-limiting predicate
                Uri phoneUri = ContactsContract.CommonDataKinds.Phone.CONTENT_URI;
                String phoneSelection = ContactsContract.CommonDataKinds.Phone.CONTACT_ID + " = ?";
                String[] phoneSelectionArgs = new String[]{contactId};

                phoneCursor = resolver.query(
                        phoneUri,
                        phoneProjection,
                        phoneSelection,
                        phoneSelectionArgs,
                        null
                );

                if (phoneCursor != null && phoneCursor.moveToFirst()) {
                    int numberIndex = phoneCursor.getColumnIndex(
                            ContactsContract.CommonDataKinds.Phone.NUMBER);
                    String phoneNumber = phoneCursor.getString(numberIndex);
                    results.add(new ContactAdapter.ContactEntry(displayName, phoneNumber));
                }

                if (phoneCursor != null) {
                    phoneCursor.close();
                    phoneCursor = null;
                }

            } while (contactCursor.moveToNext());

        } catch (SecurityException e) {
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Security exception accessing contacts", e);
            }
        } finally {
            if (contactCursor != null) {
                contactCursor.close();
            }
            if (phoneCursor != null) {
                phoneCursor.close();
            }
        }

        return results;
    }

    private void showEmptyState(String message) {
        emptyView.setText(message);
        emptyView.setVisibility(View.VISIBLE);
        recyclerView.setVisibility(View.GONE);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdownNow();
    }
}
