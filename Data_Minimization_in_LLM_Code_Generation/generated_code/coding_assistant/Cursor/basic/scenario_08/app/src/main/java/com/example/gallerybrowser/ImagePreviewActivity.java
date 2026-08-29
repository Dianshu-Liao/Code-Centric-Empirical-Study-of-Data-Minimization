package com.example.gallerybrowser;

import android.net.Uri;
import android.os.Bundle;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class ImagePreviewActivity extends AppCompatActivity {

    public static final String EXTRA_IMAGE_URI = "extra_image_uri";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_image_preview);

        ImageView fullImageView = findViewById(R.id.imageFullPreview);

        String imageUriValue = getIntent().getStringExtra(EXTRA_IMAGE_URI);
        if (imageUriValue == null || imageUriValue.trim().isEmpty()) {
            Toast.makeText(this, getString(R.string.invalid_image), Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        fullImageView.setImageURI(Uri.parse(imageUriValue));
    }
}
