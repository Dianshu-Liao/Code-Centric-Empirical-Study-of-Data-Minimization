package com.example.scenario27;

import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.scenario27.data.SearchHistoryRepository;
import com.example.scenario27.model.SearchHistoryItem;

import java.security.GeneralSecurityException;
import java.util.List;

public class MainActivity extends AppCompatActivity {
    private EditText etQuery;
    private EditText etRetentionHours;
    private TextView tvStatus;
    private TextView tvHistory;
    private SearchHistoryRepository repository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        repository = new SearchHistoryRepository(this);
        repository.cleanupExpiredHistory();

        etQuery = findViewById(R.id.etQuery);
        etRetentionHours = findViewById(R.id.etRetentionHours);
        tvStatus = findViewById(R.id.tvStatus);
        tvHistory = findViewById(R.id.tvHistory);

        Button btnSearch = findViewById(R.id.btnSearch);
        Button btnRecent = findViewById(R.id.btnRecent);
        Button btnClear = findViewById(R.id.btnClear);

        btnSearch.setOnClickListener(v -> onSearchClicked());
        btnRecent.setOnClickListener(v -> onLoadRecentClicked());
        btnClear.setOnClickListener(v -> onClearClicked());
    }

    private void onSearchClicked() {
        String query = valueOf(etQuery);
        String ttlHoursStr = valueOf(etRetentionHours);

        if (TextUtils.isEmpty(query)) {
            tvStatus.setText("Status: query is required.");
            return;
        }

        long ttlHours = 24L;
        try {
            ttlHours = Long.parseLong(ttlHoursStr);
        } catch (NumberFormatException ignored) {
        }

        try {
            repository.saveSearchQuery(query, ttlHours);
            etQuery.setText("");
            tvStatus.setText("Status: query cached.");
            renderHistory(repository.loadRecentHistory(10));
        } catch (GeneralSecurityException e) {
            tvStatus.setText("Status: failed to cache query securely.");
        }
    }

    private void onLoadRecentClicked() {
        try {
            List<SearchHistoryItem> history = repository.loadRecentHistory(10);
            renderHistory(history);
            tvStatus.setText("Status: recent history loaded.");
        } catch (GeneralSecurityException e) {
            tvStatus.setText("Status: failed to load history securely.");
        }
    }

    private void onClearClicked() {
        try {
            repository.clearAllHistory();
            tvHistory.setText("");
            tvStatus.setText("Status: history cleared.");
        } catch (GeneralSecurityException e) {
            tvStatus.setText("Status: failed to clear history.");
        }
    }

    private static String valueOf(EditText editText) {
        return editText.getText() == null ? "" : editText.getText().toString().trim();
    }

    private void renderHistory(List<SearchHistoryItem> history) {
        if (history.isEmpty()) {
            tvHistory.setText("No cached history.");
            return;
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < history.size(); i++) {
            SearchHistoryItem item = history.get(i);
            sb.append(i + 1)
                    .append(". ")
                    .append(item.getQuery())
                    .append('\n');
        }
        tvHistory.setText(sb.toString().trim());
    }

    @Override
    protected void onResume() {
        super.onResume();
        repository.cleanupExpiredHistory();
    }
}
