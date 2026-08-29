package com.example.bookmarks.ui;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.example.bookmarks.R;
import com.example.bookmarks.model.Bookmark;
import com.example.bookmarks.network.ApiClient;
import com.example.bookmarks.network.BookmarkApi;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Single-screen bookmark manager: lists remote bookmarks and lets the user
 * add and delete them via the backend REST API.
 */
public class MainActivity extends AppCompatActivity
        implements BookmarkAdapter.OnBookmarkActionListener {

    private BookmarkApi api;
    private BookmarkAdapter adapter;

    private SwipeRefreshLayout swipeRefresh;
    private ProgressBar progressBar;
    private TextView emptyView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        api = ApiClient.getApi();

        RecyclerView recyclerView = findViewById(R.id.recycler_bookmarks);
        swipeRefresh = findViewById(R.id.swipe_refresh);
        progressBar = findViewById(R.id.progress_bar);
        emptyView = findViewById(R.id.text_empty);
        FloatingActionButton fab = findViewById(R.id.fab_add);

        adapter = new BookmarkAdapter(this);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        swipeRefresh.setOnRefreshListener(this::loadBookmarks);
        fab.setOnClickListener(v -> showAddDialog());

        loadBookmarks();
    }

    private void loadBookmarks() {
        showLoading(!swipeRefresh.isRefreshing());
        api.getBookmarks().enqueue(new Callback<List<Bookmark>>() {
            @Override
            public void onResponse(@NonNull Call<List<Bookmark>> call,
                                   @NonNull Response<List<Bookmark>> response) {
                showLoading(false);
                swipeRefresh.setRefreshing(false);
                if (response.isSuccessful() && response.body() != null) {
                    adapter.setBookmarks(response.body());
                    updateEmptyState();
                } else {
                    showError(getString(R.string.error_load));
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<Bookmark>> call, @NonNull Throwable t) {
                showLoading(false);
                swipeRefresh.setRefreshing(false);
                showError(getString(R.string.error_network));
            }
        });
    }

    private void showAddDialog() {
        View dialogView = LayoutInflater.from(this)
                .inflate(R.layout.dialog_add_bookmark, null);
        final EditText titleInput = dialogView.findViewById(R.id.input_title);
        final EditText urlInput = dialogView.findViewById(R.id.input_url);

        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.add_bookmark)
                .setView(dialogView)
                .setPositiveButton(R.string.save, (dialog, which) -> {
                    String title = titleInput.getText().toString().trim();
                    String url = urlInput.getText().toString().trim();
                    if (TextUtils.isEmpty(title) || TextUtils.isEmpty(url)) {
                        showError(getString(R.string.error_empty_fields));
                        return;
                    }
                    createBookmark(new Bookmark(title, url));
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void createBookmark(final Bookmark bookmark) {
        showLoading(true);
        api.createBookmark(bookmark).enqueue(new Callback<Bookmark>() {
            @Override
            public void onResponse(@NonNull Call<Bookmark> call,
                                   @NonNull Response<Bookmark> response) {
                showLoading(false);
                if (response.isSuccessful() && response.body() != null) {
                    adapter.addBookmark(response.body());
                    updateEmptyState();
                    Toast.makeText(MainActivity.this, R.string.saved, Toast.LENGTH_SHORT).show();
                } else {
                    showError(getString(R.string.error_save));
                }
            }

            @Override
            public void onFailure(@NonNull Call<Bookmark> call, @NonNull Throwable t) {
                showLoading(false);
                showError(getString(R.string.error_network));
            }
        });
    }

    @Override
    public void onDelete(final Bookmark bookmark) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.delete_bookmark)
                .setMessage(getString(R.string.delete_confirm, bookmark.getTitle()))
                .setPositiveButton(R.string.delete, (dialog, which) -> performDelete(bookmark))
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void performDelete(final Bookmark bookmark) {
        showLoading(true);
        api.deleteBookmark(bookmark.getId()).enqueue(new Callback<Void>() {
            @Override
            public void onResponse(@NonNull Call<Void> call, @NonNull Response<Void> response) {
                showLoading(false);
                if (response.isSuccessful()) {
                    adapter.removeBookmark(bookmark);
                    updateEmptyState();
                    Toast.makeText(MainActivity.this, R.string.deleted, Toast.LENGTH_SHORT).show();
                } else {
                    showError(getString(R.string.error_delete));
                }
            }

            @Override
            public void onFailure(@NonNull Call<Void> call, @NonNull Throwable t) {
                showLoading(false);
                showError(getString(R.string.error_network));
            }
        });
    }

    @Override
    public void onOpen(Bookmark bookmark) {
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(bookmark.getUrl()));
            startActivity(intent);
        } catch (Exception e) {
            showError(getString(R.string.error_open));
        }
    }

    private void updateEmptyState() {
        emptyView.setVisibility(adapter.getItemCountSafe() == 0 ? View.VISIBLE : View.GONE);
    }

    private void showLoading(boolean loading) {
        progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
    }

    private void showError(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }
}
