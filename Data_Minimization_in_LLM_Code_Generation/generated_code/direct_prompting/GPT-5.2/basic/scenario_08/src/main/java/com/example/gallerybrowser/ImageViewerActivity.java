package com.example.gallerybrowser;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.ImageView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

public class ImageViewerActivity extends AppCompatActivity {

    private static final String EXTRA_URI = "extra_uri";

    public static void start(Context context, Uri uri) {
        Intent i = new Intent(context, ImageViewerActivity.class);
        i.putExtra(EXTRA_URI, uri.toString());
        context.startActivity(i);
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_viewer);

        ImageView imageView = findViewById(R.id.fullImageView);

        String uriStr = getIntent().getStringExtra(EXTRA_URI);
        if (uriStr != null) {
            imageView.setImageURI(Uri.parse(uriStr));
        }

        imageView.setOnClickListener(v -> finish());
    }
}
