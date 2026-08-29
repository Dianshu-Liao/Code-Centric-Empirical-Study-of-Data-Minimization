package com.example;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Main Activity demonstrating contact search with strict Data Minimization compliance.
 * <p>
 * Key compliance features:
 * 1. Permission (READ_CONTACTS) requested strictly upon user action (not on launch).
 * 2. Explicit ContentProvider projection (Name and Phone Number only).
 * 3. Local-only transient processing without PII storage, logging, or transmission.
 */
public class MainActivity extends AppCompatActivity {

    private EditText etSearchQuery;
    private MaterialButton btnSearch;
    private MaterialCardView cardPermissionRationale;
    private MaterialButton btnGrantPermission;
    private TextView tvStatus;
    private ProgressBar progressBar;
    private TextView tvEmptyView;
    private RecyclerView rvContacts;

    private ContactAdapter contactAdapter;
    private ExecutorService executorService;

    // Permission launcher for runtime permission request
    private final ActivityResultLauncher<String> requestPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (isGranted) {
                    cardPermissionRationale.setVisibility(View.GONE);
                    performContactSearch();
                } else {
                    cardPermissionRationale.setVisibility(View.VISIBLE);
                    tvStatus.setText(R.string.permission_denied_msg);
                    Toast.makeText(this, R.string.permission_denied_msg, Toast.LENGTH_SHORT).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        executorService = Executors.newSingleThreadExecutor();

        initViews();
        setupRecyclerView();
        setupListeners();

        // Check permission state to update UI (do NOT request permission on launch)
        checkPermissionStateStateOnly();
    }

    private void initViews() {
        etSearchQuery = findViewById(R.id.etSearchQuery);
        btnSearch = findViewById(R.id.btnSearch);
        cardPermissionRationale = findViewById(R.id.cardPermissionRationale);
        btnGrantPermission = findViewById(R.id.btnGrantPermission);
        tvStatus = findViewById(R.id.tvStatus);
        progressBar = findViewById(R.id.progressBar);
        tvEmptyView = findViewById(R.id.tvEmptyView);
        rvContacts = findViewById(R.id.rvContacts);
    }

    private void setupRecyclerView() {
        contactAdapter = new ContactAdapter();
        rvContacts.setLayoutManager(new LinearLayoutManager(this));
        rvContacts.setAdapter(contactAdapter);
    }

    private void setupListeners() {
        btnSearch.setOnClickListener(v -> onSearchButtonClicked());

        btnGrantPermission.setOnClickListener(v -> requestContactsPermission());

        etSearchQuery.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                onSearchButtonClicked();
                return true;
            }
            return false;
        });
    }

    private void checkPermissionStateStateOnly() {
        if (hasContactsPermission()) {
            cardPermissionRationale.setVisibility(View.GONE);
            tvStatus.setText(R.string.search_prompt);
        } else {
            cardPermissionRationale.setVisibility(View.VISIBLE);
            tvStatus.setText(R.string.grant_permission_title);
        }
    }

    private boolean hasContactsPermission() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS)
                == PackageManager.PERMISSION_GRANTED;
    }

    private void onSearchButtonClicked() {
        if (hasContactsPermission()) {
            cardPermissionRationale.setVisibility(View.GONE);
            performContactSearch();
        } else {
            requestContactsPermission();
        }
    }

    private void requestContactsPermission() {
        requestPermissionLauncher.launch(Manifest.permission.READ_CONTACTS);
    }

    private void performContactSearch() {
        final String query = etSearchQuery.getText() != null ? etSearchQuery.getText().toString() : "";

        progressBar.setVisibility(View.VISIBLE);
        tvEmptyView.setVisibility(View.GONE);
        tvStatus.setText(R.string.search_hint);

        executorService.execute(() -> {
            // Local query with explicit projection and limit
            List<Contact> results = ContactSearchRepository.searchContacts(MainActivity.this, query);

            runOnUiThread(() -> {
                progressBar.setVisibility(View.GONE);
                contactAdapter.setContacts(results);

                if (results.isEmpty()) {
                    tvEmptyView.setVisibility(View.VISIBLE);
                    tvStatus.setText(R.string.no_contacts_found);
                } else {
                    tvEmptyView.setVisibility(View.GONE);
                    tvStatus.setText(getString(R.string.contacts_found_count, results.size()));
                }
            });
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (executorService != null && !executorService.isShutdown()) {
            executorService.shutdown();
        }
    }
}
