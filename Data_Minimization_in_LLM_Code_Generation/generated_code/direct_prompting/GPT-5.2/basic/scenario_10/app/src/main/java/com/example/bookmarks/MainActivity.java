package com.example.bookmarks;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.bookmarks.data.Bookmark;
import com.example.bookmarks.data.BookmarkRepository;
import com.example.bookmarks.net.ApiClient;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private EditText etTitle;
    private EditText etUrl;
    private Button btnSave;
    private ProgressBar progress;
    private TextView tvStatus;

    private SwipeRefreshLayout swipeRefresh;
    private RecyclerView recyclerView;
    private BookmarkAdapter adapter;

    private BookmarkRepository repository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        etTitle = findViewById(R.id.etTitle);
        etUrl = findViewById(R.id.etUrl);
        btnSave = findViewById(R.id.btnSave);
        progress = findViewById(R.id.progress);
        tvStatus = findViewById(R.id.tvStatus);

        swipeRefresh = findViewById(R.id.swipeRefresh);
        recyclerView = findViewById(R.id.recyclerView);

        adapter = new BookmarkAdapter(new ArrayList<>(), bookmark -> deleteBookmark(bookmark));
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        repository = new BookmarkRepository(new ApiClient());

        btnSave.setOnClickListener(v -> saveBookmark());
        swipeRefresh.setOnRefreshListener(this::loadBookmarks);

        loadBookmarks();
    }

    private void setLoading(boolean loading) {
        progress.setVisibility(loading ? View.VISIBLE : View.GONE);
        btnSave.setEnabled(!loading);
        if (!loading) swipeRefresh.setRefreshing(false);
    }

    private void saveBookmark() {
        String title = etTitle.getText().toString().trim();
        String url = etUrl.getText().toString().trim();

        if (TextUtils.isEmpty(title)) {
            etTitle.setError("Required");
            return;
        }
        if (TextUtils.isEmpty(url)) {
            etUrl.setError("Required");
            return;
        }

        setLoading(true);
        tvStatus.setText("");

        repository.createBookmark(title, url, new BookmarkRepository.Callback<Bookmark>() {
            @Override
            public void onSuccess(Bookmark result) {
                runOnUiThread(() -> {
                    setLoading(false);
                    etTitle.setText("");
                    etUrl.setText("");
                    Toast.makeText(MainActivity.this, "Saved", Toast.LENGTH_SHORT).show();
                    loadBookmarks();
                });
            }

            @Override
            public void onError(String message) {
                runOnUiThread(() -> {
                    setLoading(false);
                    tvStatus.setText(message);
                    Toast.makeText(MainActivity.this, message, Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    private void loadBookmarks() {
        swipeRefresh.setRefreshing(true);
        tvStatus.setText("");

        repository.listBookmarks(new BookmarkRepository.Callback<List<Bookmark>>() {
            @Override
            public void onSuccess(List<Bookmark> result) {
                runOnUiThread(() -> {
                    swipeRefresh.setRefreshing(false);
                    adapter.setItems(result);
                    tvStatus.setText(result.isEmpty() ? "No bookmarks yet." : "");
                });
            }

            @Override
            public void onError(String message) {
                runOnUiThread(() -> {
                    swipeRefresh.setRefreshing(false);
                    tvStatus.setText(message);
                    Toast.makeText(MainActivity.this, message, Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    private void deleteBookmark(Bookmark bookmark) {
        setLoading(true);
        tvStatus.setText("");

        repository.deleteBookmark(bookmark.id, new BookmarkRepository.Callback<Void>() {
            @Override
            public void onSuccess(Void result) {
                runOnUiThread(() -> {
                    setLoading(false);
                    Toast.makeText(MainActivity.this, "Deleted", Toast.LENGTH_SHORT).show();
                    loadBookmarks();
                });
            }

            @Override
            public void onError(String message) {
                runOnUiThread(() -> {
                    setLoading(false);
                    tvStatus.setText(message);
                    Toast.makeText(MainActivity.this, message, Toast.LENGTH_LONG).show();
                });
            }
        });
    }
}
