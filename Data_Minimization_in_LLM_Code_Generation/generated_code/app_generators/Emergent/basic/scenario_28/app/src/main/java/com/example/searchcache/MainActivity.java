package com.example.searchcache;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.content.Context;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;

import java.util.List;

/**
 * Main screen: a search box whose history is cached (in-memory + SQLite) so
 * that previous queries are instantly suggested as the user types, improving
 * the overall search experience.
 */
public class MainActivity extends AppCompatActivity
        implements SearchHistoryAdapter.Listener {

    private static final int SUGGESTION_LIMIT = 25;

    private SearchHistoryRepository repository;
    private SearchHistoryAdapter adapter;

    private EditText searchInput;
    private TextView emptyView;
    private TextView listHeader;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        repository = new SearchHistoryRepository(this);

        searchInput = findViewById(R.id.input_search);
        emptyView = findViewById(R.id.text_empty);
        listHeader = findViewById(R.id.text_list_header);
        MaterialButton searchButton = findViewById(R.id.button_search);
        MaterialButton clearAllButton = findViewById(R.id.button_clear_all);
        RecyclerView recyclerView = findViewById(R.id.recycler_history);

        adapter = new SearchHistoryAdapter(this);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        searchButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                performSearch(searchInput.getText().toString());
            }
        });

        clearAllButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                confirmClearAll();
            }
        });

        // Live filter of cached history as the user types.
        searchInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) { }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                refreshList(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) { }
        });

        // Commit search on keyboard "search"/"done" action.
        searchInput.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override
            public boolean onEditorAction(TextView v, int actionId, KeyEvent event) {
                if (actionId == EditorInfo.IME_ACTION_SEARCH
                        || actionId == EditorInfo.IME_ACTION_DONE) {
                    performSearch(v.getText().toString());
                    return true;
                }
                return false;
            }
        });

        refreshList("");
    }

    private void performSearch(String rawQuery) {
        String query = rawQuery == null ? "" : rawQuery.trim();
        if (TextUtils.isEmpty(query)) {
            Toast.makeText(this, R.string.msg_empty_query, Toast.LENGTH_SHORT).show();
            return;
        }
        repository.saveQuery(query);
        hideKeyboard();
        Toast.makeText(this, getString(R.string.msg_searched, query), Toast.LENGTH_SHORT).show();
        searchInput.setText("");
        refreshList("");
    }

    private void refreshList(String filter) {
        List<SearchHistoryItem> items = repository.search(filter, SUGGESTION_LIMIT);
        adapter.submit(items);

        boolean empty = items.isEmpty();
        emptyView.setVisibility(empty ? View.VISIBLE : View.GONE);

        if (TextUtils.isEmpty(filter == null ? "" : filter.trim())) {
            listHeader.setText(R.string.header_recent);
        } else {
            listHeader.setText(getString(R.string.header_suggestions, filter.trim()));
        }
    }

    private void confirmClearAll() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.dialog_clear_title)
                .setMessage(R.string.dialog_clear_message)
                .setPositiveButton(R.string.action_clear, (dialog, which) -> {
                    repository.clearAll();
                    refreshList(searchInput.getText().toString());
                    Toast.makeText(MainActivity.this,
                            R.string.msg_cleared, Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    private void hideKeyboard() {
        InputMethodManager imm =
                (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null && getCurrentFocus() != null) {
            imm.hideSoftInputFromWindow(getCurrentFocus().getWindowToken(), 0);
        }
    }

    // ----- SearchHistoryAdapter.Listener -----

    @Override
    public void onItemClicked(SearchHistoryItem item) {
        // Tapping a cached entry re-runs that search instantly.
        searchInput.setText(item.getQuery());
        searchInput.setSelection(item.getQuery().length());
        performSearch(item.getQuery());
    }

    @Override
    public void onItemDeleted(SearchHistoryItem item) {
        repository.deleteQuery(item);
        refreshList(searchInput.getText().toString());
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (repository != null) {
            repository.close();
        }
    }
}
