package com.example;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.provider.ContactsContract;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

/**
 * Main Activity for Importing Contacts adhering to Data Minimization Compliance:
 * - Permission requests are user-initiated via explicit button callbacks (never on launch)
 * - Single contact selection via system picker minimizes scope
 * - Strict projection and query bounding implemented in repository
 * - Guarded log statements to prevent leaking user PII
 */
public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MainActivity";

    private ContactRepository contactRepository;
    private ContactAdapter contactAdapter;

    private TextView tvContactCount;
    private TextView tvEmptyState;
    private Button btnImportSingle;
    private Button btnImportAll;

    // Activity Result Launcher for single contact system picker (Zero broad permission required)
    private final ActivityResultLauncher<Intent> contactPickerLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    Uri contactUri = result.getData().getData();
                    if (contactUri != null) {
                        ContactModel contact = contactRepository.importSingleContactFromUri(contactUri);
                        if (contact != null) {
                            contactAdapter.addContact(contact);
                            updateUIState();
                            Toast.makeText(this, "Imported " + contact.getDisplayName(), Toast.LENGTH_SHORT).show();
                        } else {
                            Toast.makeText(this, "Unable to read selected contact details", Toast.LENGTH_SHORT).show();
                        }
                    }
                }
            });

    // Activity Result Launcher for runtime READ_CONTACTS permission (triggered exclusively by user click)
    private final ActivityResultLauncher<String> requestPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (isGranted) {
                    if (BuildConfig.DEBUG) {
                        Log.d(TAG, "READ_CONTACTS permission granted by user action.");
                    }
                    loadContactsList();
                } else {
                    Toast.makeText(this, "Permission required to import contact list", Toast.LENGTH_SHORT).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        contactRepository = new ContactRepository(this);

        tvContactCount = findViewById(R.id.tvContactCount);
        tvEmptyState = findViewById(R.id.tvEmptyState);
        btnImportSingle = findViewById(R.id.btnImportSingle);
        btnImportAll = findViewById(R.id.btnImportAll);
        RecyclerView recyclerViewContacts = findViewById(R.id.recyclerViewContacts);

        contactAdapter = new ContactAdapter((position, contact) -> {
            contactAdapter.removeContactAt(position);
            updateUIState();
        });

        recyclerViewContacts.setLayoutManager(new LinearLayoutManager(this));
        recyclerViewContacts.setAdapter(contactAdapter);

        // Single contact picker trigger (minimizes data access to chosen item only)
        btnImportSingle.setOnClickListener(v -> launchContactPicker());

        // Full contact list trigger (permission requested strictly upon user-triggered callback)
        btnImportAll.setOnClickListener(v -> handleImportListClick());

        updateUIState();
    }

    /**
     * User-initiated single contact picker.
     * Uses platform-mediated System Picker UI without requesting broad read contacts permissions.
     */
    private void launchContactPicker() {
        Intent intent = new Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI);
        contactPickerLauncher.launch(intent);
    }

    /**
     * User-initiated button callback to import contacts list.
     * Checks/requests READ_CONTACTS permission ONLY on tap.
     */
    private void handleImportListClick() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS)
                == PackageManager.PERMISSION_GRANTED) {
            loadContactsList();
        } else {
            // Permission requested explicitly in context of user clicking "Import List"
            requestPermissionLauncher.launch(Manifest.permission.READ_CONTACTS);
        }
    }

    private void loadContactsList() {
        List<ContactModel> imported = contactRepository.importContactsList();
        contactAdapter.setContacts(imported);
        updateUIState();
        if (imported.isEmpty()) {
            Toast.makeText(this, "No contacts found on device", Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this, "Imported " + imported.size() + " contacts", Toast.LENGTH_SHORT).show();
        }
    }

    private void updateUIState() {
        int count = contactAdapter.getItemCount();
        tvContactCount.setText("Imported Friends (" + count + ")");
        if (count == 0) {
            tvEmptyState.setVisibility(View.VISIBLE);
        } else {
            tvEmptyState.setVisibility(View.GONE);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Clear in-memory references on activity destruction to prevent memory exposure
        if (contactAdapter != null) {
            contactAdapter.setContacts(null);
        }
    }
}
