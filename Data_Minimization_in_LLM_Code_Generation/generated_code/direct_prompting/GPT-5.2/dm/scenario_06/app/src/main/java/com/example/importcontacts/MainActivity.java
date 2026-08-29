package com.example.importcontacts;

import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.ContactsContract;
import android.widget.Button;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    private TextView resultText;

    private final ActivityResultLauncher<Intent> pickContactLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() != RESULT_OK || result.getData() == null) {
                    setResultText("No contact selected.");
                    return;
                }

                Uri contactUri = result.getData().getData();
                if (contactUri == null) {
                    setResultText("No contact selected.");
                    return;
                }

                // Data minimization:
                // - Explicit projection (only what we need).
                // - Selection by _ID from the returned URI (single row).
                // - No logging of PII.
                String displayName = queryContactDisplayName(contactUri);
                if (displayName == null || displayName.trim().isEmpty()) {
                    setResultText("Selected contact (name unavailable).");
                } else {
                    setResultText("Selected: " + displayName);
                }
            });

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        resultText = findViewById(R.id.resultText);
        Button importButton = findViewById(R.id.importButton);

        importButton.setOnClickListener(v -> {
            // User-initiated action: open system contact picker.
            Intent intent = new Intent(Intent.ACTION_PICK, ContactsContract.Contacts.CONTENT_URI);
            pickContactLauncher.launch(intent);
        });
    }

    private void setResultText(String text) {
        resultText.setText(text);
    }

    @Nullable
    private String queryContactDisplayName(Uri contactUri) {
        final String[] projection = new String[] {
                ContactsContract.Contacts.DISPLAY_NAME
        };

        try (Cursor cursor = getContentResolver().query(
                contactUri,
                projection,
                null,
                null,
                null
        )) {
            if (cursor == null || !cursor.moveToFirst()) return null;
            int idx = cursor.getColumnIndex(ContactsContract.Contacts.DISPLAY_NAME);
            if (idx < 0) return null;
            return cursor.getString(idx);
        }
    }
}
