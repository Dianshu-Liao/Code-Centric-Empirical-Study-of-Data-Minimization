package com.example.documentlister;

import android.content.ClipData;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

/**
 * Main screen. Lets the user pick one or more documents from local
 * storage using the Storage Access Framework and lists each chosen
 * file together with its basic metadata.
 */
public class MainActivity extends AppCompatActivity {

    private final List<DocumentInfo> documents = new ArrayList<>();
    private DocumentAdapter adapter;
    private TextView emptyView;

    private final ActivityResultLauncher<Intent> pickDocumentsLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.StartActivityForResult(),
                    result -> {
                        if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                            handlePickResult(result.getData());
                        }
                    });

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        emptyView = findViewById(R.id.text_empty);

        RecyclerView recyclerView = findViewById(R.id.recycler_documents);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new DocumentAdapter(this, documents);
        recyclerView.setAdapter(adapter);

        Button pickButton = findViewById(R.id.button_pick);
        pickButton.setOnClickListener(v -> launchDocumentPicker());

        updateEmptyState();
    }

    private void launchDocumentPicker() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        pickDocumentsLauncher.launch(intent);
    }

    private void handlePickResult(Intent data) {
        List<Uri> uris = new ArrayList<>();

        ClipData clipData = data.getClipData();
        if (clipData != null) {
            for (int i = 0; i < clipData.getItemCount(); i++) {
                uris.add(clipData.getItemAt(i).getUri());
            }
        } else if (data.getData() != null) {
            uris.add(data.getData());
        }

        for (Uri uri : uris) {
            DocumentInfo info = FileUtils.readDocumentInfo(getContentResolver(), uri);
            documents.add(info);
        }

        adapter.notifyDataSetChanged();
        updateEmptyState();
    }

    private void updateEmptyState() {
        emptyView.setVisibility(documents.isEmpty() ? View.VISIBLE : View.GONE);
    }
}
