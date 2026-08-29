package com.example.searchhistorycache;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class MainActivity extends AppCompatActivity {

    private EditText editSearch;
    private TextView textEmpty;
    private SearchHistoryStore historyStore;
    private SearchHistoryAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        editSearch = findViewById(R.id.editSearch);
        textEmpty = findViewById(R.id.textEmpty);
        Button buttonSearch = findViewById(R.id.buttonSearch);
        Button buttonClear = findViewById(R.id.buttonClear);
        RecyclerView recyclerHistory = findViewById(R.id.recyclerHistory);

        historyStore = new SearchHistoryStore(this);

        adapter = new SearchHistoryAdapter(query -> {
            editSearch.setText(query);
            editSearch.setSelection(query.length());
        });
        recyclerHistory.setLayoutManager(new LinearLayoutManager(this));
        recyclerHistory.setAdapter(adapter);

        buttonSearch.setOnClickListener(v -> performSearch());
        buttonClear.setOnClickListener(v -> {
            historyStore.clearHistory();
            refreshHistory();
        });

        refreshHistory();
    }

    private void performSearch() {
        String query = editSearch.getText().toString().trim();
        if (query.isEmpty()) {
            Toast.makeText(this, getString(R.string.toast_empty_query), Toast.LENGTH_SHORT).show();
            return;
        }

        historyStore.saveSearch(query);
        Toast.makeText(this, getString(R.string.toast_search_done, query), Toast.LENGTH_SHORT).show();
        refreshHistory();
    }

    private void refreshHistory() {
        List<String> values = historyStore.getHistory();
        adapter.submitList(values);
        textEmpty.setVisibility(values.isEmpty() ? TextView.VISIBLE : TextView.GONE);
    }
}
