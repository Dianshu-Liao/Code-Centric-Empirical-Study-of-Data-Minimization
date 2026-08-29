package com.example.bookmarks.ui;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.bookmarks.BuildConfig;
import com.example.bookmarks.R;
import com.example.bookmarks.data.Bookmark;
import com.example.bookmarks.data.BookmarkRepository;
import com.example.bookmarks.data.TokenStore;
import com.example.bookmarks.net.BackendClient;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private EditText titleInput;
    private EditText urlInput;
    private Button saveButton;
    private Button refreshButton;
    private ProgressBar progress;
    private TextView status;

    private RecyclerView recyclerView;
    private BookmarkAdapter adapter;

    private BookmarkRepository repository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        titleInput = findViewById(R.id.titleInput);
        urlInput = findViewById(R.id.urlInput);
        saveButton = findViewById(R.id.saveButton);
        refreshButton = findViewById(R.id.refreshButton);
        progress = findViewById(R.id.progress);
        status = findViewById(R.id.status);

        recyclerView = findViewById(R.id.recyclerView);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new BookmarkAdapter(new ArrayList<>());
        recyclerView.setAdapter(adapter);

        TokenStore tokenStore = new TokenStore(getApplicationContext());
        BackendClient backendClient = new BackendClient(BuildConfig.DEBUG, tokenStore);
        repository = new BookmarkRepository(backendClient);

        saveButton.setOnClickListener(v -> onUserSaveClicked());
        refreshButton.setOnClickListener(v -> onUserRefreshClicked());
    }

    private void onUserSaveClicked() {
        // User-initiated network action; no runtime permissions required.
        String title = safeTrim(titleInput.getText() != null ? titleInput.getText().toString() : "");
        String url = safeTrim(urlInput.getText() != null ? urlInput.getText().toString() : "");

        if (TextUtils.isEmpty(title)) {
            titleInput.setError(getString(R.string.error_required));
            return;
        }
        if (TextUtils.isEmpty(url)) {
            urlInput.setError(getString(R.string.error_required));
            return;
        }
        if (!isLikelyHttpUrl(url)) {
            urlInput.setError(getString(R.string.error_invalid_url));
            return;
        }

        setLoading(true);
        setStatus(getString(R.string.status_saving));

        Bookmark bookmark = new Bookmark(title, url);

        repository.saveBookmark(bookmark, new BookmarkRepository.Callback<Void>() {
            @Override
            public void onSuccess(Void result) {
                runOnUiThread(() -> {
                    setLoading(false);
                    setStatus(getString(R.string.status_saved));
                    // Clear inputs to minimize retention of user input in UI state.
                    titleInput.setText("");
                    urlInput.setText("");
                });
            }

            @Override
            public void onError(@NonNull String message) {
                runOnUiThread(() -> {
                    setLoading(false);
                    setStatus(getString(R.string.status_error_prefix) + message);
                });
            }
        });
    }

    private void onUserRefreshClicked() {
        // User-initiated network action; no runtime permissions required.
        setLoading(true);
        setStatus(getString(R.string.status_loading));

        repository.fetchBookmarks(new BookmarkRepository.Callback<List<Bookmark>>() {
            @Override
            public void onSuccess(List<Bookmark> result) {
                runOnUiThread(() -> {
                    setLoading(false);
                    setStatus(getString(R.string.status_loaded));
                    adapter.setItems(result);
                });
            }

            @Override
            public void onError(@NonNull String message) {
                runOnUiThread(() -> {
                    setLoading(false);
                    setStatus(getString(R.string.status_error_prefix) + message);
                });
            }
        });
    }

    private void setLoading(boolean loading) {
        progress.setVisibility(loading ? View.VISIBLE : View.GONE);
        saveButton.setEnabled(!loading);
        refreshButton.setEnabled(!loading);
    }

    private void setStatus(String s) {
        status.setText(s);
    }

    private static String safeTrim(String s) {
        return s == null ? "" : s.trim();
    }

    private static boolean isLikelyHttpUrl(String url) {
        String u = url.toLowerCase();
        return u.startsWith("http://") || u.startsWith("https://");
    }
}
