package com.example.profileavatar;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

import de.hdodenhof.circleimageview.CircleImageView;

public class MainActivity extends AppCompatActivity {

    private static final int REQUEST_CAMERA_PERMISSION = 100;

    private CircleImageView imageAvatar;
    private View overlayCamera;
    private ImageView iconCamera;
    private TextView textHint;
    private TextView textStatus;

    private Uri currentPhotoUri;
    private String currentPhotoPath;

    private final ActivityResultLauncher<Intent> cameraLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.StartActivityForResult(),
                    result -> {
                        if (result.getResultCode() == RESULT_OK) {
                            onPhotoTaken();
                        } else {
                            deleteTempFile();
                        }
                    });

    private final ActivityResultLauncher<String> pickImageLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.GetContent(),
                    uri -> {
                        if (uri != null) {
                            imageAvatar.setImageURI(uri);
                            showSuccessMessage();
                        }
                    });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        imageAvatar = findViewById(R.id.image_avatar);
        overlayCamera = findViewById(R.id.overlay_camera);
        iconCamera = findViewById(R.id.icon_camera);
        textHint = findViewById(R.id.text_hint);
        textStatus = findViewById(R.id.text_status);

        FrameLayout frameAvatar = findViewById(R.id.frame_avatar);
        frameAvatar.setOnClickListener(v -> showPhotoPickerDialog());
    }

    private void showPhotoPickerDialog() {
        String[] options = {
                getString(R.string.take_photo),
                getString(R.string.choose_from_gallery)
        };

        new MaterialAlertDialogBuilder(this)
                .setTitle("Update Profile Photo")
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        checkCameraPermissionAndOpen();
                    } else {
                        openGallery();
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void checkCameraPermissionAndOpen() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED) {
            openCamera();
        } else {
            if (shouldShowRequestPermissionRationale(Manifest.permission.CAMERA)) {
                new MaterialAlertDialogBuilder(this)
                        .setTitle(R.string.permission_rationale_title)
                        .setMessage(R.string.permission_rationale_message)
                        .setPositiveButton("Grant", (dialog, which) ->
                                requestPermissions(
                                        new String[]{Manifest.permission.CAMERA},
                                        REQUEST_CAMERA_PERMISSION))
                        .setNegativeButton(R.string.cancel, null)
                        .show();
            } else {
                requestPermissions(
                        new String[]{Manifest.permission.CAMERA},
                        REQUEST_CAMERA_PERMISSION);
            }
        }
    }

    @Override
    public void onRequestPermissionsResult(
            int requestCode,
            @NonNull String[] permissions,
            @NonNull int[] grantResults) {

        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode == REQUEST_CAMERA_PERMISSION) {
            if (grantResults.length > 0
                    && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                openCamera();
            } else {
                Toast.makeText(
                        this,
                        R.string.permission_camera_denied,
                        Toast.LENGTH_LONG).show();
            }
        }
    }

    private void openCamera() {
        Intent takePictureIntent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);

        if (takePictureIntent.resolveActivity(getPackageManager()) != null) {
            File photoFile = null;
            try {
                photoFile = createImageFile();
            } catch (IOException e) {
                Toast.makeText(this, "Failed to create image file", Toast.LENGTH_SHORT).show();
                return;
            }

            if (photoFile != null) {
                currentPhotoUri = FileProvider.getUriForFile(
                        this,
                        getPackageName() + ".fileprovider",
                        photoFile);

                takePictureIntent.putExtra(MediaStore.EXTRA_OUTPUT, currentPhotoUri);
                cameraLauncher.launch(takePictureIntent);
            }
        }
    }

    private File createImageFile() throws IOException {
        String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
        String imageFileName = "JPEG_" + timeStamp + "_";
        File storageDir = getExternalFilesDir(Environment.DIRECTORY_PICTURES);

        File image = File.createTempFile(imageFileName, ".jpg", storageDir);
        currentPhotoPath = image.getAbsolutePath();
        return image;
    }

    private void onPhotoTaken() {
        if (currentPhotoUri != null) {
            imageAvatar.setImageURI(currentPhotoUri);
            showSuccessMessage();
        }
    }

    private void deleteTempFile() {
        if (currentPhotoPath != null) {
            File file = new File(currentPhotoPath);
            if (file.exists()) {
                file.delete();
            }
            currentPhotoPath = null;
            currentPhotoUri = null;
        }
    }

    private void openGallery() {
        pickImageLauncher.launch("image/*");
    }

    private void showSuccessMessage() {
        textStatus.setVisibility(View.VISIBLE);
        textStatus.setText("Photo updated successfully!");
        textStatus.setTextColor(ContextCompat.getColor(this, R.color.accent_dark));

        textStatus.postDelayed(() -> textStatus.setVisibility(View.GONE), 3000);
    }
}
