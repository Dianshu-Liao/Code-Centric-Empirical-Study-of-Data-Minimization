package com.example.contactsearch;

import android.Manifest;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.os.Bundle;
import android.provider.ContactsContract;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SearchView;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class MainActivity extends AppCompatActivity {
    private final List<ContactItem> allContacts = new ArrayList<>();
    private final ContactAdapter adapter = new ContactAdapter();
    private TextView emptyText;

    private final ActivityResultLauncher<String> requestPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (isGranted) {
                    loadContacts();
                } else {
                    showNoPermissionState();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        RecyclerView recyclerView = findViewById(R.id.recycler_contacts);
        SearchView searchView = findViewById(R.id.search_contacts);
        emptyText = findViewById(R.id.text_empty);

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                filterContacts(query);
                return true;
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                filterContacts(newText);
                return true;
            }
        });

        ensureContactsPermission();
    }

    private void ensureContactsPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS)
                == PackageManager.PERMISSION_GRANTED) {
            loadContacts();
        } else {
            requestPermissionLauncher.launch(Manifest.permission.READ_CONTACTS);
        }
    }

    private void showNoPermissionState() {
        allContacts.clear();
        adapter.submitList(Collections.emptyList());
        emptyText.setText(R.string.permission_required);
        emptyText.setVisibility(TextView.VISIBLE);
    }

    private void loadContacts() {
        allContacts.clear();
        Set<String> dedupeKeys = new HashSet<>();

        String[] projection = new String[] {
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER
        };

        try (Cursor cursor = getContentResolver().query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                projection,
                null,
                null,
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " ASC")) {

            if (cursor != null) {
                int nameIndex = cursor.getColumnIndex(
                        ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME);
                int numberIndex = cursor.getColumnIndex(
                        ContactsContract.CommonDataKinds.Phone.NUMBER);

                while (cursor.moveToNext()) {
                    String name = safeValue(cursor, nameIndex);
                    String number = safeValue(cursor, numberIndex);

                    if (name.isEmpty() || number.isEmpty()) {
                        continue;
                    }

                    String key = name + "|" + number;
                    if (dedupeKeys.add(key)) {
                        allContacts.add(new ContactItem(name, number));
                    }
                }
            }
        }

        allContacts.sort((a, b) -> a.getName().compareToIgnoreCase(b.getName()));
        adapter.submitList(new ArrayList<>(allContacts));
        updateEmptyView(allContacts.isEmpty());
    }

    @NonNull
    private String safeValue(Cursor cursor, int index) {
        if (index < 0) {
            return "";
        }
        String value = cursor.getString(index);
        return value == null ? "" : value.trim();
    }

    private void filterContacts(String query) {
        String term = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        if (term.isEmpty()) {
            adapter.submitList(new ArrayList<>(allContacts));
            updateEmptyView(allContacts.isEmpty());
            return;
        }

        List<ContactItem> filtered = new ArrayList<>();
        for (ContactItem contact : allContacts) {
            if (contact.getName().toLowerCase(Locale.ROOT).contains(term)
                    || contact.getPhoneNumber().toLowerCase(Locale.ROOT).contains(term)) {
                filtered.add(contact);
            }
        }

        adapter.submitList(filtered);
        updateEmptyView(filtered.isEmpty());
    }

    private void updateEmptyView(boolean isEmpty) {
        emptyText.setText(R.string.no_contacts_found);
        emptyText.setVisibility(isEmpty ? TextView.VISIBLE : TextView.GONE);
    }
}
