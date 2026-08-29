package com.example;

import android.Manifest;
import android.content.ContentResolver;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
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

public class MainActivity extends AppCompatActivity {

    private static final int PERMISSION_REQUEST_READ_CONTACTS = 101;

    private Button btnImportContacts;
    private RecyclerView rvContacts;
    private TextView tvEmptyState;

    private ContactAdapter adapter;
    private List<Contact> importedContactsList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        btnImportContacts = findViewById(R.id.btn_import_contacts);
        rvContacts = findViewById(R.id.rv_contacts);
        tvEmptyState = findViewById(R.id.tv_empty_state);

        rvContacts.setLayoutManager(new LinearLayoutManager(this));
        adapter = new ContactAdapter(importedContactsList, false, null);
        rvContacts.setAdapter(adapter);

        btnImportContacts.setOnClickListener(v -> checkPermissionAndPickContacts());
    }

    private void checkPermissionAndPickContacts() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(
                    this,
                    new String[]{Manifest.permission.READ_CONTACTS},
                    PERMISSION_REQUEST_READ_CONTACTS
            );
        } else {
            showContactSelectionDialog();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PERMISSION_REQUEST_READ_CONTACTS) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                showContactSelectionDialog();
            } else {
                Toast.makeText(this, "Permission to access contacts was denied.", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void showContactSelectionDialog() {
        List<Contact> allContacts = loadContactsFromDevice();

        if (allContacts.isEmpty()) {
            Toast.makeText(this, "No contacts found on device.", Toast.LENGTH_SHORT).show();
            return;
        }

        View dialogView = getLayoutInflater().inflate(R.layout.activity_main, null);
        Button dialogBtn = dialogView.findViewById(R.id.btn_import_contacts);
        TextView titleTv = dialogView.findViewById(R.id.tv_title);
        TextView emptyTv = dialogView.findViewById(R.id.tv_empty_state);
        RecyclerView dialogRv = dialogView.findViewById(R.id.rv_contacts);

        titleTv.setText("Select Friends to Import");
        dialogBtn.setText("Confirm Selection");
        emptyTv.setVisibility(View.GONE);
        dialogRv.setVisibility(View.VISIBLE);
        dialogRv.setLayoutManager(new LinearLayoutManager(this));

        List<Contact> selectedContacts = new ArrayList<>();
        ContactAdapter dialogAdapter = new ContactAdapter(allContacts, true, (contact, isChecked) -> {
            if (isChecked) {
                if (!selectedContacts.contains(contact)) {
                    selectedContacts.add(contact);
                }
            } else {
                selectedContacts.remove(contact);
            }
        });

        dialogRv.setAdapter(dialogAdapter);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setView(dialogView)
                .create();

        dialogBtn.setOnClickListener(v -> {
            importedContactsList.clear();
            importedContactsList.addAll(selectedContacts);
            adapter.updateContacts(importedContactsList);

            if (importedContactsList.isEmpty()) {
                tvEmptyState.setVisibility(View.VISIBLE);
                rvContacts.setVisibility(View.GONE);
            } else {
                tvEmptyState.setVisibility(View.GONE);
                rvContacts.setVisibility(View.VISIBLE);
            }

            Toast.makeText(MainActivity.this, "Imported " + selectedContacts.size() + " contact(s).", Toast.LENGTH_SHORT).show();
            dialog.dismiss();
        });

        dialog.show();
    }

    private List<Contact> loadContactsFromDevice() {
        List<Contact> contacts = new ArrayList<>();
        ContentResolver contentResolver = getContentResolver();

        Cursor cursor = contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                new String[]{
                        ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
                        ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                        ContactsContract.CommonDataKinds.Phone.NUMBER,
                        ContactsContract.CommonDataKinds.Phone.PHOTO_URI
                },
                null,
                null,
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " ASC"
        );

        if (cursor != null) {
            int idIndex = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.CONTACT_ID);
            int nameIndex = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME);
            int numberIndex = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER);
            int photoIndex = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.PHOTO_URI);

            while (cursor.moveToNext()) {
                String id = idIndex != -1 ? cursor.getString(idIndex) : "";
                String name = nameIndex != -1 ? cursor.getString(nameIndex) : "Unknown";
                String number = numberIndex != -1 ? cursor.getString(numberIndex) : "";
                String photoUriStr = photoIndex != -1 ? cursor.getString(photoIndex) : null;
                Uri photoUri = photoUriStr != null ? Uri.parse(photoUriStr) : null;

                contacts.add(new Contact(id, name, number, photoUri));
            }
            cursor.close();
        }

        return contacts;
    }
}
