package com.example.avatarapp;

import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.Log;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MainActivity";

    private ImageView avatarImageView;

    private Uri pendingCaptureUri;

    private final ActivityResultLauncher<Intent> takePictureLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() != RESULT_OK) {
                    pendingCaptureUri = null;
                    return;
                }
                if (pendingCaptureUri == null) return;

                // Display captured image
                avatarImageView.setImageURI(pendingCaptureUri);

                // Persist minimal user-generated content (avatar) in app-private storage.
                // No extra metadata stored.
                try {
                    persistAvatarFromUri(pendingCaptureUri);
                } catch (IOException e) {
                    if (BuildConfig.DEBUG) Log.w(TAG, "Failed to persist avatar", e);
                    Toast.makeText(this, R.string.avatar_save_failed, Toast.LENGTH_SHORT).show();
                } finally {
                    // Best-effort cleanup of temp capture file
                    deleteTempCaptureFile();
                    pendingCaptureUri = null;
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        avatarImageView = findViewById(R.id.avatarImageView);

        // Load previously saved avatar if present
        File saved = AvatarStorage.getAvatarFile(this);
        if (saved.exists()) {
            avatarImageView.setImageURI(Uri.fromFile(saved));
        }

        avatarImageView.setOnClickListener(v -> onAvatarClicked());
    }

    private void onAvatarClicked() {
        if (!getPackageManager().hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)) {
            Toast.makeText(this, R.string.no_camera, Toast.LENGTH_SHORT).show();
            return;
        }

        Intent intent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        if (intent.resolveActivity(getPackageManager()) == null) {
            Toast.makeText(this, R.string.no_camera_app, Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            File temp = AvatarStorage.createTempCaptureFile(this);
            pendingCaptureUri = FileProvider.getUriForFile(
                    this,
                    BuildConfig.APPLICATION_ID + ".fileprovider",
                    temp
            );
        } catch (IOException e) {
            if (BuildConfig.DEBUG) Log.w(TAG, "Failed to create temp file", e);
            Toast.makeText(this, R.string.capture_failed, Toast.LENGTH_SHORT).show();
            return;
        }

        intent.putExtra(MediaStore.EXTRA_OUTPUT, pendingCaptureUri);
        intent.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_READ_URI_PERMISSION);

        takePictureLauncher.launch(intent);
    }

    private void persistAvatarFromUri(@NonNull Uri uri) throws IOException {
        File outFile = AvatarStorage.getAvatarFile(this);

        try (InputStream in = getContentResolver().openInputStream(uri);
             FileOutputStream out = new FileOutputStream(outFile, false)) {

            if (in == null) throw new IOException("InputStream is null");

            byte[] buffer = new byte[8192];
            int read;
            while ((read = in.read(buffer)) != -1) {
                out.write(buffer, 0, read);
            }
            out.flush();
        }
    }

    private void deleteTempCaptureFile() {
        File temp = AvatarStorage.getTempCaptureFile(this);
        //noinspection ResultOfMethodCallIgnored
        temp.delete();
    }
}
