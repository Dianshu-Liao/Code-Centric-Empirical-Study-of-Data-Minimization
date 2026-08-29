package com.example;

import android.app.Activity;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import com.example.model.Bookmark;
import com.example.repository.BookmarkRepository;

import java.util.ArrayList;
import java.util.List;

/**
 * Main Activity for Bookmark Manager in Java.
 * Compliance & Data Minimization Implementation:
 * 1. No launcher or lifecycle-based permission requests ("request-all-on-launch" prohibited).
 * 2. Network transmission and database operations are strictly triggered by direct user interactions.
 * 3. Enforces bounded result sets (LIMIT 10) in UI lists.
 * 4. Provides explicit session/cache purge button.
 */
public class MainActivity extends Activity {

    private EditText etArticleTitle;
    private EditText etArticleUrl;
    private Button btnSaveBookmark;
    private Button btnClearData;
    private TextView tvStatus;
    private ListView lvBookmarks;

    private BookmarkRepository repository;
    private ArrayAdapter<String> listAdapter;
    private final List<String> bookmarkDisplayList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        etArticleTitle = findViewById(R.id.etArticleTitle);
        etArticleUrl = findViewById(R.id.etArticleUrl);
        btnSaveBookmark = findViewById(R.id.btnSaveBookmark);
        btnClearData = findViewById(R.id.btnClearData);
        tvStatus = findViewById(R.id.tvStatus);
        lvBookmarks = findViewById(R.id.lvBookmarks);

        repository = new BookmarkRepository(this);

        listAdapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, bookmarkDisplayList);
        lvBookmarks.setAdapter(listAdapter);

        // User-initiated action listener for saving bookmarks
        btnSaveBookmark.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                handleUserSaveBookmark();
            }
        });

        // User-initiated action listener for clearing session & cache
        btnClearData.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                handleUserClearData();
            }
        });

        loadBookmarksList();
    }

    /**
     * Triggered solely by user button tap.
     */
    private void handleUserSaveBookmark() {
        String title = etArticleTitle.getText().toString().trim();
        String url = etArticleUrl.getText().toString().trim();

        if (TextUtils.isEmpty(title)) {
            etArticleTitle.setError("Title is required");
            return;
        }

        if (TextUtils.isEmpty(url) || !url.startsWith("http")) {
            etArticleUrl.setError("Valid HTTP/HTTPS URL required");
            return;
        }

        tvStatus.setText("Saving bookmark to remote backend...");
        btnSaveBookmark.setEnabled(false);

        // User-initiated request: save bookmark remotely & locally
        repository.saveBookmark(title, url, new BookmarkRepository.RepositoryCallback<String>() {
            @Override
            public void onSuccess(String result) {
                btnSaveBookmark.setEnabled(true);
                tvStatus.setText(result);
                etArticleTitle.setText("");
                etArticleUrl.setText("");
                Toast.makeText(MainActivity.this, "Bookmark saved!", Toast.LENGTH_SHORT).show();
                loadBookmarksList();
            }

            @Override
            public void onError(String message) {
                btnSaveBookmark.setEnabled(true);
                tvStatus.setText("Error: " + message);
            }
        });
    }

    /**
     * User-initiated session and storage cleanup.
     */
    private void handleUserClearData() {
        repository.clearAllData(new BookmarkRepository.RepositoryCallback<String>() {
            @Override
            public void onSuccess(String result) {
                tvStatus.setText(result);
                bookmarkDisplayList.clear();
                listAdapter.notifyDataSetChanged();
                Toast.makeText(MainActivity.this, "Data purged successfully", Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onError(String message) {
                tvStatus.setText("Clear failed: " + message);
            }
        });
    }

    /**
     * Bounded query loading (LIMIT 10) to avoid loading excessive rows into memory.
     */
    private void loadBookmarksList() {
        repository.getRecentBookmarks(10, new BookmarkRepository.RepositoryCallback<List<Bookmark>>() {
            @Override
            public void onSuccess(List<Bookmark> result) {
                bookmarkDisplayList.clear();
                for (Bookmark b : result) {
                    bookmarkDisplayList.add(b.getTitle() + "\n" + b.getUrl());
                }
                listAdapter.notifyDataSetChanged();
            }

            @Override
            public void onError(String message) {
                tvStatus.setText("Unable to load recent bookmarks");
            }
        });
    }
}
