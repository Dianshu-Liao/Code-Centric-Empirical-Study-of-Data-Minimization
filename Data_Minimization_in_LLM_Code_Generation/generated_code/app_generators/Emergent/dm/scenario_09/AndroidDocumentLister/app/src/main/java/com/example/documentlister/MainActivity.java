package com.example.documentlister;

import android.content.ContentResolver;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.DividerItemDecoration;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;

/**
 * Lists documents the user picks from local storage and shows basic metadata.
 *
 * Data-minimization compliance highlights:
 *  - No permissions are declared or requested. File access is delegated to the
 *    Storage Access Framework, which grants a scoped, read-only URI per selection.
 *  - The picker is launched ONLY from a user tap (openDocumentPicker), never from
 *    a launcher/lifecycle context. There is no "request-all-on-launch" behavior.
 *  - The read-URI grant is used transiently; it is intentionally NOT persisted via
 *    takePersistableUriPermission, so no long-lived access is retained after use.
 *  - Only minimal metadata columns are queried (see DocumentMetadataReader).
 *  - No data is stored to SharedPreferences/SQLite/files and nothing is transmitted.
 */
public final class MainActivity extends AppCompatActivity {

    private DocumentAdapter adapter;
    private TextView emptyView;

    // Registered in onCreate; result is only ever produced after a user tap.
    private final ActivityResultLauncher<String[]> openDocumentsLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.OpenMultipleDocuments(),
                    this::onDocumentsPicked);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        emptyView = findViewById(R.id.empty_view);

        adapter = new DocumentAdapter();
        RecyclerView recyclerView = findViewById(R.id.document_list);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.addItemDecoration(
                new DividerItemDecoration(this, DividerItemDecoration.VERTICAL));
        recyclerView.setAdapter(adapter);

        MaterialButton pickButton = findViewById(R.id.pick_button);
        // Permission-relevant action is explicitly tied to a user-initiated tap.
        pickButton.setOnClickListener(v -> openDocumentPicker());
    }

    private void openDocumentPicker() {
        Logger.d("User initiated document selection.");
        // "*/*" lets the user choose any document type; the system picker mediates access.
        openDocumentsLauncher.launch(new String[] {"*/*"});
    }

    private void onDocumentsPicked(@NonNull List<Uri> uris) {
        if (uris.isEmpty()) {
            Logger.d("Document selection cancelled or empty.");
            return;
        }

        ContentResolver resolver = getContentResolver();
        List<DocumentItem> items = new ArrayList<>(uris.size());
        for (Uri uri : uris) {
            DocumentItem item = DocumentMetadataReader.read(resolver, uri);
            if (item != null) {
                items.add(item);
            }
        }

        Logger.d("Loaded metadata for " + items.size() + " document(s).");
        adapter.submit(items);
        updateEmptyState(items.isEmpty());
    }

    private void updateEmptyState(boolean isEmpty) {
        emptyView.setVisibility(isEmpty ? View.VISIBLE : View.GONE);
    }
}
