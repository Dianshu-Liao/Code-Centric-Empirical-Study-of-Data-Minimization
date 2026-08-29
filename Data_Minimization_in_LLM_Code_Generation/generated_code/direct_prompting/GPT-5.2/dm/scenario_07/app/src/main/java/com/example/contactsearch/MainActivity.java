package com.example.contactsearch;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class MainActivity extends AppCompatActivity {

    private EditText queryEditText;
    private Button searchButton;
    private TextView statusTextView;
    private ProgressBar progressBar;
    private RecyclerView recyclerView;

    private ContactAdapter adapter;

    private final ActivityResultLauncher<String> requestReadContactsPermission =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) {
                    runSearch();
                } else {
                    showStatus(getString(R.string.permission_denied));
                    adapter.submitList(java.util.Collections.emptyList());
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        queryEditText = findViewById(R.id.queryEditText);
        searchButton = findViewById(R.id.searchButton);
        statusTextView = findViewById(R.id.statusTextView);
        progressBar = findViewById(R.id.progressBar);
        recyclerView = findViewById(R.id.recyclerView);

        adapter = new ContactAdapter();
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        searchButton.setOnClickListener(v -> onUserInitiatedSearch());

        queryEditText.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { }
            @Override public void afterTextChanged(Editable s) {
                // No automatic permission request or background search here (user-triggered only).
                statusTextView.setText("");
            }
        });

        showStatus(getString(R.string.hint_press_search));
    }

    private void onUserInitiatedSearch() {
        if (hasReadContactsPermission()) {
            runSearch();
        } else {
            // Permission request is explicitly tied to the user pressing Search.
            requestReadContactsPermission.launch(Manifest.permission.READ_CONTACTS);
        }
    }

    private boolean hasReadContactsPermission() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS)
                == PackageManager.PERMISSION_GRANTED;
    }

    private void runSearch() {
        final String q = queryEditText.getText() == null ? "" : queryEditText.getText().toString().trim();

        setLoading(true);
        showStatus("");

        new Thread(() -> {
            List<ContactItem> results;
            try {
                // Data minimization: only name + phone, bounded result size.
                results = ContactsRepository.searchContacts(getContentResolver(), q, 50);
            } catch (Exception e) {
                results = java.util.Collections.emptyList();
            }

            final List<ContactItem> finalResults = results;
            runOnUiThread(() -> {
                setLoading(false);
                adapter.submitList(finalResults);
                if (finalResults.isEmpty()) {
                    showStatus(getString(R.string.no_results));
                } else {
                    showStatus(getString(R.string.results_count, finalResults.size()));
                }
            });
        }).start();
    }

    private void setLoading(boolean loading) {
        progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        searchButton.setEnabled(!loading);
    }

    private void showStatus(@NonNull String msg) {
        statusTextView.setText(msg);
    }
}
