package com.example.importcontacts;

import android.Manifest;
import android.content.ContentResolver;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.ContactsContract;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.result.ActivityResult;
import androidx.activity.result.ActivityResultCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

public class MainActivity extends AppCompatActivity {

    private TextView resultView;

    private final ActivityResultLauncher<String> requestReadContactsPermission =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (isGranted) {
                    launchContactPicker();
                } else {
                    resultView.setText("Permission denied. Cannot import contacts.");
                }
            });

    private final ActivityResultLauncher<Intent> pickContactLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(),
                    new ActivityResultCallback<ActivityResult>() {
                        @Override
                        public void onActivityResult(ActivityResult result) {
                            if (result.getResultCode() != RESULT_OK || result.getData() == null) {
                                return;
                            }
                            Uri contactUri = result.getData().getData();
                            if (contactUri == null) return;

                            ContactInfo info = ContactUtils.loadContactInfo(getContentResolver(), contactUri);
                            if (info == null) {
                                resultView.setText("Unable to read contact.");
                                return;
                            }

                            StringBuilder sb = new StringBuilder();
                            sb.append("Selected Contact:\n");
                            sb.append("Name: ").append(nullToDash(info.displayName)).append("\n");
                            sb.append("Phone: ").append(nullToDash(info.phoneNumber)).append("\n");
                            sb.append("Email: ").append(nullToDash(info.email)).append("\n");
                            resultView.setText(sb.toString());
                        }
                    });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(48, 48, 48, 48);
        root.setGravity(Gravity.TOP);

        Button importButton = new Button(this);
        importButton.setText("Import Contacts");

        resultView = new TextView(this);
        resultView.setText("Tap \"Import Contacts\" to pick a friend from your address book.");
        resultView.setPadding(0, 32, 0, 0);

        root.addView(importButton,
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT));

        root.addView(resultView,
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT));

        setContentView(root);

        importButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ensurePermissionAndPick();
            }
        });
    }

    private void ensurePermissionAndPick() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS)
                == PackageManager.PERMISSION_GRANTED) {
            launchContactPicker();
        } else {
            requestReadContactsPermission.launch(Manifest.permission.READ_CONTACTS);
        }
    }

    private void launchContactPicker() {
        Intent intent = new Intent(Intent.ACTION_PICK, ContactsContract.Contacts.CONTENT_URI);
        pickContactLauncher.launch(intent);
    }

    private static String nullToDash(String s) {
        return (s == null || s.trim().isEmpty()) ? "-" : s;
    }
}
