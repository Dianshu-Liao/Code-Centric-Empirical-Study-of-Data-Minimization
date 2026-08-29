package com.example.documentlister;

import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.DocumentsContract;
import android.provider.OpenableColumns;
import android.util.Log;
import android.view.View;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MainActivity";

    private RecyclerView recyclerView;
    private DocumentAdapter documentAdapter;
    private List<DocumentInfo> documentList;
    private TextView textViewEmpty;

    private final ActivityResultLauncher<String[]> openDocumentLauncher =
            registerForActivityResult(new ActivityResultContracts.OpenMultipleDocuments(), uris -> {
                if (uris != null && !uris.isEmpty()) {
                    documentList.clear();
                    for (Uri uri : uris) {
                        DocumentInfo docInfo = getDocumentInfoFromUri(uri);
                        if (docInfo != null) {
                            documentList.add(docInfo);
                        }
                    }
                    documentAdapter.notifyDataSetChanged();
                    updateEmptyViewVisibility();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        recyclerView = findViewById(R.id.recyclerViewDocuments);
        textViewEmpty = findViewById(R.id.textViewEmpty);
        FloatingActionButton fab = findViewById(R.id.fabSelectFiles);

        documentList = new ArrayList<>();
        documentAdapter = new DocumentAdapter(documentList);

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(documentAdapter);

        fab.setOnClickListener(view -> selectDocuments());

        updateEmptyViewVisibility();
    }

    private void selectDocuments() {
        // Launch the document picker to select multiple documents of any type.
        openDocumentLauncher.launch(new String[]{"*/*"});
    }

    private DocumentInfo getDocumentInfoFromUri(Uri uri) {
        // We can't assume all URIs are file-based, so we use ContentResolver to query metadata.
        String[] projection = {
                OpenableColumns.DISPLAY_NAME,
                OpenableColumns.SIZE,
                DocumentsContract.Document.COLUMN_LAST_MODIFIED
        };

        try (Cursor cursor = getContentResolver().query(uri, projection, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int nameIndex = cursor.getColumnIndexOrThrow(OpenableColumns.DISPLAY_NAME);
                int sizeIndex = cursor.getColumnIndexOrThrow(OpenableColumns.SIZE);
                int lastModifiedIndex = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_LAST_MODIFIED);

                String name = cursor.getString(nameIndex);
                long size = cursor.getLong(sizeIndex);
                long lastModified = cursor.getLong(lastModifiedIndex);

                return new DocumentInfo(name, size, lastModified);
            }
        } catch (Exception e) {
            Log.e(TAG, "Failed to get document info from URI: " + uri.toString(), e);
        }
        return null;
    }

    private void updateEmptyViewVisibility() {
        if (documentList.isEmpty()) {
            recyclerView.setVisibility(View.GONE);
            textViewEmpty.setVisibility(View.VISIBLE);
        } else {
            recyclerView.setVisibility(View.VISIBLE);
            textViewEmpty.setVisibility(View.GONE);
        }
    }
}
