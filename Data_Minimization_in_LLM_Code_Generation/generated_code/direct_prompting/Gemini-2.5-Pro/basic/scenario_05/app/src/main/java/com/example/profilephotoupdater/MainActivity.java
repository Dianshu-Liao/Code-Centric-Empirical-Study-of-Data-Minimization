package com.example.profilephotoupdater;

import android.Manifest;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private ImageView profileImageView;
    private Uri latestTmpUri;

    private final ActivityResultLauncher<String> requestPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (isGranted) {
                    launchCamera();
                } else {
                    Toast.makeText(this, "Camera permission is required to take a photo.", Toast.LENGTH_SHORT).show();
                }
            });

    private final ActivityResultLauncher<Uri> takePictureLauncher =
            registerForActivityResult(new ActivityResultContracts.TakePicture(), result -> {
                if (result) {
                    // Photo was taken successfully, the image is at latestTmpUri
                    profileImageView.setImageURI(latestTmpUri);
                } else {
                    // Photo capture was cancelled or failed
                    Toast.makeText(this, "Photo capture cancelled.", Toast.LENGTH_SHORT).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        profileImageView = findViewById(R.id.profileImageView);

        profileImageView.setOnClickListener(v -> {
            // Request camera permission
            requestPermissionLauncher.launch(Manifest.permission.CAMERA);
        });
    }

    private void launchCamera() {
        getTmpFileUri().ifPresent(uri -> {
            latestTmpUri = uri;
            takePictureLauncher.launch(uri);
        });
    }

    private java.util.Optional<Uri> getTmpFileUri() {
        try {
            File storageDir = getExternalFilesDir(Environment.DIRECTORY_PICTURES);
            String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
            File tmpFile = File.createTempFile("JPEG_" + timeStamp + "_", ".jpg", storageDir);

            return java.util.Optional.of(FileProvider.getUriForFile(
                    getApplicationContext(),
                    BuildConfig.APPLICATION_ID + ".provider",
                    tmpFile
            ));
        } catch (IOException e) {
            Toast.makeText(this, "Could not create image file.", Toast.LENGTH_SHORT).show();
            e.printStackTrace();
            return java.util.Optional.empty();
        }
    }
}
