package com.example.gallerybrowser;

import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "GalleryBrowser";
    private static final String STATE_URIS = "state_uris";

    private final ArrayList<Uri> imageUris = new ArrayList<>();
    private ImageAdapter adapter;
    private TextView emptyText;

    // Android 13+ Photo Picker (no permissions)
    private final ActivityResultLauncher<PickVisualMediaRequest> pickSinglePhoto =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> {
                if (uri != null) {
                    addUri(uri);
                }
            });

    // Fallback: Storage Access Framework (no permissions; user grants URI access)
    private final ActivityResultLauncher<String[]> openDocument =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(), uri -> {
                if (uri != null) {
                    // Persist read permission for continuity across restarts (only for user-picked items)
                    final int takeFlags = (Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    try {
                        getContentResolver().takePersistableUriPermission(uri, takeFlags);
                    } catch (SecurityException se) {
                        if (BuildConfig.DEBUG) Log.w(TAG, "Persistable permission not granted for uri=" + uri, se);
                    }
                    addUri(uri);
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        emptyText = findViewById(R.id.emptyText);

        RecyclerView recyclerView = findViewById(R.id.recyclerView);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new ImageAdapter(imageUris);
        recyclerView.setAdapter(adapter);

        Button pickButton = findViewById(R.id.pickButton);
        pickButton.setOnClickListener(v -> onPickClicked());

        if (savedInstanceState != null) {
            ArrayList<String> saved = savedInstanceState.getStringArrayList(STATE_URIS);
            if (saved != null) {
                for (String s : saved) {
                    Uri u = Uri.parse(s);
                    imageUris.add(u);
                }
                adapter.notifyDataSetChanged();
                updateEmptyState();
            }
        } else {
            updateEmptyState();
        }
    }

    private void onPickClicked() {
        // User-initiated action; no "request-all-on-launch" behavior.
        if (Build.VERSION.SDK_INT >= 33) {
            pickSinglePhoto.launch(new PickVisualMediaRequest.Builder()
                    .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                    .build());
        } else {
            openDocument.launch(new String[]{"image/*"});
        }
    }

    private void addUri(@NonNull Uri uri) {
        imageUris.add(uri);
        adapter.notifyItemInserted(imageUris.size() - 1);
        updateEmptyState();
    }

    private void updateEmptyState() {
        emptyText.setVisibility(imageUris.isEmpty() ? View.VISIBLE : View.GONE);
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        ArrayList<String> saved = new ArrayList<>(imageUris.size());
        for (Uri u : imageUris) saved.add(u.toString());
        outState.putStringArrayList(STATE_URIS, saved);
    }
}
