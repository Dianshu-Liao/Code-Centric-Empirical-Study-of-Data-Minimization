package com.example.contactimporter;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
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
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MainActivity";

    private TextView selectedContactTextView;

    // ActivityResultLauncher for the permission request.
    // This avoids centralized "request-all-on-launch" strategies.
    private final ActivityResultLauncher<String> requestPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (isGranted) {
                    // Permission is granted. Continue the action that initiated the request.
                    launchContactPicker();
                } else {
                    // Explain to the user that the feature is unavailable because the
                    // feature requires a permission that the user has denied.
                    Toast.makeText(this, R.string.permission_denied_toast, Toast.LENGTH_SHORT).show();
                }
            });

    // ActivityResultLauncher for the contact picker intent.
    private final ActivityResultLauncher<Intent> pickContactLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    Uri contactUri = result.getData().getData();
                    if (contactUri != null) {
                        displayContactName(contactUri);
                    }
                } else {
                    // Guard log statements to suppress output in production builds.
                    if (BuildConfig.DEBUG) {
                        Log.d(TAG, "Contact selection was cancelled or failed.");
                    }
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        Button importContactsButton = findViewById(R.id.importContactsButton);
        selectedContactTextView = findViewById(R.id.selectedContactTextView);

        // The permission request is explicitly tied to a user-initiated feature.
        importContactsButton.setOnClickListener(v -> handleImportClick());
    }

    private void handleImportClick() {
        // Check for permission before launching the contact picker.
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS) ==
                PackageManager.PERMISSION_GRANTED) {
            // You can use the API that requires the permission.
            launchContactPicker();
        } else {
            // Directly ask for the permission.
            // The registered ActivityResultCallback gets the result of this request.
            requestPermissionLauncher.launch(Manifest.permission.READ_CONTACTS);
        }
    }

    private void launchContactPicker() {
        Intent pickContactIntent = new Intent(Intent.ACTION_PICK, ContactsContract.Contacts.CONTENT_URI);
        pickContactLauncher.launch(pickContactIntent);
    }

    private void displayContactName(Uri contactUri) {
        // Data Minimization: Specify an explicit projection to retrieve only the columns you need.
        // Avoid retrieving entire tables. Here, we only need the contact's display name.
        String[] projection = {ContactsContract.Contacts.DISPLAY_NAME_PRIMARY};

        // Use a try-with-resources statement to ensure the Cursor is automatically closed.
        try (Cursor cursor = getContentResolver().query(contactUri, projection, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int nameIndex = cursor.getColumnIndex(ContactsContract.Contacts.DISPLAY_NAME_PRIMARY);
                if (nameIndex != -1) {
                    String name = cursor.getString(nameIndex);
                    selectedContactTextView.setText(getString(R.string.selected_contact_label, name));

                    // Avoid logging raw user input or PII.
                    if (BuildConfig.DEBUG) {
                        Log.d(TAG, "Successfully selected a contact.");
                    }
                }
            }
        } catch (Exception e) {
            // Avoid logging sensitive details from exceptions in production.
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Error querying contact", e);
            }
            Toast.makeText(this, R.string.contact_selection_failed, Toast.LENGTH_SHORT).show();
        }
    }
}
