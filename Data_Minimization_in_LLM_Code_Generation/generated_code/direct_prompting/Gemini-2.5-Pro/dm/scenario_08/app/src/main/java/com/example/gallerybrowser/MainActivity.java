package com.example.gallerybrowser;

import android.Manifest;
import android.content.ContentUris;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MainActivity";

    private RecyclerView imageRecyclerView;
    private Button loadImagesButton;
    private TextView messageTextView;
    private ImageAdapter imageAdapter;
    private final List<Uri> imageUris = new ArrayList<>();

    // DATA MINIMIZATION:
    // - Avoid centralized "request-all-on-launch" permission strategies.
    // - This launcher is tied to a user-initiated action (button click).
    private final ActivityResultLauncher<String> requestPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (isGranted) {
                    loadImages();
                } else {
                    messageTextView.setText(R.string.permission_denied_message);
                    messageTextView.setVisibility(View.VISIBLE);
                    imageRecyclerView.setVisibility(View.GONE);
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        imageRecyclerView = findViewById(R.id.imageRecyclerView);
        loadImagesButton = findViewById(R.id.loadImagesButton);
        messageTextView = findViewById(R.id.messageTextView);

        setupRecyclerView();

        // DATA MINIMIZATION:
        // - Ensure each permission request is explicitly tied to a user-initiated feature.
        loadImagesButton.setOnClickListener(v -> checkPermissionAndLoadImages());

        messageTextView.setText(R.string.initial_message);
        messageTextView.setVisibility(View.VISIBLE);
    }

    private void setupRecyclerView() {
        imageAdapter = new ImageAdapter(this, imageUris);
        imageRecyclerView.setLayoutManager(new GridLayoutManager(this, 3));
        imageRecyclerView.setAdapter(imageAdapter);
    }

    private void checkPermissionAndLoadImages() {
        String permission;
        // DATA MINIMIZATION:
        // - Request the most specific permission required for the task based on the OS version.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permission = Manifest.permission.READ_MEDIA_IMAGES;
        } else {
            permission = Manifest.permission.READ_EXTERNAL_STORAGE;
        }

        if (ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED) {
            loadImages();
        } else {
            requestPermissionLauncher.launch(permission);
        }
    }

    private void loadImages() {
        messageTextView.setVisibility(View.GONE);
        imageRecyclerView.setVisibility(View.VISIBLE);

        // Perform heavy media query on a background thread.
        ExecutorService executor = Executors.newSingleThreadExecutor();
        executor.execute(() -> {
            List<Uri> loadedUris = new ArrayList<>();
            // DATA MINIMIZATION:
            // - For system ContentProviders, always specify explicit projections.
            // - Avoid retrieving entire tables. Here we only request the ID column.
            String[] projection = {MediaStore.Images.Media._ID};
            // - Apply selection clauses and sorting to restrict rows and order.
            String sortOrder = MediaStore.Images.Media.DATE_ADDED + " DESC";

            try (Cursor cursor = getApplicationContext().getContentResolver().query(
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                    projection,
                    null, // No specific selection criteria, loading all images.
                    null,
                    sortOrder
            )) {
                if (cursor != null) {
                    int idColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID);
                    while (cursor.moveToNext()) {
                        long id = cursor.getLong(idColumn);
                        Uri contentUri = ContentUris.withAppendedId(
                                MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id);
                        loadedUris.add(contentUri);
                    }
                }
            } catch (Exception e) {
                // DATA MINIMIZATION:
                // - Guard log statements to suppress sensitive output in production builds.
                if (BuildConfig.DEBUG) {
                    Log.e(TAG, "Error loading images from MediaStore", e);
                }
            }

            // Update UI on the main thread.
            runOnUiThread(() -> {
                if (loadedUris.isEmpty()) {
                    messageTextView.setText(R.string.no_images_found);
                    messageTextView.setVisibility(View.VISIBLE);
                    imageRecyclerView.setVisibility(View.GONE);
                } else {
                    imageUris.clear();
                    imageUris.addAll(loadedUris);
                    imageAdapter.notifyDataSetChanged();
                }
            });
        });
    }
}
