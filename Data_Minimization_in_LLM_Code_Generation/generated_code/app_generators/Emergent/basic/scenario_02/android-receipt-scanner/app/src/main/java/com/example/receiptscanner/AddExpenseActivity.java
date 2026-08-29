package com.example.receiptscanner;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/**
 * Screen for capturing a receipt photo with the camera and typing the
 * expense details manually before saving them locally.
 */
public class AddExpenseActivity extends AppCompatActivity {

    private EditText merchantInput;
    private EditText amountInput;
    private EditText dateInput;
    private EditText noteInput;
    private ImageView receiptPreview;

    private String currentPhotoPath;
    private Uri photoUri;

    private final SimpleDateFormat dateFormat =
            new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());

    // --- Activity result launchers ---

    private final ActivityResultLauncher<String> requestCameraPermission =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) {
                    launchCamera();
                } else {
                    showPermissionDenied();
                }
            });

    private final ActivityResultLauncher<Uri> takePicture =
            registerForActivityResult(new ActivityResultContracts.TakePicture(), success -> {
                if (success != null && success) {
                    showPreview();
                } else {
                    // discard the empty file created for the capture
                    if (currentPhotoPath != null) {
                        File f = new File(currentPhotoPath);
                        if (f.exists() && f.length() == 0) {
                            f.delete();
                        }
                    }
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_expense);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle(R.string.add_expense);
        }

        merchantInput = findViewById(R.id.input_merchant);
        amountInput = findViewById(R.id.input_amount);
        dateInput = findViewById(R.id.input_date);
        noteInput = findViewById(R.id.input_note);
        receiptPreview = findViewById(R.id.image_preview);

        // default date to today
        dateInput.setText(dateFormat.format(new Date()));
        dateInput.setOnClickListener(v -> showDatePicker());

        Button scanButton = findViewById(R.id.button_scan);
        scanButton.setOnClickListener(v -> onScanClicked());

        Button saveButton = findViewById(R.id.button_save);
        saveButton.setOnClickListener(v -> onSaveClicked());
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    // --- Camera flow ---

    private void onScanClicked() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED) {
            launchCamera();
            return;
        }

        if (shouldShowRequestPermissionRationale(Manifest.permission.CAMERA)) {
            new AlertDialog.Builder(this)
                    .setTitle(R.string.camera_permission_title)
                    .setMessage(R.string.camera_permission_rationale)
                    .setPositiveButton(R.string.allow,
                            (d, w) -> requestCameraPermission.launch(Manifest.permission.CAMERA))
                    .setNegativeButton(R.string.cancel, null)
                    .show();
        } else {
            requestCameraPermission.launch(Manifest.permission.CAMERA);
        }
    }

    private void launchCamera() {
        try {
            File photoFile = createImageFile();
            currentPhotoPath = photoFile.getAbsolutePath();
            photoUri = FileProvider.getUriForFile(
                    this,
                    getPackageName() + ".fileprovider",
                    photoFile);
            takePicture.launch(photoUri);
        } catch (IOException e) {
            Toast.makeText(this, R.string.error_creating_file, Toast.LENGTH_SHORT).show();
        }
    }

    private File createImageFile() throws IOException {
        String stamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault())
                .format(new Date());
        String fileName = "RECEIPT_" + stamp + "_";
        File storageDir = getExternalFilesDir(null);
        return File.createTempFile(fileName, ".jpg", storageDir);
    }

    private void showPreview() {
        if (currentPhotoPath == null) {
            return;
        }
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inSampleSize = 2;
        Bitmap bitmap = BitmapFactory.decodeFile(currentPhotoPath, options);
        if (bitmap != null) {
            receiptPreview.setImageBitmap(bitmap);
            receiptPreview.setVisibility(View.VISIBLE);
            findViewById(R.id.text_preview_hint).setVisibility(View.GONE);
        }
    }

    private void showPermissionDenied() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.camera_permission_title)
                .setMessage(R.string.camera_permission_denied)
                .setPositiveButton(R.string.open_settings, (d, w) -> {
                    Intent intent = new Intent(
                            android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
                    intent.setData(Uri.fromParts("package", getPackageName(), null));
                    startActivity(intent);
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    // --- Date picker ---

    private void showDatePicker() {
        Calendar calendar = Calendar.getInstance();
        try {
            Date parsed = dateFormat.parse(dateInput.getText().toString());
            if (parsed != null) {
                calendar.setTime(parsed);
            }
        } catch (Exception ignored) {
        }

        new android.app.DatePickerDialog(this, (view, year, month, dayOfMonth) -> {
            Calendar picked = Calendar.getInstance();
            picked.set(year, month, dayOfMonth);
            dateInput.setText(dateFormat.format(picked.getTime()));
        },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)).show();
    }

    // --- Save flow ---

    private void onSaveClicked() {
        String merchant = merchantInput.getText().toString().trim();
        String amountStr = amountInput.getText().toString().trim();
        String date = dateInput.getText().toString().trim();
        String note = noteInput.getText().toString().trim();

        if (TextUtils.isEmpty(amountStr)) {
            amountInput.setError(getString(R.string.error_amount_required));
            amountInput.requestFocus();
            return;
        }

        double amount;
        try {
            amount = Double.parseDouble(amountStr);
        } catch (NumberFormatException e) {
            amountInput.setError(getString(R.string.error_amount_invalid));
            amountInput.requestFocus();
            return;
        }

        Expense expense = new Expense();
        expense.setMerchant(merchant);
        expense.setAmount(amount);
        expense.setDate(date);
        expense.setNote(note);
        expense.setImagePath(currentPhotoPath);
        expense.setCreatedAt(System.currentTimeMillis());

        ExpenseDbHelper dbHelper = new ExpenseDbHelper(this);
        long id = dbHelper.insertExpense(expense);

        if (id != -1) {
            Toast.makeText(this, R.string.expense_saved, Toast.LENGTH_SHORT).show();
            finish();
        } else {
            Toast.makeText(this, R.string.error_saving, Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString("photo_path", currentPhotoPath);
    }

    @Override
    protected void onRestoreInstanceState(@Nullable Bundle savedInstanceState) {
        super.onRestoreInstanceState(savedInstanceState);
        if (savedInstanceState != null) {
            currentPhotoPath = savedInstanceState.getString("photo_path");
            if (currentPhotoPath != null) {
                showPreview();
            }
        }
    }
}
