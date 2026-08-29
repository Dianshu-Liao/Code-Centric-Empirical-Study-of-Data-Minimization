package com.example.gallerybrowser;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.snackbar.Snackbar;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Single-screen gallery browser.
 *
 * Permission flow (data minimization / no request-all-on-launch):
 *   - NOTHING is requested when the Activity is created.
 *   - The runtime permission is requested ONLY from the user-initiated
 *     "Load gallery" button callback.
 *   - Denials are handled progressively: rationale on first denial, and an
 *     explicit "Open settings" affordance once the system will no longer show
 *     the dialog (canAskAgain == false). The app degrades gracefully instead of
 *     dead-ending.
 */
public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MainActivity";
    private static final int PAGE_SIZE = 60;

    private RecyclerView recyclerView;
    private Button loadButton;
    private TextView statusText;

    private ImageAdapter adapter;
    private ThumbnailLoader thumbnailLoader;
    private ExecutorService queryExecutor;

    private boolean isLoadingPage = false;
    private boolean reachedEnd = false;

    private ActivityResultLauncher<String> permissionLauncher;

    private String requiredPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return Manifest.permission.READ_MEDIA_IMAGES;
        }
        return Manifest.permission.READ_EXTERNAL_STORAGE;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        recyclerView = findViewById(R.id.recycler_view);
        loadButton = findViewById(R.id.load_button);
        statusText = findViewById(R.id.status_text);

        thumbnailLoader = new ThumbnailLoader(getContentResolver());
        queryExecutor = Executors.newSingleThreadExecutor();
        adapter = new ImageAdapter(thumbnailLoader);

        GridLayoutManager layoutManager = new GridLayoutManager(this, 3);
        recyclerView.setLayoutManager(layoutManager);
        recyclerView.setAdapter(adapter);
        recyclerView.setHasFixedSize(true);
        attachPaginationListener(layoutManager);

        // Register the result callback once; it is only *invoked* on user action.
        permissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(),
                this::onPermissionResult);

        // User-initiated trigger — no permission request happens at launch.
        loadButton.setOnClickListener(v -> onLoadGalleryClicked());
    }

    private void onLoadGalleryClicked() {
        String permission = requiredPermission();
        if (ContextCompat.checkSelfPermission(this, permission)
                == PackageManager.PERMISSION_GRANTED) {
            beginLoading();
            return;
        }
        // Explicitly tie the request to this user gesture.
        permissionLauncher.launch(permission);
    }

    private void onPermissionResult(boolean granted) {
        if (granted) {
            beginLoading();
            return;
        }

        boolean canAskAgain = shouldShowRequestPermissionRationale(requiredPermission());
        if (canAskAgain) {
            // First denial: explain the benefit, allow one more user-initiated retry.
            statusText.setText(R.string.permission_rationale);
            statusText.setVisibility(View.VISIBLE);
            Snackbar.make(recyclerView, R.string.permission_rationale, Snackbar.LENGTH_LONG)
                    .setAction(R.string.retry, v -> onLoadGalleryClicked())
                    .show();
        } else {
            // Permanently denied: never dead-end — offer a route to app settings.
            statusText.setText(R.string.permission_blocked);
            statusText.setVisibility(View.VISIBLE);
            Snackbar.make(recyclerView, R.string.permission_blocked, Snackbar.LENGTH_LONG)
                    .setAction(R.string.open_settings, v -> openAppSettings())
                    .show();
        }
    }

    private void openAppSettings() {
        Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
        intent.setData(Uri.fromParts("package", getPackageName(), null));
        startActivity(intent);
    }

    private void beginLoading() {
        statusText.setVisibility(View.GONE);
        loadButton.setVisibility(View.GONE);
        adapter.clear();
        reachedEnd = false;
        loadNextPage();
    }

    private void attachPaginationListener(GridLayoutManager layoutManager) {
        recyclerView.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView rv, int dx, int dy) {
                if (dy <= 0) {
                    return;
                }
                int visible = layoutManager.getChildCount();
                int total = layoutManager.getItemCount();
                int firstVisible = layoutManager.findFirstVisibleItemPosition();
                if (!isLoadingPage && !reachedEnd
                        && (visible + firstVisible) >= total - PAGE_SIZE / 2) {
                    loadNextPage();
                }
            }
        });
    }

    private void loadNextPage() {
        if (isLoadingPage || reachedEnd) {
            return;
        }
        isLoadingPage = true;
        final int offset = adapter.getItemCountLoaded();

        queryExecutor.execute(() -> {
            final List<GalleryImage> page = MediaStoreRepository.queryImages(
                    getContentResolver(), offset, PAGE_SIZE);
            runOnUiThread(() -> {
                if (page.isEmpty()) {
                    reachedEnd = true;
                    if (adapter.getItemCountLoaded() == 0) {
                        statusText.setText(R.string.no_images);
                        statusText.setVisibility(View.VISIBLE);
                    }
                } else {
                    adapter.addPage(page);
                    if (page.size() < PAGE_SIZE) {
                        reachedEnd = true;
                    }
                }
                isLoadingPage = false;
            });
        });

        if (BuildConfig.DEBUG) {
            Log.d(TAG, "Requesting page at offset=" + offset);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (thumbnailLoader != null) {
            thumbnailLoader.shutdown();
        }
        if (queryExecutor != null) {
            queryExecutor.shutdownNow();
        }
    }
}
