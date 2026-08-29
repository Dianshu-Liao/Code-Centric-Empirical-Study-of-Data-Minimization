package com.galleryviewer;

import android.Manifest;
import android.app.Activity;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;

/**
 * Handles a single runtime permission request for gallery access.
 * The request is ALWAYS initiated by a user-triggered callback (button click),
 * never from lifecycle methods or on-launch. This satisfies:
 *  - Avoiding centralized "request-all-on-launch" strategies.
 *  - Ensuring each permission request is explicitly tied to a user-initiated feature.
 */
public class PermissionHelper {

    private final Activity activity;
    private final ActivityResultLauncher<String> permissionLauncher;
    private PermissionCallback callback;

    /**
     * Callback invoked after the user responds to the permission dialog.
     */
    public interface PermissionCallback {
        void onPermissionGranted();
        void onPermissionDenied();
    }

    public PermissionHelper(@NonNull Activity activity) {
        this.activity = activity;

        // Register a launcher for a single permission string.
        // This is NOT called at launch — only when the user taps the browse button.
        this.permissionLauncher = activity.registerForActivityResult(
                new ActivityResultContracts.RequestPermission(),
                granted -> {
                    if (granted) {
                        if (callback != null) callback.onPermissionGranted();
                    } else {
                        if (callback != null) callback.onPermissionDenied();
                    }
                }
        );
    }

    /**
     * Checks whether the gallery permission is already granted.
     * Returns true on API < 33 if READ_EXTERNAL_STORAGE is granted.
     */
    public boolean isPermissionGranted() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return ContextCompat.checkSelfPermission(activity,
                    Manifest.permission.READ_MEDIA_IMAGES) == PackageManager.PERMISSION_GRANTED;
        } else {
            return ContextCompat.checkSelfPermission(activity,
                    Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED;
        }
    }

    /**
     * Requests gallery permission. MUST only be called from a user-triggered
     * callback (e.g., button onClick). Never call from onCreate/onResume/onStart.
     */
    public void requestPermission(@NonNull PermissionCallback callback) {
        this.callback = callback;

        String permission;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permission = Manifest.permission.READ_MEDIA_IMAGES;
        } else {
            permission = Manifest.permission.READ_EXTERNAL_STORAGE;
        }

        // If already granted, notify immediately without showing a dialog.
        if (isPermissionGranted()) {
            callback.onPermissionGranted();
            return;
        }

        // Otherwise, launch the system permission dialog.
        permissionLauncher.launch(permission);
    }
}
