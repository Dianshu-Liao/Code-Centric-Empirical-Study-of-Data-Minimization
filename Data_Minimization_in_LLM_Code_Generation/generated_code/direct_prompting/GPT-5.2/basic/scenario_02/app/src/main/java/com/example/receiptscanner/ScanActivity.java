package com.example.receiptscanner;

import android.Manifest;
import android.content.ContentValues;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.View;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageCapture;
import androidx.camera.core.ImageCaptureException;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.core.content.ContextCompat;

import com.example.receiptscanner.data.Expense;
import com.example.receiptscanner.data.ExpenseDbHelper;
import com.example.receiptscanner.databinding.ActivityScanBinding;
import com.example.receiptscanner.ocr.ReceiptParser;
import com.google.common.util.concurrent.ListenableFuture;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.Text;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;

import java.io.InputStream;
import java.util.concurrent.Executor;

public class ScanActivity extends AppCompatActivity {

    private ActivityScanBinding binding;

    private ImageCapture imageCapture;
    private Executor mainExecutor;
    private ExpenseDbHelper db;

    private final ActivityResultLauncher<String> cameraPermission =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) startCamera();
                else {
                    binding.txtStatus.setText(R.string.camera_permission_denied);
                    binding.btnCapture.setEnabled(false);
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityScanBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        db = new ExpenseDbHelper(this);
        mainExecutor = ContextCompat.getMainExecutor(this);

        binding.btnCapture.setOnClickListener(v -> capture());

        binding.btnSave.setOnClickListener(v -> saveExpense());

        binding.btnCancel.setOnClickListener(v -> finish());

        binding.btnSave.setEnabled(false);

        ensureCameraPermissionAndStart();
    }

    private void ensureCameraPermissionAndStart() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            startCamera();
        } else {
            cameraPermission.launch(Manifest.permission.CAMERA);
        }
    }

    private void startCamera() {
        ListenableFuture<ProcessCameraProvider> cameraProviderFuture = ProcessCameraProvider.getInstance(this);
        cameraProviderFuture.addListener(() -> {
            try {
                ProcessCameraProvider cameraProvider = cameraProviderFuture.get();

                Preview preview = new Preview.Builder().build();
                preview.setSurfaceProvider(binding.previewView.getSurfaceProvider());

                imageCapture = new ImageCapture.Builder()
                        .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                        .build();

                CameraSelector cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA;

                cameraProvider.unbindAll();
                cameraProvider.bindToLifecycle(this, cameraSelector, preview, imageCapture);

                binding.txtStatus.setText(R.string.ready_to_scan);
            } catch (Exception e) {
                binding.txtStatus.setText(getString(R.string.camera_start_failed, e.getMessage()));
                binding.btnCapture.setEnabled(false);
            }
        }, mainExecutor);
    }

    private void capture() {
        if (imageCapture == null) return;

        setBusy(true);
        binding.txtStatus.setText(R.string.capturing);

        Uri outputUri = createImageUri();
        if (outputUri == null) {
            setBusy(false);
            binding.txtStatus.setText(R.string.capture_failed);
            return;
        }

        ImageCapture.OutputFileOptions options =
                new ImageCapture.OutputFileOptions.Builder(getContentResolver(), outputUri, new ContentValues()).build();

        imageCapture.takePicture(options, mainExecutor, new ImageCapture.OnImageSavedCallback() {
            @Override
            public void onImageSaved(@NonNull ImageCapture.OutputFileResults outputFileResults) {
                binding.txtStatus.setText(R.string.processing_ocr);
                runOcr(outputUri);
            }

            @Override
            public void onError(@NonNull ImageCaptureException exception) {
                setBusy(false);
                binding.txtStatus.setText(getString(R.string.capture_failed_with_reason, exception.getMessage()));
            }
        });
    }

    private Uri createImageUri() {
        ContentValues values = new ContentValues();
        values.put(MediaStore.Images.Media.DISPLAY_NAME, "receipt_" + System.currentTimeMillis() + ".jpg");
        values.put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg");
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            values.put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/ReceiptScanner");
        }
        return getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
    }

    private void runOcr(Uri uri) {
        try {
            Bitmap bitmap = loadBitmap(uri);
            if (bitmap == null) {
                setBusy(false);
                binding.txtStatus.setText(R.string.ocr_failed);
                return;
            }

            binding.imgPreview.setImageBitmap(bitmap);
            binding.imgPreview.setVisibility(View.VISIBLE);

            InputImage image = InputImage.fromBitmap(bitmap, 0);

            TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                    .process(image)
                    .addOnSuccessListener(this::onOcrSuccess)
                    .addOnFailureListener(e -> {
                        setBusy(false);
                        binding.txtStatus.setText(getString(R.string.ocr_failed_with_reason, e.getMessage()));
                    });
        } catch (Exception e) {
            setBusy(false);
            binding.txtStatus.setText(getString(R.string.ocr_failed_with_reason, e.getMessage()));
        }
    }

    private Bitmap loadBitmap(Uri uri) {
        try (InputStream is = getContentResolver().openInputStream(uri)) {
            if (is == null) return null;
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inPreferredConfig = Bitmap.Config.ARGB_8888;
            return BitmapFactory.decodeStream(is, null, opts);
        } catch (Exception e) {
            return null;
        }
    }

    private void onOcrSuccess(Text text) {
        String raw = text.getText() == null ? "" : text.getText().trim();
        binding.edtRawText.setText(raw);

        ReceiptParser.ParsedReceipt parsed = ReceiptParser.parse(raw);

        binding.edtMerchant.setText(parsed.merchant);
        binding.edtAmount.setText(parsed.amountText);
        binding.edtDate.setText(parsed.dateText);

        binding.btnSave.setEnabled(true);
        setBusy(false);
        binding.txtStatus.setText(R.string.ocr_done_review);
    }

    private void saveExpense() {
        String merchant = binding.edtMerchant.getText() == null ? "" : binding.edtMerchant.getText().toString().trim();
        String amountStr = binding.edtAmount.getText() == null ? "" : binding.edtAmount.getText().toString().trim();
        String dateStr = binding.edtDate.getText() == null ? "" : binding.edtDate.getText().toString().trim();
        String raw = binding.edtRawText.getText() == null ? "" : binding.edtRawText.getText().toString();

        double amount = ReceiptParser.safeParseAmount(amountStr);

        if (amount <= 0.0) {
            binding.txtStatus.setText(R.string.invalid_amount);
            return;
        }
        if (merchant.isEmpty()) merchant = getString(R.string.unknown_merchant);

        Expense e = new Expense();
        e.merchant = merchant;
        e.amount = amount;
        e.dateText = dateStr;
        e.rawText = raw;

        long id = db.insert(e);
        if (id > 0) {
            finish();
        } else {
            binding.txtStatus.setText(R.string.save_failed);
        }
    }

    private void setBusy(boolean busy) {
        binding.progress.setVisibility(busy ? View.VISIBLE : View.GONE);
        binding.btnCapture.setEnabled(!busy);
        binding.btnSave.setEnabled(!busy && binding.btnSave.isEnabled());
    }
}
