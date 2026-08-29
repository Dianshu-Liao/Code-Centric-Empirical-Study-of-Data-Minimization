package com.example.documentbrowser;

import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private static final String KEY_SELECTED_URIS = "selected_uris";

    private final List<Uri> selectedUris = new ArrayList<>();
    private DocumentAdapter adapter;
    private TextView emptyStateTextView;

    private final ActivityResultLauncher<String[]> openDocumentsLauncher =
            registerForActivityResult(new ActivityResultContracts.OpenMultipleDocuments(), uris -> {
                selectedUris.clear();
                if (uris != null) {
                    selectedUris.addAll(uris);
                }
                refreshDocumentList();
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        MaterialButton chooseButton = findViewById(R.id.chooseDocumentsButton);
        RecyclerView recyclerView = findViewById(R.id.documentsRecyclerView);
        emptyStateTextView = findViewById(R.id.emptyStateTextView);

        adapter = new DocumentAdapter();
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        chooseButton.setOnClickListener(v -> openDocumentsLauncher.launch(new String[]{"*/*"}));

        if (savedInstanceState != null) {
            ArrayList<Uri> restoredUris = savedInstanceState.getParcelableArrayList(KEY_SELECTED_URIS);
            if (restoredUris != null) {
                selectedUris.clear();
                selectedUris.addAll(restoredUris);
            }
        }
        refreshDocumentList();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putParcelableArrayList(KEY_SELECTED_URIS, new ArrayList<>(selectedUris));
    }

    private void refreshDocumentList() {
        List<DocumentItem> items = new ArrayList<>();
        for (Uri uri : selectedUris) {
            items.add(DocumentMetadataResolver.fromUri(this, uri));
        }
        adapter.submitList(items);

        boolean empty = items.isEmpty();
        emptyStateTextView.setVisibility(empty ? View.VISIBLE : View.GONE);
    }
}
