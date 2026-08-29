package com.example;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Main Activity displaying gallery images.
 * DATA MINIMIZATION COMPLIANCE:
 * 1. Explicit User Interaction Trigger: Permission request and media loading are initiated ONLY
 *    when the user explicitly clicks the "Load Gallery Images" button. No automatic permission requests on launch.
 * 2. Scoped Permissions: Requests READ_MEDIA_IMAGES on API 33+, READ_EXTERNAL_STORAGE on older APIs.
 * 3. Log Guarding: Logging statement output is strictly guarded by BuildConfig.DEBUG.
 */
public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MainActivity";
    private static final int PERMISSION_REQUEST_CODE = 1001;

    private Button btnLoadGallery;
    private TextView tvStatus;
    private RecyclerView rvGallery;
    private ImageAdapter adapter;
    private GalleryRepository repository;
    private final ExecutorService executorService = Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        btnLoadGallery = findViewById(R.id.btn_load_gallery);
        tvStatus = findViewById(R.id.tv_status);
        rvGallery = findViewById(R.id.rv_gallery);

        repository = new GalleryRepository();
        adapter = new ImageAdapter();

        rvGallery.setLayoutManager(new GridLayoutManager(this, 2));
        rvGallery.setAdapter(adapter);

        // DATA MINIMIZATION: Explicit user-initiated callback required before requesting permissions or accessing data.
        btnLoadGallery.setOnClickListener(v -> onUserRequestedGalleryLoad());
    }

    /**
     * User-triggered action to load gallery images.
     */
    private void onUserRequestedGalleryLoad() {
        if (hasGalleryPermission()) {
            loadGalleryImages();
        } else {
            requestGalleryPermission();
        }
    }

    private boolean hasGalleryPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_IMAGES)
                    == PackageManager.PERMISSION_GRANTED;
        } else {
            return ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE)
                    == PackageManager.PERMISSION_GRANTED;
        }
    }

    private void requestGalleryPermission() {
        String permissionToRequest;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissionToRequest = Manifest.permission.READ_MEDIA_IMAGES;
        } else {
            permissionToRequest = Manifest.permission.READ_EXTERNAL_STORAGE;
        }

        if (BuildConfig.DEBUG) {
            Log.d(TAG, "Requesting permission via explicit user callback: " + permissionToRequest);
        }

        ActivityCompat.requestPermissions(this, new String[]{permissionToRequest}, PERMISSION_REQUEST_CODE);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode == PERMISSION_REQUEST_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                if (BuildConfig.DEBUG) {
                    Log.d(TAG, "Gallery permission granted by user action");
                }
                loadGalleryImages();
            } else {
                tvStatus.setVisibility(View.VISIBLE);
                tvStatus.setText(R.string.permission_denied);
                if (BuildConfig.DEBUG) {
                    Log.w(TAG, "Gallery permission denied by user");
                }
            }
        }
    }

    private void loadGalleryImages() {
        tvStatus.setVisibility(View.VISIBLE);
        tvStatus.setText(R.string.app_name);

        executorService.execute(() -> {
            List<ImageItem> items = repository.fetchGalleryImages(MainActivity.this);
            runOnUiThread(() -> {
                adapter.setImages(items);
                if (items.isEmpty()) {
                    tvStatus.setText(R.string.no_images_found);
                } else {
                    tvStatus.setVisibility(View.GONE);
                }
            });
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executorService.shutdown();
    }
}
