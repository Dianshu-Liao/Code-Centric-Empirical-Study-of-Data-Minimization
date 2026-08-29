package com.example;

import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.DocumentsContract;
import android.provider.OpenableColumns;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

/**
 * Main activity that allows users to pick documents from local storage
 * and displays basic metadata for each selected document file.
 */
public class MainActivity extends AppCompatActivity {

    private final List<DocumentItem> documentList = new ArrayList<>();
    private DocumentAdapter documentAdapter;

    private View layoutEmptyState;
    private RecyclerView recyclerView;
    private TextView tvCount;
    private Button btnClearList;

    private final ActivityResultLauncher<String[]> documentPickerLauncher =
            registerForActivityResult(new ActivityResultContracts.OpenMultipleDocuments(), uris -> {
                if (uris != null && !uris.isEmpty()) {
                    int addedCount = 0;
                    for (Uri uri : uris) {
                        DocumentItem item = queryDocumentMetadata(uri);
                        if (item != null) {
                            documentList.add(item);
                            addedCount++;
                        }
                    }
                    if (addedCount > 0) {
                        documentAdapter.notifyDataSetChanged();
                        updateUiState();
                        Toast.makeText(this, "Added " + addedCount + " document(s)", Toast.LENGTH_SHORT).show();
                    }
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        layoutEmptyState = findViewById(R.id.layout_empty_state);
        recyclerView = findViewById(R.id.recycler_view);
        tvCount = findViewById(R.id.tv_count);
        btnClearList = findViewById(R.id.btn_clear_list);
        Button btnPickDocuments = findViewById(R.id.btn_pick_documents);

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        documentAdapter = new DocumentAdapter(documentList, position -> {
            if (position >= 0 && position < documentList.size()) {
                documentList.remove(position);
                documentAdapter.notifyItemRemoved(position);
                documentAdapter.notifyItemRangeChanged(position, documentList.size() - position);
                updateUiState();
            }
        });
        recyclerView.setAdapter(documentAdapter);

        btnPickDocuments.setOnClickListener(v -> pickDocuments());
        btnClearList.setOnClickListener(v -> clearAllDocuments());

        updateUiState();
    }

    private void pickDocuments() {
        // Open document picker accepting all mime types
        documentPickerLauncher.launch(new String[]{"*/*"});
    }

    private void clearAllDocuments() {
        if (!documentList.isEmpty()) {
            int size = documentList.size();
            documentList.clear();
            documentAdapter.notifyItemRangeRemoved(0, size);
            updateUiState();
            Toast.makeText(this, "Cleared document list", Toast.LENGTH_SHORT).show();
        }
    }

    private void updateUiState() {
        if (documentList.isEmpty()) {
            layoutEmptyState.setVisibility(View.VISIBLE);
            recyclerView.setVisibility(View.GONE);
            tvCount.setVisibility(View.GONE);
            btnClearList.setVisibility(View.GONE);
        } else {
            layoutEmptyState.setVisibility(View.GONE);
            recyclerView.setVisibility(View.VISIBLE);
            tvCount.setVisibility(View.VISIBLE);
            btnClearList.setVisibility(View.VISIBLE);
            tvCount.setText("Selected Documents: " + documentList.size());
        }
    }

    /**
     * Helper method to query ContentResolver for document metadata columns.
     */
    private DocumentItem queryDocumentMetadata(Uri uri) {
        if (uri == null) return null;

        String displayName = "Unknown File";
        long size = 0;
        String mimeType = getContentResolver().getType(uri);
        long lastModified = 0;

        try (Cursor cursor = getContentResolver().query(uri, null, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (nameIndex != -1 && !cursor.isNull(nameIndex)) {
                    displayName = cursor.getString(nameIndex);
                }

                int sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE);
                if (sizeIndex != -1 && !cursor.isNull(sizeIndex)) {
                    size = cursor.getLong(sizeIndex);
                }

                int mimeIndex = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE);
                if (mimeIndex != -1 && !cursor.isNull(mimeIndex)) {
                    mimeType = cursor.getString(mimeIndex);
                }

                int lastModIndex = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED);
                if (lastModIndex != -1 && !cursor.isNull(lastModIndex)) {
                    lastModified = cursor.getLong(lastModIndex);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        return new DocumentItem(uri, displayName, size, mimeType, lastModified);
    }
}
