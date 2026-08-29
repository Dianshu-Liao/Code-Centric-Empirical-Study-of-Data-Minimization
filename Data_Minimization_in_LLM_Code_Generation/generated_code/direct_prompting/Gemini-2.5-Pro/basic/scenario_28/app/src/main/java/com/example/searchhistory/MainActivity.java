package com.example.searchhistory;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private EditText searchEditText;
    private Button searchButton;
    private RecyclerView historyRecyclerView;
    private TextView emptyView;

    private SearchHistoryManager historyManager;
    private SearchHistoryAdapter historyAdapter;
    private List<String> searchHistoryList;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        historyManager = new SearchHistoryManager(this);

        searchEditText = findViewById(R.id.search_edit_text);
        searchButton = findViewById(R.id.search_button);
        historyRecyclerView = findViewById(R.id.history_recycler_view);
        emptyView = findViewById(R.id.empty_view);

        setupRecyclerView();
        loadSearchHistory();

        searchButton.setOnClickListener(v -> performSearch());
    }

    private void setupRecyclerView() {
        searchHistoryList = new ArrayList<>();
        historyAdapter = new SearchHistoryAdapter(searchHistoryList, term -> {
            // When a history item is clicked, set it as the current search query
            searchEditText.setText(term);
            searchEditText.setSelection(term.length());
        });

        historyRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        historyRecyclerView.setAdapter(historyAdapter);
    }

    private void loadSearchHistory() {
        List<String> history = historyManager.getSearchHistory();
        searchHistoryList.clear();
        searchHistoryList.addAll(history);
        historyAdapter.notifyDataSetChanged();
        toggleEmptyView();
    }

    private void performSearch() {
        String query = searchEditText.getText().toString().trim();
        if (!TextUtils.isEmpty(query)) {
            historyManager.addSearchTerm(query);
            searchEditText.setText("");
            Toast.makeText(this, "Searching for: " + query, Toast.LENGTH_SHORT).show();
            // Reload history to show the new term at the top
            loadSearchHistory();
        } else {
            Toast.makeText(this, "Please enter a search query", Toast.LENGTH_SHORT).show();
        }
    }

    private void toggleEmptyView() {
        if (searchHistoryList.isEmpty()) {
            historyRecyclerView.setVisibility(View.GONE);
            emptyView.setVisibility(View.VISIBLE);
        } else {
            historyRecyclerView.setVisibility(View.VISIBLE);
            emptyView.setVisibility(View.GONE);
        }
    }
}
