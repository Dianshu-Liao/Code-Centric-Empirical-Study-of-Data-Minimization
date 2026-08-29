package com.example.contactsearcher;

import android.Manifest;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.ContactsContract;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.contactsearcher.adapter.ContactsAdapter;
import com.example.contactsearcher.model.Contact;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {

    private ContactsAdapter contactsAdapter;
    private RecyclerView recyclerView;
    private TextView emptyView;
    private ExecutorService executorService;

    private final ActivityResultLauncher<String> requestPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (isGranted) {
                    loadContacts();
                } else {
                    Toast.makeText(this, "Permission denied to read contacts", Toast.LENGTH_SHORT).show();
                    updateUiWithContacts(new ArrayList<>());
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        recyclerView = findViewById(R.id.contactsRecyclerView);
        emptyView = findViewById(R.id.emptyView);
        Button loadContactsButton = findViewById(R.id.loadContactsButton);

        setupRecyclerView();

        // The permission request is tied to this user-initiated action.
        loadContactsButton.setOnClickListener(v -> checkPermissionAndLoadContacts());

        // Show the initial empty state message.
        updateUiWithContacts(new ArrayList<>());
    }

    private void setupRecyclerView() {
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        contactsAdapter = new ContactsAdapter();
        recyclerView.setAdapter(contactsAdapter);
    }

    private void checkPermissionAndLoadContacts() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED) {
            loadContacts();
        } else {
            // Request permission. The result is handled by the ActivityResultLauncher.
            requestPermissionLauncher.launch(Manifest.permission.READ_CONTACTS);
        }
    }

    private void loadContacts() {
        if (executorService == null) {
            executorService = Executors.newSingleThreadExecutor();
        }
        Handler handler = new Handler(Looper.getMainLooper());

        // Perform the query on a background thread.
        executorService.execute(() -> {
            List<Contact> contacts = fetchContacts();
            // Post the result back to the main thread to update the UI.
            handler.post(() -> updateUiWithContacts(contacts));
        });
    }

    private List<Contact> fetchContacts() {
        List<Contact> contacts = new ArrayList<>();

        // Define the minimal projection to retrieve only the necessary data.
        String[] projection = {
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER
        };

        // Apply a selection clause to restrict rows to only those with a phone number.
        String selection = ContactsContract.CommonDataKinds.Phone.NUMBER + " IS NOT NULL";

        // Use try-with-resources to ensure the cursor is closed automatically.
        try (Cursor cursor = getContentResolver().query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                projection,
                selection,
                null,
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " ASC"
        )) {
            if (cursor != null) {
                int nameIndex = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME);
                int numberIndex = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER);

                while (cursor.moveToNext()) {
                    String name = cursor.getString(nameIndex);
                    String number = cursor.getString(numberIndex);
                    contacts.add(new Contact(name, number));
                }
            }
        } catch (Exception e) {
            // Avoid logging sensitive data in production.
            // In a real app, you might log a generic error message to a crash reporting tool.
        }
        return contacts;
    }

    private void updateUiWithContacts(List<Contact> contacts) {
        contactsAdapter.setContacts(contacts);
        if (contacts.isEmpty()) {
            recyclerView.setVisibility(View.GONE);
            emptyView.setVisibility(View.VISIBLE);
        } else {
            recyclerView.setVisibility(View.VISIBLE);
            emptyView.setVisibility(View.GONE);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Shut down the executor service to avoid memory leaks.
        if (executorService != null) {
            executorService.shutdown();
        }
    }
}
