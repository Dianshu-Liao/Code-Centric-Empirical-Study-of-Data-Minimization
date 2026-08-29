package com.example.importcontacts;

import android.Manifest;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.os.Bundle;
import android.provider.ContactsContract;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

/**
 * Entry screen. The user taps "Import Contacts", grants the READ_CONTACTS
 * permission (if needed), picks friends from the address book and the
 * selected friends are shown in a list.
 */
public class MainActivity extends AppCompatActivity {

    private static final int REQUEST_READ_CONTACTS = 1001;

    private Button importButton;
    private TextView emptyText;
    private RecyclerView selectedRecycler;

    private final List<Contact> selectedContacts = new ArrayList<>();
    private ContactsAdapter selectedAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        importButton = findViewById(R.id.button_import);
        emptyText = findViewById(R.id.text_empty);
        selectedRecycler = findViewById(R.id.recycler_selected);

        selectedAdapter = new ContactsAdapter(selectedContacts);
        selectedRecycler.setLayoutManager(new LinearLayoutManager(this));
        selectedRecycler.setAdapter(selectedAdapter);

        importButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                checkPermissionAndLoad();
            }
        });

        updateEmptyState();
    }

    private void checkPermissionAndLoad() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS)
                == PackageManager.PERMISSION_GRANTED) {
            loadAndShowContacts();
        } else {
            ActivityCompat.requestPermissions(
                    this,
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
            if (grantResults.length > 0
                    && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                loadAndShowContacts();
            } else {
                Toast.makeText(this,
                        R.string.permission_denied,
                        Toast.LENGTH_LONG).show();
            }
        }
    }

    /**
     * Reads all contacts (with a phone number) from the address book and shows
     * them in a multi-select dialog so the user can pick friends.
     */
    private void loadAndShowContacts() {
        final List<Contact> allContacts = readContacts();

        if (allContacts.isEmpty()) {
            Toast.makeText(this, R.string.no_contacts, Toast.LENGTH_SHORT).show();
            return;
        }

        final String[] names = new String[allContacts.size()];
        final boolean[] checked = new boolean[allContacts.size()];
        for (int i = 0; i < allContacts.size(); i++) {
            Contact c = allContacts.get(i);
            names[i] = c.getName() + "\n" + c.getPhoneNumber();
            checked[i] = false;
        }

        new AlertDialog.Builder(this)
                .setTitle(R.string.select_friends)
                .setMultiChoiceItems(names, checked,
                        (dialog, which, isChecked) -> checked[which] = isChecked)
                .setPositiveButton(R.string.done, (dialog, which) -> {
                    selectedContacts.clear();
                    for (int i = 0; i < allContacts.size(); i++) {
                        if (checked[i]) {
                            Contact c = allContacts.get(i);
                            c.setSelected(true);
                            selectedContacts.add(c);
                        }
                    }
                    selectedAdapter.notifyDataSetChanged();
                    updateEmptyState();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    /**
     * Queries the ContactsContract provider and returns a de-duplicated list
     * of contacts that have at least one phone number.
     */
    private List<Contact> readContacts() {
        List<Contact> contacts = new ArrayList<>();

        String[] projection = new String[]{
                ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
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
                int idIndex = cursor.getColumnIndex(
                        ContactsContract.CommonDataKinds.Phone.CONTACT_ID);
                int nameIndex = cursor.getColumnIndex(
                        ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME);
                int numberIndex = cursor.getColumnIndex(
                        ContactsContract.CommonDataKinds.Phone.NUMBER);

                List<String> seenIds = new ArrayList<>();

                while (cursor.moveToNext()) {
                    String id = cursor.getString(idIndex);
                    if (seenIds.contains(id)) {
                        continue; // keep one phone number per contact
                    }
                    seenIds.add(id);

                    String name = cursor.getString(nameIndex);
                    String number = cursor.getString(numberIndex);
                    if (name == null) {
                        name = getString(R.string.unknown);
                    }
                    if (number == null) {
                        number = "";
                    }
                    contacts.add(new Contact(id, name, number));
                }
            } finally {
                cursor.close();
            }
        }

        return contacts;
    }

    private void updateEmptyState() {
        if (selectedContacts.isEmpty()) {
            emptyText.setVisibility(View.VISIBLE);
            selectedRecycler.setVisibility(View.GONE);
        } else {
            emptyText.setVisibility(View.GONE);
            selectedRecycler.setVisibility(View.VISIBLE);
        }
    }
}
