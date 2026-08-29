package com.galleryviewer;

import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Main gallery browsing screen.
 *
 * Data minimization measures:
 *  - Explicit projection: only _ID and DATA columns are queried from MediaStore.
 *  - Row limiting: LIMIT 200 bounds the result set.
 *  - No EXIF/location/timestamp/display-name columns are retrieved.
 *  - No images are uploaded or transmitted — all processing is local.
 *  - Permission is requested ONLY on user button click (onBrowseClicked),
 *    never in onCreate or any lifecycle callback.
 *  - All log statements are guarded by BuildConfig.DEBUG.
 */
public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MainActivity";

    // Maximum number of images to retrieve in a single query.
    private static final int MAX_IMAGES = 200;

    // Explicit projection: retrieve only the columns needed for display.
    // _ID is required by the content resolver; DATA gives the file path.
    private static final String[] PROJECTION = {
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DATA
    };

    // Selection: only retrieve images (not videos).
    private static final String SELECTION = MediaStore.Images.Media.MIME_TYPE + " LIKE ?";
    private static final String[] SELECTION_ARGS = { "image/%" };

    // Sort order: newest first.
    private static final String SORT_ORDER = MediaStore.Images.Media.DATE_ADDED + " DESC LIMIT " + MAX_IMAGES;

    private PermissionHelper permissionHelper;
    private GalleryAdapter adapter;
    private ExecutorService queryExecutor;

    private RecyclerView recyclerGallery;
    private View emptyState;
    private ProgressBar progress;
    private Button btnBrowse;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Bind views
        recyclerGallery = findViewById(R.id.recycler_gallery);
        emptyState = findViewById(R.id.empty_state);
        progress = findViewById(R.id.progress);
        btnBrowse = findViewById(R.id.btn_browse);

        // Permission helper — request is deferred until user action.
        permissionHelper = new PermissionHelper(this);

        // Executor for running the MediaStore query off the main thread.
        queryExecutor = Executors.newSingleThreadExecutor();

        // RecyclerView setup: 3-column grid
        recyclerGallery.setLayoutManager(new GridLayoutManager(this, 3));
        adapter = new GalleryAdapter(this::onImageClicked);
        recyclerGallery.setAdapter(adapter);

        // Browse button launches the permission flow
        btnBrowse.setOnClickListener(v -> onBrowseClicked());

        // If permission is already granted, load images immediately.
        if (permissionHelper.isPermissionGranted()) {
            loadGalleryImages();
        } else {
            showEmptyState();
            btnBrowse.setVisibility(View.VISIBLE);
        }
    }

    /**
     * User-triggered callback: request gallery permission.
     * NEVER called from onCreate/onResume — ONLY from the button click.
     */
    private void onBrowseClicked() {
        permissionHelper.requestPermission(new PermissionHelper.PermissionCallback() {
            @Override
            public void onPermissionGranted() {
                runOnUiThread(() -> {
                    btnBrowse.setVisibility(View.GONE);
                    loadGalleryImages();
                });
            }

            @Override
            public void onPermissionDenied() {
                if (BuildConfig.DEBUG) {
                    Log.w(TAG, "Gallery permission denied by user");
                }
                runOnUiThread(() -> showEmptyState());
            }
        });
    }

    /**
     * Queries MediaStore.Images with explicit projection and row limiting,
     * then populates the RecyclerView. Runs off the main thread.
     */
    private void loadGalleryImages() {
        progress.setVisibility(View.VISIBLE);
        emptyState.setVisibility(View.GONE);

        queryExecutor.execute(() -> {
            List<String> paths = queryMediaStore();
            runOnUiThread(() -> {
                progress.setVisibility(View.GONE);
                if (paths.isEmpty()) {
                    showEmptyState();
                } else {
                    emptyState.setVisibility(View.GONE);
                    adapter.setImagePaths(paths);
                    recyclerGallery.setVisibility(View.VISIBLE);
                }
            });
        });
    }

    /**
     * Execute the MediaStore query with:
     *  - Explicit projection (only _ID, DATA)
     *  - MIME type filtering
     *  - LIMIT to bound result size
     *  - No EXIF, no location, no display name, no date metadata
     *
     * Returns file paths only — the minimum data required for display.
     */
    @NonNull
    private List<String> queryMediaStore() {
        List<String> paths = new ArrayList<>();

        Uri collection;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            collection = MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL);
        } else {
            collection = MediaStore.Images.Media.EXTERNAL_CONTENT_URI;
        }

        Cursor cursor = null;
        try {
            cursor = getContentResolver().query(
                    collection,
                    PROJECTION,         // Explicit column whitelist
                    SELECTION,          // Filter to images only
                    SELECTION_ARGS,     // Parameterized selection args
                    SORT_ORDER          // ORDER BY + LIMIT
            );

            if (cursor != null) {
                int dataColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATA);
                while (cursor.moveToNext()) {
                    String path = cursor.getString(dataColumn);
                    if (path != null) {
                        paths.add(path);
                    }
                }
            }
        } catch (Exception e) {
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "MediaStore query failed", e);
            }
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }

        return paths;
    }

    /**
     * Handle image click: open the detail activity.
     * The file path is passed via Intent — never logged.
     */
    private void onImageClicked(@NonNull String imagePath) {
        Intent intent = new Intent(this, ImageDetailActivity.class);
        intent.putExtra(ImageDetailActivity.EXTRA_IMAGE_PATH, imagePath);
        startActivity(intent);
    }

    private void showEmptyState() {
        emptyState.setVisibility(View.VISIBLE);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (adapter != null) {
            adapter.shutdown();
        }
        if (queryExecutor != null) {
            queryExecutor.shutdownNow();
        }
    }
}
