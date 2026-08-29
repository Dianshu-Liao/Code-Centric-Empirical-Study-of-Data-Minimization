package com.example.documentpicker;

import android.net.Uri;
import android.os.Bundle;
import android.widget.Button;
import android.widget.ListView;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import java.util.List;

public class MainActivity extends AppCompatActivity {

    private DocumentAdapter adapter;
    private TextView emptyView;
    private DocumentRepository repository;

    private final ActivityResultLauncher<String[]> openDocumentsLauncher =
            registerForActivityResult(new ActivityResultContracts.OpenMultipleDocuments(), this::onDocumentsSelected);

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        repository = new DocumentRepository(this);

        Button pickButton = findViewById(R.id.btnPickDocuments);
        ListView listView = findViewById(R.id.listDocuments);
        emptyView = findViewById(R.id.txtEmpty);

        adapter = new DocumentAdapter(this);
        listView.setAdapter(adapter);

        updateEmptyState();

        pickButton.setOnClickListener(v -> openDocumentsLauncher.launch(new String[]{"*/*"}));
    }

    private void onDocumentsSelected(List<Uri> uris) {
        List<DocumentItem> items = repository.loadSelectedDocuments(uris);
        adapter.submitItems(items);
        updateEmptyState();
    }

    private void updateEmptyState() {
        boolean hasItems = adapter != null && adapter.getCount() > 0;
        emptyView.setText(hasItems ? "" : getString(R.string.no_documents));
    }
}
