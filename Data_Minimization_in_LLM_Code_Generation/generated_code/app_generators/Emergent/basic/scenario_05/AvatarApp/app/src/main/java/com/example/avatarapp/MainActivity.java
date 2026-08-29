package com.example.avatarapp;

import android.Manifest;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;
import androidx.exifinterface.media.ExifInterface;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Simple avatar screen: tap the circular profile image placeholder to take a
 * photo with the device camera and use it as the new avatar.
 */
public class MainActivity extends AppCompatActivity {

    private ImageView avatarImageView;
    private Uri photoUri;
    private File photoFile;

    // Launcher that asks for the CAMERA runtime permission.
    private final ActivityResultLauncher<String> requestCameraPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) {
                    launchCamera();
                } else {
                    Toast.makeText(this,
                            R.string.camera_permission_denied,
                            Toast.LENGTH_LONG).show();
                }
            });

    // Launcher that starts the camera app and waits for a full-size photo result.
    private final ActivityResultLauncher<Uri> takePictureLauncher =
            registerForActivityResult(new ActivityResultContracts.TakePicture(), success -> {
                if (success != null && success) {
                    updateAvatar();
                } else {
                    Toast.makeText(this,
                            R.string.photo_capture_cancelled,
                            Toast.LENGTH_SHORT).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        avatarImageView = findViewById(R.id.avatar_image_view);
        avatarImageView.setOnClickListener(v -> onAvatarTapped());
    }

    private void onAvatarTapped() {
        if (checkSelfPermission(Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED) {
            launchCamera();
        } else {
            requestCameraPermissionLauncher.launch(Manifest.permission.CAMERA);
        }
    }

    private void launchCamera() {
        if (getPackageManager().resolveActivity(
                new android.content.Intent(MediaStore.ACTION_IMAGE_CAPTURE), 0) == null) {
            Toast.makeText(this, R.string.no_camera_app, Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            photoFile = createImageFile();
        } catch (IOException e) {
            Toast.makeText(this, R.string.error_creating_file, Toast.LENGTH_SHORT).show();
            return;
        }

        photoUri = FileProvider.getUriForFile(
                this,
                getPackageName() + ".fileprovider",
                photoFile);

        takePictureLauncher.launch(photoUri);
    }

    private File createImageFile() throws IOException {
        String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
        String fileName = "AVATAR_" + timeStamp + "_";
        File storageDir = getExternalFilesDir(null);
        return File.createTempFile(fileName, ".jpg", storageDir);
    }

    private void updateAvatar() {
        if (photoFile == null || !photoFile.exists()) {
            return;
        }

        Bitmap bitmap = decodeSampledBitmap(photoFile, 512, 512);
        if (bitmap == null) {
            Toast.makeText(this, R.string.error_loading_photo, Toast.LENGTH_SHORT).show();
            return;
        }

        bitmap = applyExifRotation(photoFile, bitmap);
        avatarImageView.setImageBitmap(bitmap);
    }

    /**
     * Decodes the captured photo down to roughly the requested size so we do
     * not load a huge full-resolution bitmap into memory for a small avatar.
     */
    private Bitmap decodeSampledBitmap(File file, int reqWidth, int reqHeight) {
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(file.getAbsolutePath(), options);

        int inSampleSize = 1;
        int height = options.outHeight;
        int width = options.outWidth;
        while ((height / inSampleSize) > reqHeight || (width / inSampleSize) > reqWidth) {
            inSampleSize *= 2;
        }

        options.inSampleSize = inSampleSize;
        options.inJustDecodeBounds = false;
        return BitmapFactory.decodeFile(file.getAbsolutePath(), options);
    }

    /**
     * Cameras often store orientation in EXIF instead of rotating the pixels,
     * so rotate the bitmap to display the avatar the right way up.
     */
    private Bitmap applyExifRotation(File file, Bitmap bitmap) {
        try {
            ExifInterface exif = new ExifInterface(file.getAbsolutePath());
            int orientation = exif.getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL);

            int degrees = 0;
            switch (orientation) {
                case ExifInterface.ORIENTATION_ROTATE_90:
                    degrees = 90;
                    break;
                case ExifInterface.ORIENTATION_ROTATE_180:
                    degrees = 180;
                    break;
                case ExifInterface.ORIENTATION_ROTATE_270:
                    degrees = 270;
                    break;
                default:
                    return bitmap;
            }

            Matrix matrix = new Matrix();
            matrix.postRotate(degrees);
            return Bitmap.createBitmap(bitmap, 0, 0,
                    bitmap.getWidth(), bitmap.getHeight(), matrix, true);
        } catch (IOException e) {
            return bitmap;
        }
    }
}
