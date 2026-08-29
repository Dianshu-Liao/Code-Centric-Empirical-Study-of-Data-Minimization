package com.example.documentlister;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.DocumentsContract;
import android.text.format.Formatter;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private final List<DocumentItem> items = new ArrayList<>();
    private DocumentAdapter adapter;
    private TextView emptyView;

    private final ActivityResultLauncher<Intent> openDocumentsLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() != RESULT_OK || result.getData() == null) return;

                Intent data = result.getData();
                List<Uri> uris = new ArrayList<>();

                Uri single = data.getData();
                if (single != null) {
                    uris.add(single);
                } else if (data.getClipData() != null) {
                    for (int i = 0; i < data.getClipData().getItemCount(); i++) {
                        Uri u = data.getClipData().getItemAt(i).getUri();
                        if (u != null) uris.add(u);
                    }
                }

                for (Uri uri : uris) {
                    // Persist permission so metadata can be read later
                    final int takeFlags = data.getFlags()
                            & (Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
                    try {
                        getContentResolver().takePersistableUriPermission(uri, takeFlags);
                    } catch (SecurityException ignored) {
                        // Some providers don't allow persistable permissions; still try to read now.
                    }

                    DocumentItem item = DocumentUtils.readMetadata(getContentResolver(), uri);
                    if (item != null) items.add(item);
                }

                adapter.notifyDataSetChanged();
                updateEmptyState();
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        Button pickButton = findViewById(R.id.btnPick);
        RecyclerView recyclerView = findViewById(R.id.recycler);
        emptyView = findViewById(R.id.txtEmpty);

        adapter = new DocumentAdapter(items, this::formatSize);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        pickButton.setOnClickListener(v -> launchPicker());

        updateEmptyState();
    }

    private void launchPicker() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        intent.addFlags(Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);

        // Hint to show "Documents" UI where possible
        intent.putExtra(DocumentsContract.EXTRA_INITIAL_URI, (Uri) null);

        openDocumentsLauncher.launch(intent);
    }

    private void updateEmptyState() {
        boolean empty = items.isEmpty();
        emptyView.setVisibility(empty ? View.VISIBLE : View.GONE);
    }

    @NonNull
    private String formatSize(long bytes) {
        if (bytes < 0) return "Unknown";
        return Formatter.formatShortFileSize(this, bytes);
    }
}
