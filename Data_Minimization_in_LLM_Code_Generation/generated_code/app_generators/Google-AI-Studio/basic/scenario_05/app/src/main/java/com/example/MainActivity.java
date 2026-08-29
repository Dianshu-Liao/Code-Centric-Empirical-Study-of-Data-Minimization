package com.example;

import android.Manifest;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;

import com.google.android.material.button.MaterialButton;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private ImageView ivAvatar;
    private FrameLayout avatarContainer;
    private MaterialButton btnSaveProfile;
    private TextView tvAvatarHint;

    private Uri photoUri;
    private String currentPhotoPath;

    // Camera Intent ActivityResultLauncher
    private final ActivityResultLauncher<Uri> takePictureLauncher =
            registerForActivityResult(new ActivityResultContracts.TakePicture(), success -> {
                if (success) {
                    if (photoUri != null) {
                        displayCapturedPhoto(photoUri);
                        Toast.makeText(MainActivity.this, "Avatar updated successfully!", Toast.LENGTH_SHORT).show();
                    }
                } else {
                    Toast.makeText(MainActivity.this, "Photo capture cancelled", Toast.LENGTH_SHORT).show();
                }
            });

    // Camera Permission Launcher
    private final ActivityResultLauncher<String> requestPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (isGranted) {
                    dispatchTakePictureIntent();
                } else {
                    Toast.makeText(MainActivity.this, "Camera permission is required to take a photo", Toast.LENGTH_LONG).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        ivAvatar = findViewById(R.id.ivAvatar);
        avatarContainer = findViewById(R.id.avatarContainer);
        btnSaveProfile = findViewById(R.id.btnSaveProfile);
        tvAvatarHint = findViewById(R.id.tvAvatarHint);

        // Set click listeners to trigger camera flow when profile image placeholder is tapped
        avatarContainer.setOnClickListener(v -> checkPermissionAndTakePhoto());
        ivAvatar.setOnClickListener(v -> checkPermissionAndTakePhoto());

        btnSaveProfile.setOnClickListener(v ->
            Toast.makeText(MainActivity.this, "Profile saved successfully!", Toast.LENGTH_SHORT).show()
        );
    }

    private void checkPermissionAndTakePhoto() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            dispatchTakePictureIntent();
        } else {
            requestPermissionLauncher.launch(Manifest.permission.CAMERA);
        }
    }

    private void dispatchTakePictureIntent() {
        try {
            File photoFile = createImageFile();
            if (photoFile != null) {
                photoUri = FileProvider.getUriForFile(
                        this,
                        getPackageName() + ".fileprovider",
                        photoFile
                );
                takePictureLauncher.launch(photoUri);
            }
        } catch (IOException ex) {
            Toast.makeText(this, "Error creating image file: " + ex.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private File createImageFile() throws IOException {
        String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date());
        String imageFileName = "JPEG_" + timeStamp + "_";
        File storageDir = getExternalFilesDir(Environment.DIRECTORY_PICTURES);
        File image = File.createTempFile(
                imageFileName,  /* prefix */
                ".jpg",         /* suffix */
                storageDir      /* directory */
        );
        currentPhotoPath = image.getAbsolutePath();
        return image;
    }

    private void displayCapturedPhoto(Uri uri) {
        try {
            if (currentPhotoPath != null && !currentPhotoPath.isEmpty()) {
                Bitmap bitmap = BitmapFactory.decodeFile(currentPhotoPath);
                if (bitmap != null) {
                    ivAvatar.setImageBitmap(bitmap);
                    ivAvatar.setScaleType(ImageView.ScaleType.CENTER_CROP);
                    tvAvatarHint.setText("Avatar updated! Tap again to retake");
                    return;
                }
            }
            ivAvatar.setImageURI(uri);
            ivAvatar.setScaleType(ImageView.ScaleType.CENTER_CROP);
            tvAvatarHint.setText("Avatar updated! Tap again to retake");
        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(this, "Failed to load image", Toast.LENGTH_SHORT).show();
        }
    }
}
