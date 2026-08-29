package com.example.contactsearch;

import android.Manifest;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.os.Bundle;
import android.provider.ContactsContract;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Displays the device contacts (name + phone number only) and lets the user
 * search through them by name or number.
 */
public class MainActivity extends AppCompatActivity {

    private static final int REQUEST_READ_CONTACTS = 1001;

    private EditText searchInput;
    private RecyclerView recyclerView;
    private TextView emptyView;
    private ContactAdapter adapter;

    private final List<Contact> allContacts = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        searchInput = findViewById(R.id.input_search);
        recyclerView = findViewById(R.id.recycler_contacts);
        emptyView = findViewById(R.id.text_empty);

        adapter = new ContactAdapter();
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        searchInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                filter(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        requestContactsPermission();
    }

    private void requestContactsPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS)
                == PackageManager.PERMISSION_GRANTED) {
            loadContacts();
        } else {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.READ_CONTACTS},
                    REQUEST_READ_CONTACTS);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode,
                                           @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_READ_CONTACTS) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                loadContacts();
            } else {
                Toast.makeText(this, R.string.permission_denied, Toast.LENGTH_LONG).show();
                showEmptyState(true);
            }
        }
    }

    private void loadContacts() {
        allContacts.clear();

        String[] projection = new String[]{
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER
        };

        Cursor cursor = getContentResolver().query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                projection,
                null,
                null,
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " ASC");

        if (cursor != null) {
            try {
                int nameIndex = cursor.getColumnIndex(
                        ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME);
                int numberIndex = cursor.getColumnIndex(
                        ContactsContract.CommonDataKinds.Phone.NUMBER);

                while (cursor.moveToNext()) {
                    String name = nameIndex >= 0 ? cursor.getString(nameIndex) : "";
                    String number = numberIndex >= 0 ? cursor.getString(numberIndex) : "";
                    if (name == null) {
                        name = "";
                    }
                    if (number == null) {
                        number = "";
                    }
                    allContacts.add(new Contact(name, number));
                }
            } finally {
                cursor.close();
            }
        }

        filter(searchInput.getText().toString());
    }

    private void filter(String query) {
        List<Contact> filtered = new ArrayList<>();
        String lowerQuery = query == null ? "" : query.trim().toLowerCase(Locale.getDefault());

        if (lowerQuery.isEmpty()) {
            filtered.addAll(allContacts);
        } else {
            for (Contact contact : allContacts) {
                String name = contact.getName().toLowerCase(Locale.getDefault());
                String number = contact.getPhoneNumber().toLowerCase(Locale.getDefault());
                if (name.contains(lowerQuery) || number.contains(lowerQuery)) {
                    filtered.add(contact);
                }
            }
        }

        adapter.submitList(filtered);
        showEmptyState(filtered.isEmpty());
    }

    private void showEmptyState(boolean isEmpty) {
        emptyView.setVisibility(isEmpty ? View.VISIBLE : View.GONE);
        recyclerView.setVisibility(isEmpty ? View.GONE : View.VISIBLE);
    }
}
