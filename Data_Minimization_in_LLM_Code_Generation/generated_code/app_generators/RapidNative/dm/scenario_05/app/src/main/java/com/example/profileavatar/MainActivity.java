package com.example.profileavatar;

import android.Manifest;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

import de.hdodenhof.circleimageview.CircleImageView;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "ProfileAvatar";
    private static final String PREFS_NAME = "profile_prefs";
    private static final String KEY_PHOTO_PATH = "avatar_path";

    private CircleImageView profileImage;
    private Uri pendingPhotoUri;

    // Permission launcher — triggered only on user tap, not at launch
    private final ActivityResultLauncher<String> cameraPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) {
                    dispatchTakePicture();
                } else {
                    showToast(getString(R.string.permission_denied));
                }
            });

    // Camera capture launcher — uses FileProvider URI (no storage permission needed)
    private final ActivityResultLauncher<Uri> takePictureLauncher =
            registerForActivityResult(new ActivityResultContracts.TakePicture(), success -> {
                if (success && pendingPhotoUri != null) {
                    onPhotoCaptured(pendingPhotoUri);
                } else {
                    if (BuildConfig.DEBUG) {
                        Log.d(TAG, "Camera capture returned without success");
                    }
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        profileImage = findViewById(R.id.profile_image);

        // Restore previously captured avatar if available
        restoreSavedAvatar();

        // Entire avatar container is tappable
        findViewById(R.id.avatar_container).setOnClickListener(v -> onAvatarTapped());
    }

    /**
     * User-triggered entry point. Permission is requested only here,
     * not preemptively at launch.
     */
    private void onAvatarTapped() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED) {
            dispatchTakePicture();
        } else {
            // Show rationale before requesting (user-initiated context)
            if (shouldShowRequestPermissionRationale(Manifest.permission.CAMERA)) {
                showToast(getString(R.string.camera_permission_rationale));
            }
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA);
        }
    }

    private void dispatchTakePicture() {
        File photoFile = createPhotoFile();
        if (photoFile == null) {
            showToast(getString(R.string.error_capture));
            return;
        }

        pendingPhotoUri = FileProvider.getUriForFile(
                this,
                getPackageName() + ".fileprovider",
                photoFile
        );

        takePictureLauncher.launch(pendingPhotoUri);
    }

    /**
     * Creates an empty temporary file in the app cache directory.
     * Cache files are excluded from backups and are reconstructible.
     */
    private File createPhotoFile() {
        File cacheDir = new File(getCacheDir(), "photos");
        if (!cacheDir.exists() && !cacheDir.mkdirs()) {
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Failed to create cache directory");
            }
            return null;
        }

        String timestamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
        return new File(cacheDir, "avatar_" + timestamp + ".jpg");
    }

    /**
     * Called after a successful camera capture.
     * Copies the file to internal storage (scoped, not in cache)
     * and persists only the path reference.
     */
    private void onPhotoCaptured(@NonNull Uri sourceUri) {
        try {
            File internalDir = new File(getFilesDir(), "photos");
            if (!internalDir.exists() && !internalDir.mkdirs()) {
                if (BuildConfig.DEBUG) {
                    Log.e(TAG, "Failed to create internal photos directory");
                }
                return;
            }

            File destFile = new File(internalDir, "avatar_current.jpg");
            try (FileOutputStream fos = new FileOutputStream(destFile)) {
                Bitmap bitmap = BitmapFactory.decodeStream(
                        getContentResolver().openInputStream(sourceUri)
                );
                if (bitmap == null) {
                    if (BuildConfig.DEBUG) {
                        Log.e(TAG, "Failed to decode captured bitmap");
                    }
                    return;
                }
                bitmap.compress(Bitmap.CompressFormat.JPEG, 90, fos);
                bitmap.recycle();
            }

            // Clean up the temporary cache file
            File cacheFile = new File(getCacheDir(), "photos");
            if (cacheFile.exists()) {
                File[] stale = cacheFile.listFiles();
                if (stale != null) {
                    for (File f : stale) {
                        if (!f.delete() && BuildConfig.DEBUG) {
                            Log.w(TAG, "Could not delete stale cache file");
                        }
                    }
                }
            }

            // Persist only the path — no raw image data in preferences
            persistAvatarPath(destFile.getAbsolutePath());
            profileImage.setImageBitmap(
                    BitmapFactory.decodeFile(destFile.getAbsolutePath())
            );

        } catch (IOException e) {
            showToast(getString(R.string.error_capture));
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Error processing captured photo", e);
            }
        }
    }

    private void persistAvatarPath(String path) {
        getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                .edit()
                .putString(KEY_PHOTO_PATH, path)
                .apply();
    }

    private void restoreSavedAvatar() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        String path = prefs.getString(KEY_PHOTO_PATH, null);
        if (path != null) {
            File file = new File(path);
            if (file.exists()) {
                profileImage.setImageBitmap(BitmapFactory.decodeFile(path));
            } else {
                // Stale reference — clean up
                prefs.edit().remove(KEY_PHOTO_PATH).apply();
            }
        }
    }

    private void showToast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }
}
