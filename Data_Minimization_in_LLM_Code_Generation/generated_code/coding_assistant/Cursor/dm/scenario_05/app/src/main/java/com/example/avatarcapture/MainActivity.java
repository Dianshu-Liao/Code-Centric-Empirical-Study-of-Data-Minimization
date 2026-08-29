package com.example.avatarcapture;

import android.net.Uri;
import android.os.Bundle;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;

import java.io.File;
import java.io.IOException;

public class MainActivity extends AppCompatActivity {

    private static final String STATE_AVATAR_URI = "state_avatar_uri";
    private static final String AVATAR_FILE_NAME = "avatar.jpg";

    private ImageView avatarImageView;
    private Uri pendingCameraOutputUri;

    private final ActivityResultLauncher<Uri> takePictureLauncher =
            registerForActivityResult(new ActivityResultContracts.TakePicture(), isSuccess -> {
                if (isSuccess != null && isSuccess && pendingCameraOutputUri != null) {
                    avatarImageView.setImageURI(pendingCameraOutputUri);
                } else {
                    Toast.makeText(this, R.string.capture_cancelled, Toast.LENGTH_SHORT).show();
                }
            });

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        avatarImageView = findViewById(R.id.imageAvatar);

        if (savedInstanceState != null) {
            String savedUri = savedInstanceState.getString(STATE_AVATAR_URI);
            if (savedUri != null) {
                Uri avatarUri = Uri.parse(savedUri);
                pendingCameraOutputUri = avatarUri;
                avatarImageView.setImageURI(avatarUri);
            }
        }

        avatarImageView.setOnClickListener(v -> launchCameraForAvatar());
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        if (pendingCameraOutputUri != null) {
            outState.putString(STATE_AVATAR_URI, pendingCameraOutputUri.toString());
        }
    }

    private void launchCameraForAvatar() {
        try {
            File avatarFile = createOrGetAvatarFile();
            Uri avatarUri = FileProvider.getUriForFile(
                    this,
                    BuildConfig.APPLICATION_ID + ".fileprovider",
                    avatarFile
            );
            pendingCameraOutputUri = avatarUri;
            takePictureLauncher.launch(avatarUri);
        } catch (IOException ioException) {
            Toast.makeText(this, R.string.capture_failed, Toast.LENGTH_SHORT).show();
        }
    }

    private File createOrGetAvatarFile() throws IOException {
        File avatarDir = new File(getFilesDir(), "avatars");
        if (!avatarDir.exists() && !avatarDir.mkdirs()) {
            throw new IOException("Cannot create avatar directory");
        }
        return new File(avatarDir, AVATAR_FILE_NAME);
    }
}
