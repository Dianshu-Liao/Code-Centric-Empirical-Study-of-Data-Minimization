package com.example.gallerybrowser;

import android.net.Uri;
import android.os.Bundle;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

public class ImageViewerActivity extends AppCompatActivity {

    public static final String EXTRA_IMAGE_URI = "extra_image_uri";
    public static final String EXTRA_IMAGE_NAME = "extra_image_name";

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_image_viewer);

        TextView title = findViewById(R.id.textViewerTitle);
        ImageView imageView = findViewById(R.id.imageViewer);

        String uriString = getIntent().getStringExtra(EXTRA_IMAGE_URI);
        String imageName = getIntent().getStringExtra(EXTRA_IMAGE_NAME);

        if (imageName == null || imageName.trim().isEmpty()) {
            imageName = getString(R.string.image_name_unknown);
        }
        title.setText(getString(R.string.viewer_title, imageName));

        if (uriString != null && !uriString.trim().isEmpty()) {
            imageView.setImageURI(Uri.parse(uriString));
        }
    }
}
