package com.example.fileimporter;

import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.activity.result.ActivityResultCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import java.util.List;

public class MainActivity extends AppCompatActivity {

    private TextView logView;
    private ScrollView scrollView;

    private ActivityResultLauncher<String[]> openDocumentsLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        logView = findViewById(R.id.logView);
        scrollView = findViewById(R.id.scrollView);

        Button pickButton = findViewById(R.id.pickButton);
        Button clearButton = findViewById(R.id.clearButton);

        openDocumentsLauncher = registerForActivityResult(
                new ActivityResultContracts.OpenMultipleDocuments(),
                new ActivityResultCallback<List<Uri>>() {
                    @Override
                    public void onActivityResult(List<Uri> uris) {
                        if (uris == null || uris.isEmpty()) {
                            UiLogger.i(MainActivity.this, logView, scrollView, "No files selected.");
                            return;
                        }
                        UiLogger.i(MainActivity.this, logView, scrollView, "Selected " + uris.size() + " file(s).");
                        FileProcessor.processAll(MainActivity.this, uris, new FileProcessor.Callback() {
                            @Override
                            public void onProgress(@NonNull String message) {
                                UiLogger.i(MainActivity.this, logView, scrollView, message);
                            }

                            @Override
                            public void onError(@NonNull String message, @NonNull Throwable t) {
                                UiLogger.e(MainActivity.this, logView, scrollView, message, t);
                            }

                            @Override
                            public void onDone() {
                                UiLogger.i(MainActivity.this, logView, scrollView, "Done.");
                            }
                        });
                    }
                }
        );

        pickButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // User-initiated action: open system picker (SAF). No runtime permissions requested.
                openDocumentsLauncher.launch(new String[]{"*/*"});
            }
        });

        clearButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                logView.setText("");
            }
        });

        UiLogger.i(this, logView, scrollView, "Ready. Tap \"Pick files\" to import.");
    }
}
