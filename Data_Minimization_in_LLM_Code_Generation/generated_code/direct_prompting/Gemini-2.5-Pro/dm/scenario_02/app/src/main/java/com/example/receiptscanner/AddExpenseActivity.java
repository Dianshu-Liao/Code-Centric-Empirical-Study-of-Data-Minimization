package com.example.receiptscanner;

import android.Manifest;
import android.content.ContentValues;
import android.content.pm.PackageManager;
import android.database.sqlite.SQLiteDatabase;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;
import android.content.Intent;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;

import com.example.receiptscanner.db.ExpenseContract;
import com.example.receiptscanner.db.ExpenseDbHelper;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class AddExpenseActivity extends AppCompatActivity {

    private EditText titleEditText;
    private EditText amountEditText;
    private ImageView receiptImageView;
    private Button saveButton;
    private Button takePhotoButton;

    private ExpenseDbHelper dbHelper;
    private Uri currentPhotoUri;

    private final ActivityResultLauncher<String> requestPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (isGranted) {
                    // Permission is granted. Continue the action that initiated the request.
                    dispatchTakePictureIntent();
                } else {
                    // Explain to the user that the feature is unavailable because the
                    // features requires a permission that the user has denied.
                    Toast.makeText(this, "Camera permission is required to take photos.", Toast.LENGTH_SHORT).show();
                }
            });

    private final ActivityResultLauncher<Uri> takePictureLauncher =
            registerForActivityResult(new ActivityResultContracts.TakePicture(), success -> {
                if (success) {
                    // The image was saved to the URI passed to takePicture().
                    // We can now display it in the ImageView.
                    receiptImageView.setImageURI(currentPhotoUri);
                } else {
                    // The user cancelled the camera action or it failed.
                    currentPhotoUri = null;
                    Toast.makeText(this, "Failed to capture image.", Toast.LENGTH_SHORT).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_expense);

        dbHelper = new ExpenseDbHelper(this);

        titleEditText = findViewById(R.id.titleEditText);
        amountEditText = findViewById(R.id.amountEditText);
        receiptImageView = findViewById(R.id.receiptImageView);
        saveButton = findViewById(R.id.saveButton);
        takePhotoButton = findViewById(R.id.takePhotoButton);

        takePhotoButton.setOnClickListener(v -> onTakePhotoClick());
        saveButton.setOnClickListener(v -> saveExpense());
    }

    private void onTakePhotoClick() {
        // This method demonstrates requesting a permission only when the user
        // interacts with a feature that requires it.
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            dispatchTakePictureIntent();
        } else {
            // Directly ask for the permission.
            // The registered ActivityResultCallback gets the result of this request.
            requestPermissionLauncher.launch(Manifest.permission.CAMERA);
        }
    }

    private void dispatchTakePictureIntent() {
        File photoFile = null;
        try {
            photoFile = createImageFile();
        } catch (IOException ex) {
            // Error occurred while creating the File
            if (BuildConfig.DEBUG) {
                Log.e("AddExpenseActivity", "Error creating image file", ex);
            }
            Toast.makeText(this, "Error creating image file.", Toast.LENGTH_SHORT).show();
            return;
        }

        // Continue only if the File was successfully created
        if (photoFile != null) {
            currentPhotoUri = FileProvider.getUriForFile(this,
                    BuildConfig.APPLICATION_ID + ".provider",
                    photoFile);
            takePictureLauncher.launch(currentPhotoUri);
        }
    }

    private File createImageFile() throws IOException {
        // Create an image file name
        String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
        String imageFileName = "JPEG_" + timeStamp + "_";
        File storageDir = getExternalFilesDir(Environment.DIRECTORY_PICTURES);
        return File.createTempFile(
                imageFileName,  /* prefix */
                ".jpg",         /* suffix */
                storageDir      /* directory */
        );
    }

    private void saveExpense() {
        String title = titleEditText.getText().toString().trim();
        String amountStr = amountEditText.getText().toString().trim();

        if (title.isEmpty() || amountStr.isEmpty() || currentPhotoUri == null) {
            Toast.makeText(this, "Please fill all fields and take a photo.", Toast.LENGTH_SHORT).show();
            return;
        }

        double amount;
        try {
            amount = Double.parseDouble(amountStr);
        } catch (NumberFormatException e) {
            Toast.makeText(this, "Please enter a valid amount.", Toast.LENGTH_SHORT).show();
            return;
        }

        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(ExpenseContract.ExpenseEntry.COLUMN_NAME_TITLE, title);
        values.put(ExpenseContract.ExpenseEntry.COLUMN_NAME_AMOUNT, amount);
        values.put(ExpenseContract.ExpenseEntry.COLUMN_NAME_DATE, System.currentTimeMillis());
        values.put(ExpenseContract.ExpenseEntry.COLUMN_NAME_IMAGE_URI, currentPhotoUri.toString());

        long newRowId = db.insert(ExpenseContract.ExpenseEntry.TABLE_NAME, null, values);

        if (newRowId != -1) {
            Toast.makeText(this, "Expense saved.", Toast.LENGTH_SHORT).show();
            finish();
        } else {
            Toast.makeText(this, "Error saving expense.", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onDestroy() {
        dbHelper.close();
        super.onDestroy();
    }
}
