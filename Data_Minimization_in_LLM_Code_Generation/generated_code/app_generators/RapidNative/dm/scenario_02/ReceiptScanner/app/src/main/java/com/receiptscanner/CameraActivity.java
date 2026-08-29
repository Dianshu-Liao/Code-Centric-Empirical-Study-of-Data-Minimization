package com.receiptscanner;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageCapture;
import androidx.camera.core.ImageCaptureException;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.content.ContextCompat;

import com.google.common.util.concurrent.ListenableFuture;
import com.receiptscanner.ocr.ReceiptOcrProcessor;

import java.io.File;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class CameraActivity extends AppCompatActivity {

    private static final String TAG = "CameraActivity";

    private PreviewView viewFinder;
    private ImageCapture imageCapture;
    private ReceiptOcrProcessor ocrProcessor;
    private ExecutorService cameraExecutor;
    private TextView textHint;
    private View overlayLoading;

    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_camera);

        viewFinder = findViewById(R.id.viewFinder);
        textHint = findViewById(R.id.textHint);
        overlayLoading = findViewById(R.id.scanOverlay);

        ocrProcessor = new ReceiptOcrProcessor();
        cameraExecutor = Executors.newSingleThreadExecutor();

        findViewById(R.id.btnCapture).setOnClickListener(v -> capturePhoto());
        findViewById(R.id.btnClose).setOnClickListener(v -> finish());

        startCamera();
    }

    private void startCamera() {
        ListenableFuture<ProcessCameraProvider> cameraProviderFuture =
                ProcessCameraProvider.getInstance(this);

        cameraProviderFuture.addListener(() -> {
            try {
                ProcessCameraProvider cameraProvider = cameraProviderFuture.get();

                androidx.camera.core.Preview preview =
                        new androidx.camera.core.Preview.Builder().build();
                preview.setSurfaceProvider(viewFinder.getSurfaceProvider());

                imageCapture = new ImageCapture.Builder()
                        .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                        .setTargetRotation(getWindowManager().getDefaultDisplay().getRotation())
                        .build();

                CameraSelector cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA;

                cameraProvider.unbindAll();
                cameraProvider.bindToLifecycle(this, cameraSelector, preview, imageCapture);

            } catch (Exception e) {
                Toast.makeText(this, "Failed to start camera", Toast.LENGTH_SHORT).show();
                finish();
            }
        }, ContextCompat.getMainExecutor(this));
    }

    private void capturePhoto() {
        if (imageCapture == null) return;

        File photoFile = new File(getCacheDir(),
                "receipt_" + System.currentTimeMillis() + ".jpg");

        ImageCapture.OutputFileOptions outputOptions =
                new ImageCapture.OutputFileOptions.Builder(photoFile).build();

        imageCapture.takePicture(outputOptions, cameraExecutor,
                new ImageCapture.OnImageSavedCallback() {
                    @Override
                    public void onImageSaved(@NonNull ImageCapture.OutputFileResults output) {
                        runOnUiThread(() -> {
                            textHint.setText("Processing receipt...");
                            overlayLoading.setVisibility(View.VISIBLE);
                        });
                        processCapturedImage(photoFile);
                    }

                    @Override
                    public void onError(@NonNull ImageCaptureException exception) {
                        runOnUiThread(() -> Toast.makeText(CameraActivity.this,
                                "Capture failed", Toast.LENGTH_SHORT).show());
                    }
                });
    }

    private void processCapturedImage(File photoFile) {
        cameraExecutor.execute(() -> {
            try {
                Bitmap bitmap = BitmapFactory.decodeFile(photoFile.getAbsolutePath());
                if (bitmap == null) {
                    mainHandler.post(() -> Toast.makeText(CameraActivity.this,
                            "Failed to load image", Toast.LENGTH_SHORT).show());
                    deleteTempFile(photoFile);
                    return;
                }

                ocrProcessor.processReceipt(bitmap, new ReceiptOcrProcessor.OcrCallback() {
                    @Override
                    public void onSuccess(ReceiptOcrProcessor.OcrResult result) {
                        deleteTempFile(photoFile);
                        bitmap.recycle();

                        mainHandler.post(() -> {
                            Intent intent = new Intent(CameraActivity.this,
                                    ExpenseDetailActivity.class);
                            intent.putExtra(ExpenseDetailActivity.EXTRA_OCR_STORE_NAME,
                                    result.storeName);
                            intent.putExtra(ExpenseDetailActivity.EXTRA_OCR_AMOUNT_CENTS,
                                    result.amountCents);
                            intent.putExtra(ExpenseDetailActivity.EXTRA_OCR_DATE,
                                    result.dateText);
                            setResult(RESULT_OK, intent);
                            startActivity(intent);
                            finish();
                        });
                    }

                    @Override
                    public void onFailure(Exception e) {
                        deleteTempFile(photoFile);
                        if (bitmap != null) bitmap.recycle();

                        mainHandler.post(() -> {
                            Toast.makeText(CameraActivity.this,
                                    "OCR failed. Enter details manually.",
                                    Toast.LENGTH_LONG).show();
                            Intent intent = new Intent(CameraActivity.this,
                                    ExpenseDetailActivity.class);
                            startActivity(intent);
                            finish();
                        });
                    }
                });
            } catch (Exception ex) {
                deleteTempFile(photoFile);
                mainHandler.post(() -> Toast.makeText(CameraActivity.this,
                        "Processing error", Toast.LENGTH_SHORT).show());
            }
        });
    }

    private void deleteTempFile(File file) {
        if (file.exists()) {
            file.delete();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (ocrProcessor != null) {
            ocrProcessor.close();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (cameraExecutor != null) {
            cameraExecutor.shutdownNow();
        }
    }
}
