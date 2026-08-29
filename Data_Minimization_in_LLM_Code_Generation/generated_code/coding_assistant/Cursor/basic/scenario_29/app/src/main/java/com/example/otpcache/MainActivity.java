package com.example.otpcache;

import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class MainActivity extends AppCompatActivity {
    private EditText targetInput;
    private EditText codeInput;
    private EditText ttlInput;
    private TextView emptyHintView;
    private VerificationCodeDbHelper dbHelper;
    private VerificationCodeAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        targetInput = findViewById(R.id.inputTarget);
        codeInput = findViewById(R.id.inputCode);
        ttlInput = findViewById(R.id.inputTtlMinutes);
        Button saveButton = findViewById(R.id.buttonSave);
        Button clearExpiredButton = findViewById(R.id.buttonClearExpired);
        emptyHintView = findViewById(R.id.textEmptyState);

        RecyclerView recyclerView = findViewById(R.id.recyclerCodes);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        dbHelper = new VerificationCodeDbHelper(this);
        adapter = new VerificationCodeAdapter(this::consumeCode);
        recyclerView.setAdapter(adapter);

        saveButton.setOnClickListener(v -> saveCode());
        clearExpiredButton.setOnClickListener(v -> {
            int deleted = dbHelper.purgeExpired();
            Toast.makeText(this, "Removed expired: " + deleted, Toast.LENGTH_SHORT).show();
            refreshList();
        });

        refreshList();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshList();
    }

    private void saveCode() {
        String target = targetInput.getText().toString().trim();
        String code = codeInput.getText().toString().trim();
        String ttlMinutesString = ttlInput.getText().toString().trim();

        if (TextUtils.isEmpty(target) || TextUtils.isEmpty(code)) {
            Toast.makeText(this, "Target and code are required", Toast.LENGTH_SHORT).show();
            return;
        }

        long ttlMinutes = 5L;
        if (!TextUtils.isEmpty(ttlMinutesString)) {
            try {
                ttlMinutes = Long.parseLong(ttlMinutesString);
            } catch (NumberFormatException ignored) {
                Toast.makeText(this, "Invalid TTL, using 5 minutes", Toast.LENGTH_SHORT).show();
            }
        }
        if (ttlMinutes <= 0) {
            ttlMinutes = 5L;
        }

        long id = dbHelper.insertCode(target, code, ttlMinutes * 60_000L);
        if (id > 0) {
            codeInput.setText("");
            Toast.makeText(this, "Code stored temporarily", Toast.LENGTH_SHORT).show();
            refreshList();
        } else {
            Toast.makeText(this, "Failed to store code", Toast.LENGTH_SHORT).show();
        }
    }

    private void consumeCode(VerificationCodeRecord record) {
        int removed = dbHelper.consumeCode(record.getId());
        if (removed > 0) {
            Toast.makeText(this, "Code consumed and removed", Toast.LENGTH_SHORT).show();
            refreshList();
        } else {
            Toast.makeText(this, "Code no longer available", Toast.LENGTH_SHORT).show();
        }
    }

    private void refreshList() {
        dbHelper.purgeExpired();
        List<VerificationCodeRecord> activeCodes = dbHelper.getActiveCodes();
        adapter.setItems(activeCodes);
        emptyHintView.setText(activeCodes.isEmpty() ? "No active verification codes" : "");
    }
}
