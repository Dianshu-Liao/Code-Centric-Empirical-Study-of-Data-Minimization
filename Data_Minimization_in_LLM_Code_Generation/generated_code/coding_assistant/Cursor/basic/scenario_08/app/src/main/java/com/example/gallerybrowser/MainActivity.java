package com.example.gallerybrowser;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity implements ImageAdapter.OnImageClickListener {

    private RecyclerView recyclerView;
    private TextView emptyStateText;
    private final List<Uri> imageUris = new ArrayList<>();
    private ImageAdapter imageAdapter;

    private final ActivityResultLauncher<String> permissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (isGranted) {
                    loadImagesFromGallery();
                } else {
                    showEmptyState(getString(R.string.permission_denied));
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        recyclerView = findViewById(R.id.recyclerViewImages);
        emptyStateText = findViewById(R.id.textEmptyState);

        recyclerView.setLayoutManager(new GridLayoutManager(this, 3));
        imageAdapter = new ImageAdapter(imageUris, this);
        recyclerView.setAdapter(imageAdapter);

        checkPermissionAndLoadImages();
    }

    private void checkPermissionAndLoadImages() {
        String permission = getImageReadPermission();
        if (ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED) {
            loadImagesFromGallery();
        } else {
            permissionLauncher.launch(permission);
        }
    }

    private String getImageReadPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return Manifest.permission.READ_MEDIA_IMAGES;
        }
        return Manifest.permission.READ_EXTERNAL_STORAGE;
    }

    private void loadImagesFromGallery() {
        imageUris.clear();

        Uri collection = MediaStore.Images.Media.EXTERNAL_CONTENT_URI;
        String[] projection = {MediaStore.Images.Media._ID};
        String sortOrder = MediaStore.Images.Media.DATE_ADDED + " DESC";

        try (Cursor cursor = getContentResolver().query(collection, projection, null, null, sortOrder)) {
            if (cursor == null) {
                showEmptyState(getString(R.string.no_images_found));
                return;
            }

            int idColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID);
            while (cursor.moveToNext()) {
                long id = cursor.getLong(idColumn);
                Uri contentUri = Uri.withAppendedPath(collection, String.valueOf(id));
                imageUris.add(contentUri);
            }
        } catch (Exception e) {
            Toast.makeText(this, getString(R.string.load_failed), Toast.LENGTH_SHORT).show();
        }

        if (imageUris.isEmpty()) {
            showEmptyState(getString(R.string.no_images_found));
        } else {
            recyclerView.setVisibility(View.VISIBLE);
            emptyStateText.setVisibility(View.GONE);
            imageAdapter.notifyDataSetChanged();
        }
    }

    private void showEmptyState(@NonNull String message) {
        recyclerView.setVisibility(View.GONE);
        emptyStateText.setVisibility(View.VISIBLE);
        emptyStateText.setText(message);
    }

    @Override
    public void onImageClick(@NonNull Uri imageUri) {
        Intent intent = new Intent(this, ImagePreviewActivity.class);
        intent.putExtra(ImagePreviewActivity.EXTRA_IMAGE_URI, imageUri.toString());
        startActivity(intent);
    }
}
