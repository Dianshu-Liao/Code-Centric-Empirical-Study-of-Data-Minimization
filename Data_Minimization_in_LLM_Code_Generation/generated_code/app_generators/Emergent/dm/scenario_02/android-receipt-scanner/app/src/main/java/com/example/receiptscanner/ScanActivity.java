package com.example.receiptscanner;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageCapture;
import androidx.camera.core.ImageCaptureException;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.content.ContextCompat;

import com.example.receiptscanner.util.SecureLog;
import com.google.common.util.concurrent.ListenableFuture;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * CameraX-based receipt capture screen.
 *
 * Compliance:
 *  - This activity is only started AFTER the CAMERA permission has been granted
 *    via a user tap in MainActivity, so it performs no permission requests of
 *    its own (no lifecycle-triggered requests).
 *  - Captured images are written to app-INTERNAL storage
 *    (getFilesDir()/receipts), so no external-storage permission is needed and
 *    the data stays private to the app sandbox.
 */
public class ScanActivity extends AppCompatActivity {

    public static final String EXTRA_IMAGE_PATH = "extra_image_path";

    private PreviewView previewView;
    private ImageCapture imageCapture;
    private ExecutorService cameraExecutor;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_scan);

        previewView = findViewById(R.id.preview_view);
        cameraExecutor = Executors.newSingleThreadExecutor();

        findViewById(R.id.btn_capture).setOnClickListener(v -> takePhoto());
        findViewById(R.id.btn_cancel).setOnClickListener(v -> {
            setResult(RESULT_CANCELED);
            finish();
        });

        startCamera();
    }

    private void startCamera() {
        final ListenableFuture<ProcessCameraProvider> future =
                ProcessCameraProvider.getInstance(this);
        future.addListener(() -> {
            try {
                ProcessCameraProvider provider = future.get();

                Preview preview = new Preview.Builder().build();
                preview.setSurfaceProvider(previewView.getSurfaceProvider());

                imageCapture = new ImageCapture.Builder()
                        .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                        .build();

                provider.unbindAll();
                provider.bindToLifecycle(this, CameraSelector.DEFAULT_BACK_CAMERA,
                        preview, imageCapture);
            } catch (Exception e) {
                SecureLog.e("Camera init failed", e);
                Toast.makeText(this, R.string.camera_error, Toast.LENGTH_LONG).show();
                finish();
            }
        }, ContextCompat.getMainExecutor(this));
    }

    private void takePhoto() {
        if (imageCapture == null) return;

        File dir = new File(getFilesDir(), "receipts");
        //noinspection ResultOfMethodCallIgnored
        dir.mkdirs();

        String name = "receipt_" + new SimpleDateFormat("yyyyMMdd_HHmmss",
                Locale.US).format(new Date()) + ".jpg";
        final File file = new File(dir, name);

        ImageCapture.OutputFileOptions options =
                new ImageCapture.OutputFileOptions.Builder(file).build();

        imageCapture.takePicture(options, cameraExecutor,
                new ImageCapture.OnImageSavedCallback() {
                    @Override
                    public void onImageSaved(@NonNull ImageCapture.OutputFileResults results) {
                        Intent data = new Intent();
                        data.putExtra(EXTRA_IMAGE_PATH, file.getAbsolutePath());
                        setResult(RESULT_OK, data);
                        finish();
                    }

                    @Override
                    public void onError(@NonNull ImageCaptureException exc) {
                        SecureLog.e("Capture failed", exc);
                        runOnUiThread(() -> Toast.makeText(ScanActivity.this,
                                R.string.capture_error, Toast.LENGTH_LONG).show());
                    }
                });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (cameraExecutor != null) {
            cameraExecutor.shutdown();
        }
    }
}
