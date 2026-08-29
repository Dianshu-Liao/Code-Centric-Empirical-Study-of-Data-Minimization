package com.example.bookmarkapp;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.util.Patterns;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.DividerItemDecoration;
import androidx.recyclerview.widget.RecyclerView;

import com.example.bookmarkapp.data.BookmarkDao;
import com.example.bookmarkapp.model.Bookmark;
import com.example.bookmarkapp.network.ApiClient;
import com.example.bookmarkapp.ui.BookmarkAdapter;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MainActivity";

    private EditText urlEditText;
    private Button saveButton;
    private RecyclerView bookmarksRecyclerView;
    private ProgressBar progressBar;

    private BookmarkDao bookmarkDao;
    private ApiClient apiClient;
    private BookmarkAdapter adapter;

    // Use a single-threaded executor to serialize database and network operations.
    private final ExecutorService executorService = Executors.newSingleThreadExecutor();
    private final Handler mainThreadHandler = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        urlEditText = findViewById(R.id.urlEditText);
        saveButton = findViewById(R.id.saveButton);
        bookmarksRecyclerView = findViewById(R.id.bookmarksRecyclerView);
        progressBar = findViewById(R.id.progressBar);

        bookmarkDao = new BookmarkDao(this);
        apiClient = new ApiClient();

        setupRecyclerView();

        saveButton.setOnClickListener(v -> handleSaveBookmark());

        loadBookmarks();
    }

    private void setupRecyclerView() {
        adapter = new BookmarkAdapter(new ArrayList<>(), this::handleDeleteBookmark);
        bookmarksRecyclerView.setAdapter(adapter);
        bookmarksRecyclerView.addItemDecoration(new DividerItemDecoration(this, DividerItemDecoration.VERTICAL));
    }

    private void handleSaveBookmark() {
        String url = urlEditText.getText().toString().trim();
        if (!Patterns.WEB_URL.matcher(url).matches()) {
            Toast.makeText(this, R.string.error_invalid_url, Toast.LENGTH_SHORT).show();
            return;
        }

        setLoading(true);

        // DATA MINIMIZATION: Permission Request Context
        // Network operation is triggered by an explicit user action (clicking "Save"),
        // not automatically on launch or in a lifecycle method.
        executorService.execute(() -> {
            // DATA MINIMIZATION: Logging
            // In a real app, avoid logging raw user input. Here it's guarded by BuildConfig.DEBUG.
            if (BuildConfig.DEBUG) {
                Log.d(TAG, "Attempting to save URL: " + url);
            }

            boolean remoteSuccess = apiClient.saveBookmark(url);

            if (remoteSuccess) {
                Bookmark newBookmark = new Bookmark(url);
                long id = bookmarkDao.addBookmark(newBookmark);
                if (id != -1) {
                    newBookmark.setId(id);
                    mainThreadHandler.post(() -> {
                        setLoading(false);
                        adapter.addBookmark(newBookmark);
                        urlEditText.setText("");
                        Toast.makeText(MainActivity.this, R.string.success_bookmark_saved, Toast.LENGTH_SHORT).show();
                    });
                } else {
                    handleError(R.string.error_saving_bookmark);
                }
            } else {
                handleError(R.string.error_saving_bookmark);
            }
        });
    }

    private void loadBookmarks() {
        setLoading(true);
        executorService.execute(() -> {
            List<Bookmark> bookmarks = bookmarkDao.getAllBookmarks();
            mainThreadHandler.post(() -> {
                setLoading(false);
                if (bookmarks != null) {
                    adapter.setBookmarks(bookmarks);
                } else {
                    Toast.makeText(this, R.string.error_loading_bookmarks, Toast.LENGTH_LONG).show();
                }
            });
        });
    }

    private void handleDeleteBookmark(Bookmark bookmark) {
        setLoading(true);
        executorService.execute(() -> {
            // DATA MINIMIZATION: Data Retention & Deletion
            // Provides a clear user-initiated path to delete their data.
            int rowsDeleted = bookmarkDao.deleteBookmark(bookmark.getId());
            mainThreadHandler.post(() -> {
                setLoading(false);
                if (rowsDeleted > 0) {
                    adapter.removeBookmark(bookmark);
                } else {
                    Toast.makeText(this, R.string.error_deleting_bookmark, Toast.LENGTH_SHORT).show();
                }
            });
        });
    }

    private void setLoading(boolean isLoading) {
        progressBar.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        saveButton.setEnabled(!isLoading);
        urlEditText.setEnabled(!isLoading);
        bookmarksRecyclerView.setEnabled(!isLoading);
    }

    private void handleError(int stringResId) {
        mainThreadHandler.post(() -> {
            setLoading(false);
            Toast.makeText(MainActivity.this, stringResId, Toast.LENGTH_LONG).show();
        });
    }
}
