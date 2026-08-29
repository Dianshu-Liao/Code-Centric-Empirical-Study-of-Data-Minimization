package com.example;

import android.Manifest;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.button.MaterialButton;

/**
 * Main Activity demonstrating Profile Avatar update with strict Data Minimization compliance:
 * 1. On-demand permission strategy: Camera permission requested ONLY when user taps avatar/camera button.
 * 2. Secure FileProvider for private camera Uri generation in app cache.
 * 3. Minimal data retention & guarded debugging logs.
 */
public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MainActivity";

    private ImageView ivAvatar;
    private TextView tvStatus;
    private FrameLayout avatarContainer;
    private MaterialButton btnTakePhoto;
    private MaterialButton btnClearPhoto;

    private AvatarStorageManager storageManager;
    private Uri currentPhotoUri;

    // ActivityResultLauncher for requesting Camera permission on demand
    private final ActivityResultLauncher<String> requestCameraPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (isGranted) {
                    if (BuildConfig.DEBUG) {
                        Log.d(TAG, "Camera permission granted by user action");
                    }
                    launchCameraIntent();
                } else {
                    if (BuildConfig.DEBUG) {
                        Log.w(TAG, "Camera permission denied by user");
                    }
                    Toast.makeText(this, R.string.camera_permission_denied, Toast.LENGTH_SHORT).show();
                }
            });

    // ActivityResultLauncher for capturing photo via Camera contract
    private final ActivityResultLauncher<Uri> takePictureLauncher =
            registerForActivityResult(new ActivityResultContracts.TakePicture(), success -> {
                if (success) {
                    if (BuildConfig.DEBUG) {
                        Log.d(TAG, "Photo captured successfully");
                    }
                    processAndDisplayNewAvatar();
                } else {
                    if (BuildConfig.DEBUG) {
                        Log.d(TAG, "Photo capture cancelled or failed");
                    }
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        storageManager = new AvatarStorageManager(this);

        initViews();
        setupListeners();
        loadExistingAvatar();
    }

    private void initViews() {
        ivAvatar = findViewById(R.id.ivAvatar);
        tvStatus = findViewById(R.id.tvStatus);
        avatarContainer = findViewById(R.id.avatarContainer);
        btnTakePhoto = findViewById(R.id.btnTakePhoto);
        btnClearPhoto = findViewById(R.id.btnClearPhoto);
    }

    private void setupListeners() {
        // User explicitly triggers profile photo capture by tapping avatar or button
        View.OnClickListener captureListener = v -> handleAvatarTap();

        avatarContainer.setOnClickListener(captureListener);
        btnTakePhoto.setOnClickListener(captureListener);

        btnClearPhoto.setOnClickListener(v -> clearAvatar());
    }

    /**
     * Enforces data minimization by delaying permission request until explicit user action.
     */
    private void handleAvatarTap() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED) {
            launchCameraIntent();
        } else {
            // Explicitly tied to user-initiated feature action
            requestCameraPermissionLauncher.launch(Manifest.permission.CAMERA);
        }
    }

    /**
     * Creates temporary Uri and launches camera interface.
     */
    private void launchCameraIntent() {
        currentPhotoUri = storageManager.createTempPhotoUri();
        if (currentPhotoUri != null) {
            takePictureLauncher.launch(currentPhotoUri);
        } else {
            Toast.makeText(this, "Failed to initialize camera cache", Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * Process saved photo bitmap and update UI.
     */
    private void processAndDisplayNewAvatar() {
        boolean saved = storageManager.saveAvatarFromTemp();
        if (saved) {
            Bitmap avatarBitmap = storageManager.loadActiveAvatar();
            if (avatarBitmap != null) {
                ivAvatar.clearColorFilter();
                ivAvatar.setImageBitmap(avatarBitmap);
                tvStatus.setText("Status: Custom Profile Avatar Set");
                Toast.makeText(this, R.string.avatar_updated, Toast.LENGTH_SHORT).show();
            }
        }
    }

    /**
     * Load existing avatar on app launch if present in app private storage.
     */
    private void loadExistingAvatar() {
        Bitmap existingAvatar = storageManager.loadActiveAvatar();
        if (existingAvatar != null) {
            ivAvatar.clearColorFilter();
            ivAvatar.setImageBitmap(existingAvatar);
            tvStatus.setText("Status: Custom Profile Avatar Set");
        } else {
            resetAvatarToDefault();
        }
    }

    /**
     * Remove current avatar and reset to placeholder image.
     */
    private void clearAvatar() {
        storageManager.clearAvatarData();
        resetAvatarToDefault();
        Toast.makeText(this, R.string.avatar_cleared, Toast.LENGTH_SHORT).show();
    }

    private void resetAvatarToDefault() {
        ivAvatar.setImageResource(android.R.drawable.ic_menu_camera);
        ivAvatar.setColorFilter(ContextCompat.getColor(this, android.R.color.darker_gray));
        tvStatus.setText("Status: Standard Avatar (Placeholder)");
    }
}
