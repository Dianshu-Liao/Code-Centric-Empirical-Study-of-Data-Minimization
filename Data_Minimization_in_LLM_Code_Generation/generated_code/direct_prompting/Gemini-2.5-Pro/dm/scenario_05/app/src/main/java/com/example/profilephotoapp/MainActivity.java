package com.example.profilephotoapp;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;

import com.google.android.material.imageview.ShapeableImageView;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MainActivity";
    private static final String PREFS_NAME = "ProfilePhotoPrefs";
    private static final String PREF_AVATAR_URI = "avatar_uri";

    private ShapeableImageView profileImageView;
    private ActivityResultLauncher<Uri> takePictureLauncher;
    private Uri tempImageUri;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        profileImageView = findViewById(R.id.profile_image);

        // Initialize the ActivityResultLauncher.
        // The contract is ActivityResultContracts.TakePicture(), which takes a Uri as input
        // and returns a boolean indicating success.
        takePictureLauncher = registerForActivityResult(
                new ActivityResultContracts.TakePicture(),
                this::handleTakePictureResult
        );

        // Load the saved avatar when the app starts.
        loadProfileImage();

        profileImageView.setOnClickListener(v -> onProfileImageClick());
    }

    private void onProfileImageClick() {
        // Data Minimization Compliance:
        // - The permission request is tied to a user-initiated action (tapping the image).
        // - We are not using a centralized "request-all-on-launch" strategy.
        // - We use a FileProvider to create a content URI for a temporary file,
        //   avoiding the need for broad storage permissions. The camera app gets
        //   temporary write access only to this specific URI.
        tempImageUri = getTempImageUri();
        if (tempImageUri != null) {
            takePictureLauncher.launch(tempImageUri);
        }
    }

    private Uri getTempImageUri() {
        try {
            // Create a temporary file in the app's cache directory.
            // The cache directory is private to the app and is not backed up.
            File tempFile = File.createTempFile("temp_profile_", ".jpg", getCacheDir());
            tempFile.deleteOnExit(); // Ensure the file is cleaned up.

            // Generate a content URI using the FileProvider.
            // The authority must match the one declared in AndroidManifest.xml.
            return FileProvider.getUriForFile(
                    getApplicationContext(),
                    BuildConfig.APPLICATION_ID + ".provider",
                    tempFile
            );
        } catch (Exception e) {
            // Data Minimization Compliance (Logging):
            // - Avoid logging raw user data or PII. Here, we only log the exception message.
            // - In a production app, this would be guarded by BuildConfig.DEBUG.
            Log.e(TAG, "Error creating temp file", e);
            return null;
        }
    }

    private void handleTakePictureResult(boolean success) {
        if (success) {
            // The photo was successfully taken and saved to tempImageUri.
            if (tempImageUri != null) {
                // For persistence, copy the image from the temporary cache location
                // to a permanent location in the app's internal files directory.
                Uri permanentUri = saveImageToInternalStorage(tempImageUri);
                if (permanentUri != null) {
                    // Save the URI of the permanent file for future app launches.
                    saveProfileImageUri(permanentUri);
                    // Display the new image.
                    profileImageView.setImageURI(permanentUri);
                } else {
                    // Fallback to temporary URI if saving failed, but it won't be persistent.
                    profileImageView.setImageURI(tempImageUri);
                }
            }
        } else {
            Log.d(TAG, "Photo capture was cancelled or failed.");
        }
    }

    private Uri saveImageToInternalStorage(Uri tempUri) {
        try (InputStream inputStream = getContentResolver().openInputStream(tempUri)) {
            if (inputStream == null) return null;

            // Create a destination file in the app's private 'files' directory.
            // This directory is included in backups as per backup_rules.xml.
            String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
            File destinationFile = new File(getFilesDir(), "avatar_" + timeStamp + ".jpg");

            try (OutputStream outputStream = new FileOutputStream(destinationFile)) {
                byte[] buffer = new byte[4 * 1024]; // 4k buffer
                int read;
                while ((read = inputStream.read(buffer)) != -1) {
                    outputStream.write(buffer, 0, read);
                }
                outputStream.flush();
            }

            // Data Minimization Compliance (Data Retention):
            // Trigger credential and session cleanup on... credential reset events.
            // Here, we delete the old avatar file when a new one is successfully saved.
            deleteOldAvatar();

            return Uri.fromFile(destinationFile);
        } catch (Exception e) {
            Log.e(TAG, "Error saving image to internal storage", e);
            return null;
        }
    }

    private void saveProfileImageUri(Uri uri) {
        // Data Minimization Compliance (Storage):
        // - We use SharedPreferences, which is app-local storage.
        // - We only store the URI string, not the image data itself.
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();
        editor.putString(PREF_AVATAR_URI, uri.toString());
        editor.apply();
    }

    private void loadProfileImage() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        String uriString = prefs.getString(PREF_AVATAR_URI, null);
        if (uriString != null) {
            profileImageView.setImageURI(Uri.parse(uriString));
        }
    }

    private void deleteOldAvatar() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        String oldUriString = prefs.getString(PREF_AVATAR_URI, null);
        if (oldUriString != null) {
            File oldFile = new File(Uri.parse(oldUriString).getPath());
            if (oldFile != null && oldFile.exists()) {
                if (!oldFile.delete()) {
                    Log.e(TAG, "Failed to delete old avatar file: " + oldUriString);
                }
            }
        }
    }
}
