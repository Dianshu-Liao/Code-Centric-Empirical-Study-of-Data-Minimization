package com.example.receiptexpense;

import android.content.ContentValues;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;

import java.io.File;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "ReceiptExpense";
    private static final long RETENTION_MS = 90L * 24L * 60L * 60L * 1000L; // 90 days

    private ImageView receiptPreview;
    private TextView statusText;
    private EditText merchantInput;
    private EditText amountInput;
    private Button scanButton;
    private Button saveButton;
    private Button listButton;
    private Button cleanupButton;

    private Uri pendingPhotoUri;
    private String pendingPhotoPath;

    private ExpenseDbHelper db;

    private final ActivityResultLauncher<Intent> cameraLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK) {
                    if (!TextUtils.isEmpty(pendingPhotoPath)) {
                        receiptPreview.setImageURI(Uri.fromFile(new File(pendingPhotoPath)));
                        statusText.setText(getString(R.string.photo_captured));
                    } else {
                        statusText.setText(getString(R.string.photo_failed));
                    }
                } else {
                    statusText.setText(getString(R.string.photo_cancelled));
                    pendingPhotoUri = null;
                    pendingPhotoPath = null;
                }
            });

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        receiptPreview = findViewById(R.id.receiptPreview);
        statusText = findViewById(R.id.statusText);
        merchantInput = findViewById(R.id.merchantInput);
        amountInput = findViewById(R.id.amountInput);
        scanButton = findViewById(R.id.scanButton);
        saveButton = findViewById(R.id.saveButton);
        listButton = findViewById(R.id.listButton);
        cleanupButton = findViewById(R.id.cleanupButton);

        db = new ExpenseDbHelper(this);

        // Retention cleanup on app start (local-only, bounded).
        cleanupExpired();

        scanButton.setOnClickListener(v -> onScanReceiptClicked());
        saveButton.setOnClickListener(v -> onSaveClicked());
        listButton.setOnClickListener(v -> onListClicked());
        cleanupButton.setOnClickListener(v -> {
            int deleted = cleanupExpired();
            statusText.setText(getString(R.string.cleanup_done, deleted));
        });
    }

    private void onScanReceiptClicked() {
        // User-initiated action: launch system camera without requesting CAMERA permission.
        try {
            File photoFile = ReceiptStorage.createNewReceiptImageFile(this);
            pendingPhotoPath = photoFile.getAbsolutePath();
            pendingPhotoUri = FileProvider.getUriForFile(
                    this,
                    BuildConfig.APPLICATION_ID + ".fileprovider",
                    photoFile
            );

            Intent intent = new Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE);
            intent.putExtra(android.provider.MediaStore.EXTRA_OUTPUT, pendingPhotoUri);
            intent.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_READ_URI_PERMISSION);

            if (intent.resolveActivity(getPackageManager()) != null) {
                statusText.setText(getString(R.string.opening_camera));
                cameraLauncher.launch(intent);
            } else {
                statusText.setText(getString(R.string.no_camera_app));
                pendingPhotoUri = null;
                pendingPhotoPath = null;
            }
        } catch (Exception e) {
            if (BuildConfig.DEBUG) Log.e(TAG, "Failed to start camera", e);
            statusText.setText(getString(R.string.photo_failed));
            pendingPhotoUri = null;
            pendingPhotoPath = null;
        }
    }

    private void onSaveClicked() {
        String merchant = merchantInput.getText().toString().trim();
        String amountStr = amountInput.getText().toString().trim();

        if (TextUtils.isEmpty(merchant)) {
            statusText.setText(getString(R.string.err_merchant_required));
            return;
        }
        if (TextUtils.isEmpty(amountStr)) {
            statusText.setText(getString(R.string.err_amount_required));
            return;
        }
        if (TextUtils.isEmpty(pendingPhotoPath) || !(new File(pendingPhotoPath).exists())) {
            statusText.setText(getString(R.string.err_photo_required));
            return;
        }

        BigDecimal amount;
        try {
            amount = new BigDecimal(amountStr).setScale(2, RoundingMode.HALF_UP);
        } catch (Exception e) {
            statusText.setText(getString(R.string.err_amount_invalid));
            return;
        }

        long now = System.currentTimeMillis();

        ContentValues values = new ContentValues();
        values.put(ExpenseContract.ExpenseEntry.COL_CREATED_AT, now);
        values.put(ExpenseContract.ExpenseEntry.COL_MERCHANT, merchant);
        values.put(ExpenseContract.ExpenseEntry.COL_AMOUNT_CENTS, amount.movePointRight(2).longValueExact());
        values.put(ExpenseContract.ExpenseEntry.COL_RECEIPT_PATH, pendingPhotoPath);

        long id = db.getWritableDatabase().insert(ExpenseContract.ExpenseEntry.TABLE, null, values);
        if (id > 0) {
            statusText.setText(getString(R.string.saved_ok, id));
            // Minimize retained UI state
            merchantInput.setText("");
            amountInput.setText("");
            pendingPhotoUri = null;
            pendingPhotoPath = null;
            receiptPreview.setImageDrawable(null);
        } else {
            statusText.setText(getString(R.string.saved_failed));
        }
    }

    private void onListClicked() {
        // Explicit projection + bounded results (LIMIT) to minimize data access.
        String[] projection = new String[] {
                ExpenseContract.ExpenseEntry._ID,
                ExpenseContract.ExpenseEntry.COL_CREATED_AT,
                ExpenseContract.ExpenseEntry.COL_MERCHANT,
                ExpenseContract.ExpenseEntry.COL_AMOUNT_CENTS
        };

        String orderBy = ExpenseContract.ExpenseEntry.COL_CREATED_AT + " DESC";
        String limit = "10";

        Cursor c = null;
        try {
            c = db.queryExpenses(projection, null, null, orderBy, limit);
            StringBuilder sb = new StringBuilder();
            sb.append(getString(R.string.last_records_header)).append("\n");

            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US);

            while (c.moveToNext()) {
                long id = c.getLong(c.getColumnIndexOrThrow(ExpenseContract.ExpenseEntry._ID));
                long createdAt = c.getLong(c.getColumnIndexOrThrow(ExpenseContract.ExpenseEntry.COL_CREATED_AT));
                String merchant = c.getString(c.getColumnIndexOrThrow(ExpenseContract.ExpenseEntry.COL_MERCHANT));
                long cents = c.getLong(c.getColumnIndexOrThrow(ExpenseContract.ExpenseEntry.COL_AMOUNT_CENTS));

                BigDecimal amt = new BigDecimal(cents).movePointLeft(2).setScale(2, RoundingMode.HALF_UP);
                sb.append("#").append(id)
                        .append("  ")
                        .append(sdf.format(new Date(createdAt)))
                        .append("  ")
                        .append(merchant)
                        .append("  $")
                        .append(amt.toPlainString())
                        .append("\n");
            }

            statusText.setText(sb.toString());
        } finally {
            if (c != null) c.close();
        }
    }

    private int cleanupExpired() {
        long cutoff = System.currentTimeMillis() - RETENTION_MS;

        // First, find receipt paths for rows to delete (explicit projection + predicate).
        String[] projection = new String[] {
                ExpenseContract.ExpenseEntry._ID,
                ExpenseContract.ExpenseEntry.COL_RECEIPT_PATH
        };
        String selection = ExpenseContract.ExpenseEntry.COL_CREATED_AT + " < ?";
        String[] selectionArgs = new String[] { String.valueOf(cutoff) };

        Cursor c = null;
        int deletedRows;
        try {
            c = db.queryExpenses(projection, selection, selectionArgs, null, null);
            while (c.moveToNext()) {
                String path = c.getString(c.getColumnIndexOrThrow(ExpenseContract.ExpenseEntry.COL_RECEIPT_PATH));
                ReceiptStorage.safeDeleteFile(path);
            }
        } finally {
            if (c != null) c.close();
        }

        deletedRows = db.getWritableDatabase().delete(
                ExpenseContract.ExpenseEntry.TABLE,
                selection,
                selectionArgs
        );
        return deletedRows;
    }
}
