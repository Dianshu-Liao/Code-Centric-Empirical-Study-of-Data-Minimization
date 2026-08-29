package com.example.contactpicker;

import android.Manifest;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.os.Bundle;
import android.provider.ContactsContract;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.checkbox.MaterialCheckBox;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textview.MaterialTextView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class MainActivity extends AppCompatActivity
        implements ContactAdapter.OnSelectionChangeListener {

    private static final int PERMISSION_REQUEST_READ_CONTACTS = 100;

    private View layoutEmpty;
    private View layoutContacts;
    private MaterialButton btnImport;
    private MaterialButton btnDone;
    private MaterialCheckBox cbSelectAll;
    private MaterialTextView tvSelectAllLabel;
    private MaterialTextView tvSelectedCount;
    private TextInputEditText etSearch;
    private RecyclerView rvContacts;

    private ContactAdapter adapter;
    private List<Contact> contactList;
    private boolean selectAllMode = true;

    private final ActivityResultLauncher<String> requestPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (isGranted) {
                    loadContacts();
                } else {
                    Toast.makeText(this, R.string.permission_denied, Toast.LENGTH_LONG).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        initViews();
        setupListeners();
    }

    private void initViews() {
        layoutEmpty = findViewById(R.id.layout_empty);
        layoutContacts = findViewById(R.id.layout_contacts);
        btnImport = findViewById(R.id.btn_import);
        btnDone = findViewById(R.id.btn_done);
        cbSelectAll = findViewById(R.id.cb_select_all);
        tvSelectAllLabel = findViewById(R.id.tv_select_all_label);
        tvSelectedCount = findViewById(R.id.tv_selected_count);
        etSearch = findViewById(R.id.et_search);
        rvContacts = findViewById(R.id.rv_contacts);

        rvContacts.setLayoutManager(new LinearLayoutManager(this));
    }

    private void setupListeners() {
        btnImport.setOnClickListener(v -> requestContactsPermission());

        btnDone.setOnClickListener(v -> {
            List<Contact> selected = adapter.getSelectedContacts();
            if (selected.isEmpty()) {
                Toast.makeText(this, "No contacts selected.", Toast.LENGTH_SHORT).show();
            } else {
                StringBuilder sb = new StringBuilder("Imported: ");
                for (int i = 0; i < selected.size(); i++) {
                    if (i > 0) sb.append(", ");
                    sb.append(selected.get(i).getDisplayName());
                    if (i >= 4 && selected.size() > 5) {
                        sb.append(" and ").append(selected.size() - 5).append(" more");
                        break;
                    }
                }
                Toast.makeText(this, sb.toString(), Toast.LENGTH_LONG).show();
                // Handle imported contacts here — e.g. save to local DB or pass back to caller
                finishImport(selected);
            }
        });

        cbSelectAll.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (adapter == null) return;

            if (isChecked) {
                adapter.selectAll();
                tvSelectAllLabel.setText(R.string.deselect_all);
            } else {
                adapter.deselectAll();
                tvSelectAllLabel.setText(R.string.select_all);
            }
        });

        // Prevent checkbox touch from propagating to item click
        cbSelectAll.setOnTouchListener((v, event) -> false);

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (adapter != null) {
                    adapter.getFilter().filter(s);
                }
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
    }

    private void requestContactsPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS)
                == PackageManager.PERMISSION_GRANTED) {
            loadContacts();
        } else if (shouldShowRequestPermissionRationale(Manifest.permission.READ_CONTACTS)) {
            Toast.makeText(this, R.string.permission_rationale, Toast.LENGTH_LONG).show();
            requestPermissionLauncher.launch(Manifest.permission.READ_CONTACTS);
        } else {
            requestPermissionLauncher.launch(Manifest.permission.READ_CONTACTS);
        }
    }

    private void loadContacts() {
        List<Contact> contacts = new ArrayList<>();

        Cursor cursor = getContentResolver().query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                new String[]{
                        ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
                        ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                        ContactsContract.CommonDataKinds.Phone.NUMBER
                },
                null,
                null,
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " ASC"
        );

        if (cursor != null) {
            int idIndex = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.CONTACT_ID);
            int nameIndex = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME);
            int numberIndex = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER);

            while (cursor.moveToNext()) {
                String id = cursor.getString(idIndex);
                String name = cursor.getString(nameIndex);
                String number = cursor.getString(numberIndex);

                Contact contact = new Contact(id, name, number);
                // Avoid duplicates for contacts with multiple numbers — keep the first
                if (!contacts.contains(contact)) {
                    contacts.add(contact);
                }
            }
            cursor.close();
        }

        // Sort alphabetically ignoring case
        Collections.sort(contacts, (a, b) ->
                a.getDisplayName().compareToIgnoreCase(b.getDisplayName()));

        contactList = contacts;
        showContactList(contacts);
    }

    private void showContactList(List<Contact> contacts) {
        adapter = new ContactAdapter(contacts, this);

        layoutEmpty.setVisibility(View.GONE);
        layoutContacts.setVisibility(View.VISIBLE);

        rvContacts.setAdapter(adapter);

        // Reset selection state
        cbSelectAll.setChecked(false);
        tvSelectAllLabel.setText(R.string.select_all);
        tvSelectedCount.setVisibility(View.GONE);
        etSearch.setText("");

        if (contacts.isEmpty()) {
            Toast.makeText(this, R.string.no_contacts, Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onSelectionChanged(int selectedCount) {
        if (selectedCount > 0) {
            tvSelectedCount.setVisibility(View.VISIBLE);
            tvSelectedCount.setText(getString(R.string.contacts_selected, selectedCount));
        } else {
            tvSelectedCount.setVisibility(View.GONE);
        }

        // Sync select-all checkbox without triggering its listener
        if (adapter != null) {
            cbSelectAll.setOnCheckedChangeListener(null);
            cbSelectAll.setChecked(adapter.areAllSelected());
            tvSelectAllLabel.setText(adapter.areAllSelected()
                    ? R.string.deselect_all : R.string.select_all);
            cbSelectAll.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (adapter == null) return;
                if (isChecked) {
                    adapter.selectAll();
                    tvSelectAllLabel.setText(R.string.deselect_all);
                } else {
                    adapter.deselectAll();
                    tvSelectAllLabel.setText(R.string.select_all);
                }
            });
        }
    }

    private void finishImport(List<Contact> selected) {
        // TODO: Save selected contacts to your local database or return to calling activity.
        // For demo purposes, we just show a toast (already done in the click listener).
    }
}
