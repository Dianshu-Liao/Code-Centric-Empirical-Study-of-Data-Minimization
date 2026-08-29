package com.example.searchhistorycache;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private EditText etQuery;
    private Button btnSearch;
    private Button btnClear;
    private ListView lvHistory;

    private SearchHistoryStore store;
    private ArrayAdapter<String> adapter;
    private final List<String> items = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        store = new SearchHistoryStore(this);

        etQuery = findViewById(R.id.etQuery);
        btnSearch = findViewById(R.id.btnSearch);
        btnClear = findViewById(R.id.btnClear);
        lvHistory = findViewById(R.id.lvHistory);

        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, items);
        lvHistory.setAdapter(adapter);

        loadHistory();

        btnSearch.setOnClickListener(v -> performSearch());
        btnClear.setOnClickListener(v -> {
            store.clear();
            loadHistory();
            Toast.makeText(this, R.string.cleared, Toast.LENGTH_SHORT).show();
        });

        etQuery.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override
            public boolean onEditorAction(TextView v, int actionId, KeyEvent event) {
                if (actionId == EditorInfo.IME_ACTION_SEARCH
                        || actionId == EditorInfo.IME_ACTION_DONE
                        || (event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER
                        && event.getAction() == KeyEvent.ACTION_DOWN)) {
                    performSearch();
                    return true;
                }
                return false;
            }
        });

        lvHistory.setOnItemClickListener((parent, view, position, id) -> {
            String q = items.get(position);
            etQuery.setText(q);
            etQuery.setSelection(q.length());
        });

        lvHistory.setOnItemLongClickListener((parent, view, position, id) -> {
            String q = items.get(position);
            store.remove(q);
            loadHistory();
            Toast.makeText(this, getString(R.string.removed, q), Toast.LENGTH_SHORT).show();
            return true;
        });
    }

    private void performSearch() {
        String q = etQuery.getText().toString().trim();
        if (TextUtils.isEmpty(q)) {
            Toast.makeText(this, R.string.enter_query, Toast.LENGTH_SHORT).show();
            return;
        }

        store.add(q);
        loadHistory();

        // Placeholder for actual search action; caching history improves UX by quick recall.
        Toast.makeText(this, getString(R.string.searched, q), Toast.LENGTH_SHORT).show();
    }

    private void loadHistory() {
        items.clear();
        items.addAll(store.getAll());
        adapter.notifyDataSetChanged();

        View empty = findViewById(R.id.tvEmpty);
        empty.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
    }
}
