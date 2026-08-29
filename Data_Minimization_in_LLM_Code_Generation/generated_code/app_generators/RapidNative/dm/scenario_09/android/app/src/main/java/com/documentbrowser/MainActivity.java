package com.documentbrowser;

import android.Manifest;
import android.app.Activity;
import android.content.ContentResolver;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.DocumentsContract;
import android.provider.OpenableColumns;
import android.util.Log;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity implements DocumentAdapter.OnDocumentClickListener {

    private static final String TAG = "DocumentBrowser";
    private static final int REQUEST_CODE_PERMISSION = 100;

    private RecyclerView recyclerView;
    private DocumentAdapter adapter;
    private TextView tvEmptyState;
    private List<Document> documentList = new ArrayList<>();

    private final ActivityResultLauncher<Intent> documentPickerLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                    Uri uri = result.getData().getData();
                    if (uri != null) {
                        addDocumentFromUri(uri);
                    }
                }
            }
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        recyclerView = findViewById(R.id.recyclerView);
        tvEmptyState = findViewById(R.id.tvEmptyState);
        FloatingActionButton fabAdd = findViewById(R.id.fabAdd);

        adapter = new DocumentAdapter(this);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        updateEmptyState();

        fabAdd.setOnClickListener(v -> requestPermissionAndPickDocument());
    }

    private void requestPermissionAndPickDocument() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            launchDocumentPicker();
        } else {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE) 
                    != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{Manifest.permission.READ_EXTERNAL_STORAGE}, 
                        REQUEST_CODE_PERMISSION);
            } else {
                launchDocumentPicker();
            }
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, 
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_CODE_PERMISSION) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                launchDocumentPicker();
            } else {
                Toast.makeText(this, "Permission required to browse documents", 
                        Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void launchDocumentPicker() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        documentPickerLauncher.launch(intent);
    }

    private void addDocumentFromUri(Uri uri) {
        Document doc = extractDocumentMetadata(uri);
        if (doc != null) {
            documentList.add(doc);
            adapter.setDocuments(documentList);
            updateEmptyState();
            if (BuildConfig.DEBUG) {
                Log.d(TAG, "Added document: " + doc.getDisplayName());
            }
        }
    }

    private Document extractDocumentMetadata(Uri uri) {
        ContentResolver resolver = getContentResolver();
        
        String[] projection = new String[]{
                OpenableColumns.DISPLAY_NAME,
                OpenableColumns.SIZE
        };

        try (Cursor cursor = resolver.query(uri, projection, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int nameIndex = cursor.getColumnIndexOrThrow(OpenableColumns.DISPLAY_NAME);
                int sizeIndex = cursor.getColumnIndexOrThrow(OpenableColumns.SIZE);

                String displayName = cursor.getString(nameIndex);
                long size = cursor.getLong(sizeIndex);
                String mimeType = resolver.getType(uri);
                long lastModified = System.currentTimeMillis();

                String docId = DocumentsContract.getDocumentId(uri);

                return new Document(docId, displayName, mimeType != null ? mimeType : "unknown/unknown",
                        size, lastModified, uri);
            }
        } catch (Exception e) {
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Error reading document metadata", e);
            }
        }
        return null;
    }

    private void updateEmptyState() {
        if (documentList.isEmpty()) {
            tvEmptyState.setVisibility(View.VISIBLE);
            recyclerView.setVisibility(View.GONE);
        } else {
            tvEmptyState.setVisibility(View.GONE);
            recyclerView.setVisibility(View.VISIBLE);
        }
    }

    @Override
    public void onDocumentClick(Document document) {
        Intent intent = new Intent(Intent.ACTION_VIEW);
        intent.setDataAndType(document.getUri(), document.getMimeType());
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try {
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(this, "No app available to open this file", Toast.LENGTH_SHORT).show();
        }
    }
}