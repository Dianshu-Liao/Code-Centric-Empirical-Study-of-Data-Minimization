package com.example.searchhistorycache;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.util.List;

public class MainActivity extends AppCompatActivity {

    private EditText queryEditText;
    private Button searchButton;
    private Button clearButton;
    private TextView statusTextView;
    private ListView historyListView;

    private SearchHistoryStore store;
    private ArrayAdapter<String> adapter;

    private static final int HISTORY_LIMIT = 50;
    private static final long RETENTION_MS = 7L * 24L * 60L * 60L * 1000L; // 7 days

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        queryEditText = findViewById(R.id.queryEditText);
        searchButton = findViewById(R.id.searchButton);
        clearButton = findViewById(R.id.clearButton);
        statusTextView = findViewById(R.id.statusTextView);
        historyListView = findViewById(R.id.historyListView);

        store = new SearchHistoryStore(this);

        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1);
        historyListView.setAdapter(adapter);

        // Cleanup is local-only and time-bounded; run on launch to enforce retention.
        store.purgeExpired(RETENTION_MS);
        refreshHistory();

        searchButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String q = queryEditText.getText() != null ? queryEditText.getText().toString() : "";
                q = q.trim();

                if (TextUtils.isEmpty(q)) {
                    statusTextView.setText(R.string.status_empty_query);
                    return;
                }

                // User-initiated action: store minimal data (query + timestamp), bounded by limit and retention.
                store.upsertQuery(q, HISTORY_LIMIT, RETENTION_MS);

                // Simulated "search" result; do not log raw user input.
                statusTextView.setText(getString(R.string.status_searched));

                queryEditText.setText("");
                refreshHistory();
            }
        });

        clearButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // User-initiated cleanup.
                store.clearAll();
                statusTextView.setText(R.string.status_cleared);
                refreshHistory();
            }
        });

        historyListView.setOnItemClickListener((parent, view, position, id) -> {
            String item = adapter.getItem(position);
            if (!TextUtils.isEmpty(item)) {
                queryEditText.setText(item);
                queryEditText.setSelection(item.length());
            }
        });
    }

    private void refreshHistory() {
        List<String> items = store.getRecentQueries(HISTORY_LIMIT, RETENTION_MS);
        adapter.clear();
        adapter.addAll(items);
        adapter.notifyDataSetChanged();

        statusTextView.setText(getString(R.string.status_history_count, items.size()));
    }
}
