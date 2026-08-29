package com.example;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.DocumentsContract;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;

import java.util.ArrayList;
import java.util.List;

/**
 * Main Activity listing documents selected from local storage using SAF (Storage Access Framework).
 * Features:
 * - Select documents via system picker (ACTION_OPEN_DOCUMENT).
 * - Extracts and displays basic metadata (display name, size, MIME type, last modified date, URI, flags).
 * - Complies strictly with Data Minimization Guidelines (0 manifest permissions, whitelisted projections, strict SQL builder, log guards, backup exclusions).
 */
public class MainActivity extends AppCompatActivity implements DocumentAdapter.OnDocumentActionListener {

    private static final String TAG = "MainActivity";
    private static final long SEVEN_DAYS_MILLIS = 7L * 24 * 60 * 60 * 1000;

    private DocumentDatabaseHelper dbHelper;
    private DocumentAdapter adapter;
    private LinearLayout emptyView;
    private EditText etSearch;
    private String currentSearchQuery = "";

    // SAF Document Picker Launcher
    private final ActivityResultLauncher<String[]> documentPickerLauncher =
            registerForActivityResult(new ActivityResultContracts.OpenMultipleDocuments(), uris -> {
                if (uris != null && !uris.isEmpty()) {
                    processSelectedUris(uris);
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        dbHelper = new DocumentDatabaseHelper(this);

        // Perform time-based retention policy cleanup on startup
        dbHelper.purgeExpiredDocuments(SEVEN_DAYS_MILLIS);

        setupToolbar();
        setupViews();
        loadDocuments();
    }

    private void setupToolbar() {
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(R.string.title_documents);
        }
    }

    private void setupViews() {
        RecyclerView recyclerView = findViewById(R.id.recycler_view);
        emptyView = findViewById(R.id.empty_view);
        etSearch = findViewById(R.id.et_search);
        ExtendedFloatingActionButton fabSelect = findViewById(R.id.fab_select_documents);

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new DocumentAdapter(this, this);
        recyclerView.setAdapter(adapter);

        fabSelect.setOnClickListener(v -> launchDocumentPicker());

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                currentSearchQuery = s != null ? s.toString() : "";
                loadDocuments();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }

    private void launchDocumentPicker() {
        try {
            // Launch Storage Access Framework document picker for all file types
            documentPickerLauncher.launch(new String[]{"*/*"});
        } catch (Exception e) {
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Failed to launch document picker", e);
            }
            Toast.makeText(this, "Could not open system file picker", Toast.LENGTH_SHORT).show();
        }
    }

    private void processSelectedUris(List<Uri> uris) {
        int processedCount = 0;
        for (Uri uri : uris) {
            if (uri == null) continue;

            // Attempt to take persistable read permission if supported by provider
            try {
                final int takeFlags = Intent.FLAG_GRANT_READ_URI_PERMISSION;
                getContentResolver().takePersistableUriPermission(uri, takeFlags);
            } catch (Exception e) {
                // Ignore if provider doesn't support persistable flags
            }

            DocumentMetadata metadata = DocumentMetadataReader.extractMetadata(this, uri);
            if (metadata != null) {
                dbHelper.insertOrUpdateDocument(metadata);
                processedCount++;
            }
        }

        if (processedCount > 0) {
            Toast.makeText(this, getString(R.string.toast_document_added, processedCount), Toast.LENGTH_SHORT).show();
            loadDocuments();
        }
    }

    private void loadDocuments() {
        List<DocumentMetadata> list = dbHelper.getDocuments(currentSearchQuery, 100);
        adapter.setDocuments(list);

        if (list.isEmpty()) {
            emptyView.setVisibility(View.VISIBLE);
        } else {
            emptyView.setVisibility(View.GONE);
        }
    }

    @Override
    public void onInfoClick(DocumentMetadata document) {
        if (document == null) return;
        showDetailsDialog(document);
    }

    @Override
    public void onDeleteClick(DocumentMetadata document) {
        if (document == null) return;
        dbHelper.deleteDocumentByUri(document.getUriString());
        loadDocuments();
    }

    private void showDetailsDialog(DocumentMetadata doc) {
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_document_detail, null);

        TextView tvName = view.findViewById(R.id.dialog_tv_name);
        TextView tvSize = view.findViewById(R.id.dialog_tv_size);
        TextView tvMime = view.findViewById(R.id.dialog_tv_mime);
        TextView tvLastMod = view.findViewById(R.id.dialog_tv_last_modified);
        TextView tvFlags = view.findViewById(R.id.dialog_tv_flags);
        TextView tvUri = view.findViewById(R.id.dialog_tv_uri);

        tvName.setText(doc.getDisplayName());
        tvSize.setText(doc.getFormattedSize() + " (" + doc.getSizeBytes() + " bytes)");
        tvMime.setText(doc.getMimeType());
        tvLastMod.setText(doc.getFormattedDate());

        StringBuilder flagsBuilder = new StringBuilder();
        int flags = doc.getFlags();
        if ((flags & DocumentsContract.Document.FLAG_SUPPORTS_WRITE) != 0) {
            flagsBuilder.append("SUPPORTS_WRITE ");
        }
        if ((flags & DocumentsContract.Document.FLAG_SUPPORTS_DELETE) != 0) {
            flagsBuilder.append("SUPPORTS_DELETE ");
        }
        if ((flags & DocumentsContract.Document.FLAG_SUPPORTS_RENAME) != 0) {
            flagsBuilder.append("SUPPORTS_RENAME ");
        }
        if ((flags & DocumentsContract.Document.FLAG_VIRTUAL_DOCUMENT) != 0) {
            flagsBuilder.append("VIRTUAL_DOCUMENT ");
        }
        if (flagsBuilder.length() == 0) {
            flagsBuilder.append("READ_ONLY (0x").append(Integer.toHexString(flags)).append(")");
        }

        tvFlags.setText(flagsBuilder.toString().trim());
        tvUri.setText(doc.getUriString());

        new AlertDialog.Builder(this)
                .setView(view)
                .setPositiveButton(R.string.btn_close, (dialog, which) -> dialog.dismiss())
                .show();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_main, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_clear_all) {
            new AlertDialog.Builder(this)
                    .setTitle(R.string.btn_clear_list)
                    .setMessage("Are you sure you want to clear all chosen document metadata records?")
                    .setPositiveButton("Clear", (dialog, which) -> {
                        dbHelper.clearAllDocuments();
                        loadDocuments();
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
            return true;
        } else if (id == R.id.action_purge_expired) {
            int purged = dbHelper.purgeExpiredDocuments(0); // Immediate purge
            Toast.makeText(this, "Purged " + purged + " record(s)", Toast.LENGTH_SHORT).show();
            loadDocuments();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
