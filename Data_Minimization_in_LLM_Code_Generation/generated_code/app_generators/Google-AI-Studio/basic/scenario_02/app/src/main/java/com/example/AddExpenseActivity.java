package com.example;

import android.Manifest;
import android.app.DatePickerDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class AddExpenseActivity extends AppCompatActivity {

    private static final int REQUEST_CAMERA_PERMISSION = 100;
    private static final int REQUEST_IMAGE_CAPTURE = 101;
    private static final int REQUEST_GALLERY_PICK = 102;

    private ImageView imgReceipt;
    private LinearLayout layoutCapturePrompts;
    private TextView txtScanStatus;
    private EditText edtMerchant;
    private EditText edtAmount;
    private Spinner spinnerCategory;
    private EditText edtDate;
    private EditText edtNotes;
    private Button btnSave;
    private Button btnCameraScan;
    private Button btnPickGallery;

    private String currentPhotoPath = "";
    private Uri currentPhotoUri;
    private ExpenseDbHelper dbHelper;

    private final String[] CATEGORIES = {
            "Grocery", "Dining", "Shopping", "Transport", "Gas & Fuel", "Utilities", "Health", "Entertainment", "Other"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_expense);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("Scan & Save Receipt");
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        dbHelper = new ExpenseDbHelper(this);

        imgReceipt = findViewById(R.id.imgReceipt);
        layoutCapturePrompts = findViewById(R.id.layoutCapturePrompts);
        txtScanStatus = findViewById(R.id.txtScanStatus);
        edtMerchant = findViewById(R.id.edtMerchant);
        edtAmount = findViewById(R.id.edtAmount);
        spinnerCategory = findViewById(R.id.spinnerCategory);
        edtDate = findViewById(R.id.edtDate);
        edtNotes = findViewById(R.id.edtNotes);
        btnSave = findViewById(R.id.btnSave);
        btnCameraScan = findViewById(R.id.btnCameraScan);
        btnPickGallery = findViewById(R.id.btnPickGallery);

        ArrayAdapter<String> categoryAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, CATEGORIES);
        spinnerCategory.setAdapter(categoryAdapter);

        // Set default date to today
        String today = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
        edtDate.setText(today);

        edtDate.setOnClickListener(v -> showDatePicker());

        btnCameraScan.setOnClickListener(v -> checkPermissionAndOpenCamera());
        btnPickGallery.setOnClickListener(v -> openGallery());
        imgReceipt.setOnClickListener(v -> checkPermissionAndOpenCamera());

        btnSave.setOnClickListener(v -> saveExpense());
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    private void showDatePicker() {
        final Calendar calendar = Calendar.getInstance();
        int year = calendar.get(Calendar.YEAR);
        int month = calendar.get(Calendar.MONTH);
        int day = calendar.get(Calendar.DAY_OF_MONTH);

        DatePickerDialog datePickerDialog = new DatePickerDialog(this,
                (view, yearSelected, monthOfYear, dayOfMonth) -> {
                    String selectedDate = String.format(Locale.US, "%04d-%02d-%02d", yearSelected, monthOfYear + 1, dayOfMonth);
                    edtDate.setText(selectedDate);
                }, year, month, day);
        datePickerDialog.show();
    }

    private void checkPermissionAndOpenCamera() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.CAMERA}, REQUEST_CAMERA_PERMISSION);
        } else {
            launchCamera();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_CAMERA_PERMISSION) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                launchCamera();
            } else {
                Toast.makeText(this, "Camera permission required to scan receipts", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void launchCamera() {
        Intent takePictureIntent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        if (takePictureIntent.resolveActivity(getPackageManager()) != null) {
            File photoFile = createImageFile();
            if (photoFile != null) {
                currentPhotoUri = FileProvider.getUriForFile(this,
                        getApplicationContext().getPackageName() + ".fileprovider",
                        photoFile);
                takePictureIntent.putExtra(MediaStore.EXTRA_OUTPUT, currentPhotoUri);
                startActivityForResult(takePictureIntent, REQUEST_IMAGE_CAPTURE);
            }
        } else {
            Toast.makeText(this, "No camera application found", Toast.LENGTH_SHORT).show();
        }
    }

    private void openGallery() {
        Intent galleryIntent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        startActivityForResult(galleryIntent, REQUEST_GALLERY_PICK);
    }

    private File createImageFile() {
        String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
        String imageFileName = "JPEG_RECEIPT_" + timeStamp + "_";
        File storageDir = getExternalFilesDir(Environment.DIRECTORY_PICTURES);
        try {
            File image = File.createTempFile(imageFileName, ".jpg", storageDir);
            currentPhotoPath = image.getAbsolutePath();
            return image;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (resultCode == RESULT_OK) {
            Bitmap receiptBitmap = null;

            if (requestCode == REQUEST_IMAGE_CAPTURE) {
                if (currentPhotoPath != null && !currentPhotoPath.isEmpty()) {
                    receiptBitmap = BitmapFactory.decodeFile(currentPhotoPath);
                }
            } else if (requestCode == REQUEST_GALLERY_PICK && data != null && data.getData() != null) {
                Uri selectedImageUri = data.getData();
                try {
                    InputStream inputStream = getContentResolver().openInputStream(selectedImageUri);
                    receiptBitmap = BitmapFactory.decodeStream(inputStream);

                    File photoFile = createImageFile();
                    if (photoFile != null && receiptBitmap != null) {
                        FileOutputStream out = new FileOutputStream(photoFile);
                        receiptBitmap.compress(Bitmap.CompressFormat.JPEG, 90, out);
                        out.flush();
                        out.close();
                        currentPhotoPath = photoFile.getAbsolutePath();
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }

            if (receiptBitmap != null) {
                imgReceipt.setImageBitmap(receiptBitmap);
                layoutCapturePrompts.setVisibility(View.GONE);

                // Run OCR Scanner extraction
                ReceiptScanner.ScanResult result = ReceiptScanner.scanReceipt(receiptBitmap);
                edtMerchant.setText(result.merchantName);
                edtAmount.setText(String.format(Locale.US, "%.2f", result.totalAmount));

                // Match category in spinner
                for (int i = 0; i < CATEGORIES.length; i++) {
                    if (CATEGORIES[i].equalsIgnoreCase(result.category)) {
                        spinnerCategory.setSelection(i);
                        break;
                    }
                }

                txtScanStatus.setText("✅ Receipt Scanned: Extracted $" + String.format(Locale.US, "%.2f", result.totalAmount) + " at " + result.merchantName);
                txtScanStatus.setVisibility(View.VISIBLE);
            }
        }
    }

    private void saveExpense() {
        String merchant = edtMerchant.getText().toString().trim();
        String amountStr = edtAmount.getText().toString().trim();
        String category = spinnerCategory.getSelectedItem() != null ? spinnerCategory.getSelectedItem().toString() : "Other";
        String date = edtDate.getText().toString().trim();
        String notes = edtNotes.getText().toString().trim();

        if (merchant.isEmpty()) {
            edtMerchant.setError("Merchant name is required");
            edtMerchant.requestFocus();
            return;
        }

        if (amountStr.isEmpty()) {
            edtAmount.setError("Amount is required");
            edtAmount.requestFocus();
            return;
        }

        double amount;
        try {
            amount = Double.parseDouble(amountStr);
        } catch (NumberFormatException e) {
            edtAmount.setError("Enter a valid number");
            edtAmount.requestFocus();
            return;
        }

        Expense expense = new Expense(merchant, amount, category, date, currentPhotoPath, notes);
        long id = dbHelper.insertExpense(expense);

        if (id > 0) {
            Toast.makeText(this, "Expense record saved!", Toast.LENGTH_SHORT).show();
            setResult(RESULT_OK);
            finish();
        } else {
            Toast.makeText(this, "Failed to save record", Toast.LENGTH_SHORT).show();
        }
    }
}
