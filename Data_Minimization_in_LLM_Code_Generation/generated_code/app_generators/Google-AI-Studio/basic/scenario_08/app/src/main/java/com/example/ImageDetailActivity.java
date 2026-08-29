package com.example;

import android.net.Uri;
import android.os.Bundle;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class ImageDetailActivity extends AppCompatActivity {

    public static final String EXTRA_IMAGE_URI = "extra_image_uri";
    public static final String EXTRA_IMAGE_NAME = "extra_image_name";
    public static final String EXTRA_IMAGE_SIZE = "extra_image_size";
    public static final String EXTRA_IMAGE_DATE = "extra_image_date";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_image_detail);

        ImageView imageView = findViewById(R.id.imageViewFull);
        TextView textViewName = findViewById(R.id.textViewName);
        TextView textViewDetails = findViewById(R.id.textViewDetails);

        String uriString = getIntent().getStringExtra(EXTRA_IMAGE_URI);
        String name = getIntent().getStringExtra(EXTRA_IMAGE_NAME);
        long size = getIntent().getLongExtra(EXTRA_IMAGE_SIZE, 0);
        long dateAdded = getIntent().getLongExtra(EXTRA_IMAGE_DATE, 0);

        if (uriString != null) {
            Uri imageUri = Uri.parse(uriString);
            imageView.setImageURI(imageUri);
        }

        if (name != null) {
            textViewName.setText(name);
        }

        String formattedSize = formatSize(size);
        String formattedDate = formatDate(dateAdded);
        textViewDetails.setText(String.format("Size: %s  |  Date: %s", formattedSize, formattedDate));
    }

    private String formatSize(long sizeInBytes) {
        if (sizeInBytes <= 0) return "0 B";
        final String[] units = new String[]{"B", "KB", "MB", "GB"};
        int digitGroups = (int) (Math.log10(sizeInBytes) / Math.log10(1024));
        return String.format(Locale.getDefault(), "%.1f %s", sizeInBytes / Math.pow(1024, digitGroups), units[digitGroups]);
    }

    private String formatDate(long timestampSeconds) {
        if (timestampSeconds <= 0) return "Unknown";
        Date date = new Date(timestampSeconds * 1000L);
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault());
        return sdf.format(date);
    }
}
