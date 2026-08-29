package com.example.searchhistory;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private SearchHistoryManager historyManager;
    private SearchAdapter adapter;
    private EditText etSearchInput;
    private TextView tvSearchResult;
    private View layoutHistoryContainer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        // Initialize UI components programmatically
        android.widget.LinearLayout rootLayout = new android.widget.LinearLayout(this);
        rootLayout.setOrientation(android.widget.LinearLayout.VERTICAL);
        rootLayout.setPadding(32, 32, 32, 32);

        etSearchInput = new EditText(this);
        etSearchInput.setHint("Search...");
        rootLayout.addView(etSearchInput);

        Button btnSearch = new Button(this);
        btnSearch.setText("Search");
        rootLayout.addView(btnSearch);

        Button btnClearHistory = new Button(this);
        btnClearHistory.setText("Clear Search History");
        rootLayout.addView(btnClearHistory);

        tvSearchResult = new TextView(this);
        tvSearchResult.setPadding(0, 16, 0, 16);
        rootLayout.addView(tvSearchResult);

        RecyclerView rvHistory = new RecyclerView(this);
        rvHistory.setLayoutManager(new LinearLayoutManager(this));
        rootLayout.addView(rvHistory);

        setContentView(rootLayout);

        historyManager = new SearchHistoryManager(this);
        adapter = new SearchAdapter(new SearchAdapter.OnItemClickListener() {
            @Override
            public void onItemClick(String query) {
                etSearchInput.setText(query);
                performSearch(query);
            }

            @Override
            public void onDeleteClick(String query) {
                historyManager.removeSearchQuery(query);
                refreshHistory();
            }
        });
        rvHistory.setAdapter(adapter);

        btnSearch.setOnClickListener(v -> {
            String query = etSearchInput.getText().toString();
            performSearch(query);
        });

        btnClearHistory.setOnClickListener(v -> {
            historyManager.clearHistory();
            refreshHistory();
            Toast.makeText(MainActivity.this, "History cleared", Toast.LENGTH_SHORT).show();
        });

        etSearchInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                refreshHistory();
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        refreshHistory();
    }

    private void performSearch(String query) {
        if (query == null || query.trim().isEmpty()) {
            Toast.makeText(this, "Please enter a query", Toast.LENGTH_SHORT).show();
            return;
        }
        historyManager.addSearchQuery(query);
        tvSearchResult.setText("Showing results for: " + query);
        refreshHistory();
    }

    private void refreshHistory() {
        List<String> history = historyManager.getSearchHistory();
        adapter.setHistory(history);
    }
}
