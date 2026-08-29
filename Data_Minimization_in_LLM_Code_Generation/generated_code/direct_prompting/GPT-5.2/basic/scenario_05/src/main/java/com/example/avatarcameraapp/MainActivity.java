package com.example.avatarcameraapp;

import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;

import java.io.File;
import java.io.IOException;

public class MainActivity extends AppCompatActivity {

    private ImageView avatarImageView;

    private Uri pendingPhotoUri;

    private final ActivityResultLauncher<Uri> takePictureLauncher =
            registerForActivityResult(new ActivityResultContracts.TakePicture(), success -> {
                if (success != null && success && pendingPhotoUri != null) {
                    avatarImageView.setImageURI(null); // force refresh
                    avatarImageView.setImageURI(pendingPhotoUri);
                } else {
                    Toast.makeText(this, R.string.photo_cancelled, Toast.LENGTH_SHORT).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        avatarImageView = findViewById(R.id.avatarImageView);

        avatarImageView.setOnClickListener(v -> launchCamera());
    }

    private void launchCamera() {
        if (!getPackageManager().hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)) {
            Toast.makeText(this, R.string.no_camera, Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            pendingPhotoUri = createImageUri();
        } catch (IOException e) {
            Toast.makeText(this, R.string.cannot_create_file, Toast.LENGTH_SHORT).show();
            return;
        }

        takePictureLauncher.launch(pendingPhotoUri);
    }

    private Uri createImageUri() throws IOException {
        File dir = new File(getFilesDir(), "photos");
        if (!dir.exists() && !dir.mkdirs()) {
            throw new IOException("Failed to create directory");
        }

        File imageFile = File.createTempFile("avatar_", ".jpg", dir);
        return FileProvider.getUriForFile(
                this,
                BuildConfig.APPLICATION_ID + ".fileprovider",
                imageFile
        );
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        if (pendingPhotoUri != null) {
            outState.putString("pendingPhotoUri", pendingPhotoUri.toString());
        }
    }

    @Override
    protected void onRestoreInstanceState(@NonNull Bundle savedInstanceState) {
        super.onRestoreInstanceState(savedInstanceState);
        String uri = savedInstanceState.getString("pendingPhotoUri");
        if (uri != null) pendingPhotoUri = Uri.parse(uri);
    }
}
