package com.example.documentlister;

import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.DocumentsContract;
import android.provider.OpenableColumns;
import android.util.Log;
import android.widget.Button;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MainActivity";
    private DocumentAdapter documentAdapter;
    private final List<Document> documentList = new ArrayList<>();

    // Data Minimization Compliance:
    // - Using ActivityResultLauncher with ACTION_OPEN_DOCUMENT avoids needing manifest permissions.
    // - The permission to read the file is granted temporarily for the returned URIs only.
    // - This request is explicitly tied to a user action (clicking the "Select Documents" button).
    private final ActivityResultLauncher<String[]> openDocumentLauncher =
            registerForActivityResult(new ActivityResultContracts.OpenMultipleDocuments(), uris -> {
                if (uris != null && !uris.isEmpty()) {
                    documentList.clear();
                    for (Uri uri : uris) {
                        queryDocumentMetadata(uri);
                    }
                    documentAdapter.setDocuments(documentList);
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        Button selectFilesButton = findViewById(R.id.button_select_files);
        RecyclerView recyclerView = findViewById(R.id.recycler_view_documents);

        setupRecyclerView(recyclerView);

        selectFilesButton.setOnClickListener(v -> {
            // Launch the document picker. The user action triggers the file access.
            openDocumentLauncher.launch(new String[]{"*/*"});
        });
    }

    private void setupRecyclerView(RecyclerView recyclerView) {
        documentAdapter = new DocumentAdapter();
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(documentAdapter);
    }

    private void queryDocumentMetadata(Uri uri) {
        // Data Minimization Compliance:
        // - For system ContentProviders, always specify explicit projections.
        // - We are only requesting the columns we strictly need: DISPLAY_NAME, SIZE, and LAST_MODIFIED.
        // - We avoid using a null projection (which is like SELECT *).
        final String[] projection = {
                OpenableColumns.DISPLAY_NAME,
                OpenableColumns.SIZE,
                DocumentsContract.Document.COLUMN_LAST_MODIFIED
        };

        try (Cursor cursor = getContentResolver().query(uri, projection, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                int sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE);
                int modifiedIndex = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED);

                if (nameIndex == -1 || sizeIndex == -1 || modifiedIndex == -1) {
                    // This can happen if the ContentProvider doesn't support these columns.
                    // Log an error but avoid crashing.
                    // Data Minimization Compliance: Guard log statements to suppress output in production.
                    if (BuildConfig.DEBUG) {
                        Log.e(TAG, "One or more required columns not found for URI: " + uri);
                    }
                    return;
                }

                String name = cursor.getString(nameIndex);
                long size = cursor.getLong(sizeIndex);
                long lastModified = cursor.getLong(modifiedIndex);

                documentList.add(new Document(uri, name, size, lastModified));
            }
        } catch (Exception e) {
            // Data Minimization Compliance: Avoid logging raw user data or identifiers in exceptions.
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Failed to query metadata for URI: " + uri, e);
            }
        }
    }
}
