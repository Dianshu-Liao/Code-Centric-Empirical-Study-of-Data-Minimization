package com.example.contactimport;

import android.app.Activity;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.ContactsContract;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ListView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private static final String[] CONTACT_PROJECTION = new String[] {
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER
    };

    private final List<String> importedContacts = new ArrayList<>();
    private ArrayAdapter<String> importedContactsAdapter;

    private final ActivityResultLauncher<Intent> pickContactLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() != Activity.RESULT_OK) {
                    return;
                }
                Intent data = result.getData();
                if (data == null || data.getData() == null) {
                    Toast.makeText(this, R.string.contact_import_failed, Toast.LENGTH_SHORT).show();
                    return;
                }
                importSelectedContact(data.getData());
            });

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        Button importContactsButton = findViewById(R.id.buttonImportContacts);
        ListView importedContactsListView = findViewById(R.id.listImportedContacts);

        importedContactsAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_list_item_1,
                importedContacts
        );
        importedContactsListView.setAdapter(importedContactsAdapter);

        importContactsButton.setOnClickListener(view -> launchContactPicker());
    }

    private void launchContactPicker() {
        Intent pickContactIntent = new Intent(
                Intent.ACTION_PICK,
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI
        );
        pickContactLauncher.launch(pickContactIntent);
    }

    private void importSelectedContact(Uri contactUri) {
        try (Cursor cursor = getContentResolver().query(
                contactUri,
                CONTACT_PROJECTION,
                null,
                null,
                null
        )) {
            if (cursor == null || !cursor.moveToFirst()) {
                Toast.makeText(this, R.string.contact_import_failed, Toast.LENGTH_SHORT).show();
                return;
            }

            int nameColumnIndex = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME);
            int numberColumnIndex = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER);

            if (nameColumnIndex < 0 || numberColumnIndex < 0) {
                Toast.makeText(this, R.string.contact_import_failed, Toast.LENGTH_SHORT).show();
                return;
            }

            String name = cursor.getString(nameColumnIndex);
            String number = cursor.getString(numberColumnIndex);
            String importedContact = getString(R.string.contact_item_template, name, number);

            if (!importedContacts.contains(importedContact)) {
                importedContacts.add(importedContact);
                importedContactsAdapter.notifyDataSetChanged();
                Toast.makeText(this, R.string.contact_import_success, Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, R.string.contact_already_imported, Toast.LENGTH_SHORT).show();
            }
        } catch (Exception exception) {
            Toast.makeText(this, R.string.contact_import_failed, Toast.LENGTH_SHORT).show();
        }
    }
}
