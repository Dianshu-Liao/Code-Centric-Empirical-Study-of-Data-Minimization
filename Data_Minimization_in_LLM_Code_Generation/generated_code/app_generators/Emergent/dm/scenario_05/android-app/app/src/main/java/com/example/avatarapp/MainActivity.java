package com.example.avatarapp;

import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.activity.result.ActivityResult;
import androidx.activity.result.ActivityResultCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;

import java.io.File;
import java.io.IOException;

/**
 * MainActivity: user taps the avatar placeholder to capture a new photo via
 * the system camera app. The photo is written into app-private storage using
 * a scoped FileProvider URI.
 *
 * Data minimization highlights:
 *  - No CAMERA runtime permission requested; capture delegated to camera app.
 *  - Photo stored only in app-private files dir (no external storage).
 *  - Only the avatar file path is persisted in SharedPreferences; no other
 *    identifiers, tokens or PII are stored.
 *  - Log statements are guarded by BuildConfig.DEBUG so they are stripped
 *    from release builds.
 *  - Camera launch is strictly user-initiated (onClick), not on lifecycle.
 */
public class MainActivity extends AppCompatActivity {

    private static final String TAG = "AvatarApp";
    private static final String PREFS_NAME = "avatar_prefs";
    private static final String KEY_AVATAR_FILENAME = "avatar_filename";
    private static final String AVATAR_FILE_NAME = "avatar.jpg";

    private ImageView avatarView;
    private Uri pendingCaptureUri;

    private final ActivityResultLauncher<Uri> takePictureLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.TakePicture(),
                    new ActivityResultCallback<Boolean>() {
                        @Override
                        public void onActivityResult(Boolean success) {
                            if (Boolean.TRUE.equals(success) && pendingCaptureUri != null) {
                                onAvatarCaptured();
                            } else {
                                if (BuildConfig.DEBUG) {
                                    Log.d(TAG, "Capture cancelled or failed.");
                                }
                            }
                            pendingCaptureUri = null;
                        }
                    });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        avatarView = findViewById(R.id.avatar_image);
        avatarView.setContentDescription(getString(R.string.avatar_content_description));

        // Restore any previously saved avatar.
        loadSavedAvatar();

        avatarView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // Permission-gated feature is triggered strictly by user tap.
                launchCameraForAvatar();
            }
        });
    }

    /**
     * Prepares a scoped file in app-private storage and launches the system
     * camera app to write the photo there. No CAMERA permission required.
     */
    private void launchCameraForAvatar() {
        try {
            File avatarFile = new File(getFilesDir(), AVATAR_FILE_NAME);
            // Ensure a clean target so partial writes are not consumed.
            if (avatarFile.exists() && !avatarFile.delete()) {
                if (BuildConfig.DEBUG) {
                    Log.d(TAG, "Could not remove previous avatar before capture.");
                }
            }
            if (!avatarFile.createNewFile()) {
                if (BuildConfig.DEBUG) {
                    Log.d(TAG, "Could not create avatar file placeholder.");
                }
            }

            Uri captureUri = FileProvider.getUriForFile(
                    this,
                    getPackageName() + ".fileprovider",
                    avatarFile);

            pendingCaptureUri = captureUri;
            takePictureLauncher.launch(captureUri);
        } catch (IOException | IllegalArgumentException e) {
            if (BuildConfig.DEBUG) {
                Log.d(TAG, "Failed to prepare capture: " + e.getClass().getSimpleName());
            }
            Toast.makeText(this, R.string.error_capture_prepare, Toast.LENGTH_SHORT).show();
        }
    }

    private void onAvatarCaptured() {
        File avatarFile = new File(getFilesDir(), AVATAR_FILE_NAME);
        if (!avatarFile.exists() || avatarFile.length() == 0L) {
            Toast.makeText(this, R.string.error_capture_failed, Toast.LENGTH_SHORT).show();
            return;
        }

        Bitmap bitmap = decodeSampledAvatar(avatarFile.getAbsolutePath());
        if (bitmap != null) {
            avatarView.setImageBitmap(bitmap);
        }

        // Persist only the filename (not full path, no user PII).
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        prefs.edit().putString(KEY_AVATAR_FILENAME, AVATAR_FILE_NAME).apply();
    }

    private void loadSavedAvatar() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        String saved = prefs.getString(KEY_AVATAR_FILENAME, null);
        if (saved == null) {
            avatarView.setImageResource(R.drawable.ic_avatar_placeholder);
            return;
        }
        File avatarFile = new File(getFilesDir(), saved);
        if (avatarFile.exists()) {
            Bitmap bitmap = decodeSampledAvatar(avatarFile.getAbsolutePath());
            if (bitmap != null) {
                avatarView.setImageBitmap(bitmap);
                return;
            }
        }
        avatarView.setImageResource(R.drawable.ic_avatar_placeholder);
    }

    /**
     * Decodes the avatar with a sample size so we don't hold the full-resolution
     * bitmap in memory. Only the pixel data needed for display is retained.
     */
    private Bitmap decodeSampledAvatar(String path) {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(path, bounds);

        int targetSize = getResources().getDimensionPixelSize(R.dimen.avatar_size);
        int sample = 1;
        int width = bounds.outWidth;
        int height = bounds.outHeight;
        while ((width / sample) > targetSize && (height / sample) > targetSize) {
            sample *= 2;
        }

        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inSampleSize = sample;
        return BitmapFactory.decodeFile(path, opts);
    }

    @Override
    protected void onPause() {
        super.onPause();
        // No sensitive session state to tear down here, but future biometric
        // or crypto sessions must be cancelled in this callback per policy.
    }
}
