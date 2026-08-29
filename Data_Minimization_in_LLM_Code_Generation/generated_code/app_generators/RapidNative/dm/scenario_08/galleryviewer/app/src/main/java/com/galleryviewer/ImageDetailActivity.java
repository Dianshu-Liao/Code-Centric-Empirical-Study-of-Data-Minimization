package com.galleryviewer;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.util.Log;
import android.widget.ImageView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.floatingactionbutton.FloatingActionButton;

/**
 * Full-screen image detail view.
 * Receives an image file path via Intent extra and displays it.
 * No network access, no logging of file paths, no EXIF extraction.
 */
public class ImageDetailActivity extends AppCompatActivity {

    private static final String TAG = "ImageDetailActivity";
    public static final String EXTRA_IMAGE_PATH = "image_path";

    private ImageView fullImage;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_image_detail);

        fullImage = findViewById(R.id.image_full);
        FloatingActionButton fabBack = findViewById(R.id.fab_back);
        fabBack.setOnClickListener(v -> finish());

        String imagePath = getIntent().getStringExtra(EXTRA_IMAGE_PATH);
        if (imagePath != null) {
            loadFullImage(imagePath);
        } else {
            finish();
        }
    }

    /**
     * Loads the full-resolution image on a background thread.
     * The image path is never logged.
     */
    private void loadFullImage(@Nullable String imagePath) {
        if (imagePath == null) return;

        new Thread(() -> {
            BitmapFactory.Options options = new BitmapFactory.Options();
            // Limit decode to avoid OOM on very large images
            options.inSampleSize = 1;
            Bitmap bitmap = BitmapFactory.decodeFile(imagePath, options);

            if (bitmap != null) {
                runOnUiThread(() -> fullImage.setImageBitmap(bitmap));
            } else {
                if (BuildConfig.DEBUG) {
                    Log.w(TAG, "Failed to decode full image");
                }
                runOnUiThread(this::finish);
            }
        }).start();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Release the drawable to free memory
        if (fullImage != null) {
            fullImage.setImageDrawable(null);
        }
    }
}
