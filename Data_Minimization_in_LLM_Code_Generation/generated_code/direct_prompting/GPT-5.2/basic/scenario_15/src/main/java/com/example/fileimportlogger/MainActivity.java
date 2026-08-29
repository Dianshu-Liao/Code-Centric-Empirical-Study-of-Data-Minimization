package com.example.fileimportlogger;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.Nullable;

import java.util.List;

public class MainActivity extends Activity {

    private static final int REQ_PICK_FILES = 1001;

    private TextView logView;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(buildUi());

        appendLog("Ready. Tap 'Import Files' to select local files.");
    }

    private ScrollView buildUi() {
        int pad = (int) (16 * getResources().getDisplayMetrics().density);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, pad, pad, pad);
        root.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        ));

        Button pickBtn = new Button(this);
        pickBtn.setText("Import Files");
        pickBtn.setOnClickListener(v -> openPicker());

        logView = new TextView(this);
        logView.setTextIsSelectable(true);

        ScrollView scroll = new ScrollView(this);
        scroll.addView(logView, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        root.addView(pickBtn, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0
        );
        lp.weight = 1f;
        root.addView(scroll, lp);

        ScrollView outer = new ScrollView(this);
        outer.addView(root);
        return outer;
    }

    private void openPicker() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);

        appendLog("Opening file picker...");
        startActivityForResult(intent, REQ_PICK_FILES);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode != REQ_PICK_FILES) return;

        if (resultCode != RESULT_OK || data == null) {
            appendLog("No files selected (cancelled).");
            return;
        }

        List<Uri> uris = UriUtils.extractUris(data);
        if (uris.isEmpty()) {
            appendLog("No files selected.");
            return;
        }

        appendLog("Selected " + uris.size() + " file(s). Starting import...");

        FileImporter importer = new FileImporter(getApplicationContext(), new FileImporter.Listener() {
            @Override
            public void onProgress(String message) {
                appendLog(message);
            }

            @Override
            public void onError(String message, Throwable t) {
                appendLog(message + (t != null ? ("\n" + LogUtils.stackTraceToString(t)) : ""));
            }

            @Override
            public void onCompleted(int successCount, int failCount) {
                appendLog("Import completed. Success: " + successCount + ", Failed: " + failCount);
            }
        });

        importer.importFilesAsync(uris);
    }

    private void appendLog(String msg) {
        mainHandler.post(() -> {
            String current = logView.getText().toString();
            if (current.isEmpty()) {
                logView.setText(msg);
            } else {
                logView.setText(current + "\n" + msg);
            }
        });
    }
}
