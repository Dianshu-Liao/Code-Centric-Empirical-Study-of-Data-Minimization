package com.example.doclister;

import android.content.ContentResolver;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "DocLister";
    private static final String STATE_DOCS = "state_docs";

    private final List<DocumentItem> items = new ArrayList<>();
    private DocumentAdapter adapter;
    private TextView emptyView;

    private final ActivityResultLauncher<Intent> openDocumentsLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() != RESULT_OK || result.getData() == null) return;

                Uri uri = result.getData().getData();
                if (uri == null) return;

                // Persist only user-selected URI permission (scoped, revocable).
                final int takeFlags = result.getData().getFlags()
                        & (Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
                try {
                    getContentResolver().takePersistableUriPermission(uri, takeFlags);
                } catch (SecurityException se) {
                    // If persistable permission isn't granted by provider, continue with transient access.
                    if (BuildConfig.DEBUG) Log.w(TAG, "Persistable permission not granted for uri=" + uri, se);
                }

                DocumentItem item = queryMetadataMinimally(uri);
                if (item != null) {
                    items.add(item);
                    adapter.notifyItemInserted(items.size() - 1);
                    updateEmptyState();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        emptyView = findViewById(R.id.emptyText);

        RecyclerView recyclerView = findViewById(R.id.recyclerView);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new DocumentAdapter(items);
        recyclerView.setAdapter(adapter);

        Button pickButton = findViewById(R.id.pickButton);
        pickButton.setOnClickListener(v -> launchPicker());

        if (savedInstanceState != null) {
            ArrayList<DocumentItem> restored = savedInstanceState.getParcelableArrayList(STATE_DOCS);
            if (restored != null) {
                items.clear();
                items.addAll(restored);
                adapter.notifyDataSetChanged();
            }
        }

        updateEmptyState();
    }

    private void launchPicker() {
        // User-initiated action; no "request-all-on-launch" behavior.
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, false);

        // Request only read access; no write access needed for listing metadata.
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        intent.addFlags(Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);

        openDocumentsLauncher.launch(intent);
    }

    private void updateEmptyState() {
        emptyView.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private DocumentItem queryMetadataMinimally(@NonNull Uri uri) {
        ContentResolver cr = getContentResolver();

        // Data minimization: explicit projection; do not query all columns.
        String[] projection = new String[]{
                OpenableColumns.DISPLAY_NAME,
                OpenableColumns.SIZE
        };

        String name = null;
        long size = -1L;

        try (Cursor cursor = cr.query(uri, projection, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (nameIdx >= 0) name = cursor.getString(nameIdx);

                int sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE);
                if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) size = cursor.getLong(sizeIdx);
            }
        } catch (Exception e) {
            if (BuildConfig.DEBUG) Log.w(TAG, "Metadata query failed for uri=" + uri, e);
            return null;
        }

        String mime = cr.getType(uri);
        long lastModified = -1L;
        try {
            // Not all providers support this; keep best-effort and avoid extra queries.
            lastModified = DocumentsContractCompat.getLastModified(cr, uri);
        } catch (Exception ignored) {
            // Intentionally ignore; do not log in release.
        }

        return new DocumentItem(uri.toString(), name, mime, size, lastModified);
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        outState.putParcelableArrayList(STATE_DOCS, new ArrayList<>(items));
        super.onSaveInstanceState(outState);
    }

    static String formatSize(long bytes) {
        if (bytes < 0) return "Unknown";
        if (bytes < 1024) return bytes + " B";
        int exp = (int) (Math.log(bytes) / Math.log(1024));
        String pre = "KMGTPE".charAt(exp - 1) + "i";
        return String.format(java.util.Locale.US, "%.1f %sB", bytes / Math.pow(1024, exp), pre);
    }

    static String formatDate(long millis) {
        if (millis <= 0) return "Unknown";
        return DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(new Date(millis));
    }
}
