package com.example.contactimporter;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.widget.Button;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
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
    private static final int REQUEST_READ_CONTACTS = 1001;

    private final List<ContactItem> selectedContacts = new ArrayList<>();
    private SelectedContactsAdapter adapter;
    private ContactsRepository contactsRepository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        contactsRepository = new ContactsRepository(this);

        RecyclerView recyclerView = findViewById(R.id.recyclerSelectedContacts);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new SelectedContactsAdapter(selectedContacts);
        recyclerView.setAdapter(adapter);

        Button importButton = findViewById(R.id.buttonImportContacts);
        importButton.setOnClickListener(v -> checkPermissionAndImport());
    }

    private void checkPermissionAndImport() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS)
                == PackageManager.PERMISSION_GRANTED) {
            showContactSelectionDialog();
            return;
        }

        ActivityCompat.requestPermissions(
                this,
                new String[]{Manifest.permission.READ_CONTACTS},
                REQUEST_READ_CONTACTS
        );
    }

    private void showContactSelectionDialog() {
        List<ContactItem> allContacts = contactsRepository.getAllContactsWithPhone();
        if (allContacts.isEmpty()) {
            Toast.makeText(this, R.string.no_contacts_found, Toast.LENGTH_SHORT).show();
            return;
        }

        String[] labels = new String[allContacts.size()];
        boolean[] checked = new boolean[allContacts.size()];

        for (int i = 0; i < allContacts.size(); i++) {
            ContactItem item = allContacts.get(i);
            labels[i] = item.getName() + "  (" + item.getPhone() + ")";
        }

        new AlertDialog.Builder(this)
                .setTitle(R.string.select_friends)
                .setMultiChoiceItems(labels, checked, (dialog, which, isChecked) -> checked[which] = isChecked)
                .setPositiveButton(R.string.import_selected, (dialog, which) -> {
                    selectedContacts.clear();
                    for (int i = 0; i < checked.length; i++) {
                        if (checked[i]) {
                            selectedContacts.add(allContacts.get(i));
                        }
                    }
                    adapter.notifyDataSetChanged();

                    if (selectedContacts.isEmpty()) {
                        Toast.makeText(this, R.string.no_friends_selected, Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(
                                this,
                                getString(R.string.import_done, selectedContacts.size()),
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode != REQUEST_READ_CONTACTS) {
            return;
        }

        if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            showContactSelectionDialog();
        } else {
            Toast.makeText(this, R.string.contacts_permission_denied, Toast.LENGTH_SHORT).show();
        }
    }
}
