package com.example;

import android.app.AlertDialog;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.adapter.VerificationCodeAdapter;
import com.example.db.CodeDatabaseHelper;
import com.example.model.VerificationCode;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.List;

public class MainActivity extends AppCompatActivity implements VerificationCodeAdapter.OnCodeDeleteListener {

    private RecyclerView rvCodes;
    private TextView tvEmptyState;
    private EditText etSearch;
    private FloatingActionButton fabAddCode;
    private ImageButton btnClearExpired;

    private CodeDatabaseHelper dbHelper;
    private VerificationCodeAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        dbHelper = new CodeDatabaseHelper(this);

        initViews();
        setupRecyclerView();
        setupListeners();
        loadCodes();
    }

    private void initViews() {
        rvCodes = findViewById(R.id.rvCodes);
        tvEmptyState = findViewById(R.id.tvEmptyState);
        etSearch = findViewById(R.id.etSearch);
        fabAddCode = findViewById(R.id.fabAddCode);
        btnClearExpired = findViewById(R.id.btnClearExpired);
    }

    private void setupRecyclerView() {
        adapter = new VerificationCodeAdapter(this, this);
        rvCodes.setLayoutManager(new LinearLayoutManager(this));
        rvCodes.setAdapter(adapter);
    }

    private void setupListeners() {
        fabAddCode.setOnClickListener(v -> showAddCodeDialog());

        btnClearExpired.setOnClickListener(v -> {
            int count = dbHelper.deleteExpiredCodes();
            if (count > 0) {
                Toast.makeText(this, "Purged " + count + " expired code(s)", Toast.LENGTH_SHORT).show();
                loadCodes();
            } else {
                Toast.makeText(this, "No expired codes to purge", Toast.LENGTH_SHORT).show();
            }
        });

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                filterCodes(s.toString().trim());
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
    }

    private void loadCodes() {
        List<VerificationCode> codes = dbHelper.getAllCodes();
        updateUI(codes);
    }

    private void filterCodes(String query) {
        if (query.isEmpty()) {
            loadCodes();
        } else {
            List<VerificationCode> filtered = dbHelper.searchCodes(query);
            updateUI(filtered);
        }
    }

    private void updateUI(List<VerificationCode> codes) {
        if (codes.isEmpty()) {
            tvEmptyState.setVisibility(View.VISIBLE);
            rvCodes.setVisibility(View.GONE);
        } else {
            tvEmptyState.setVisibility(View.GONE);
            rvCodes.setVisibility(View.VISIBLE);
        }
        adapter.setCodes(codes);
    }

    private void showAddCodeDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_add_code, null);
        builder.setView(view);

        AlertDialog dialog = builder.create();

        EditText etServiceName = view.findViewById(R.id.etServiceName);
        EditText etCode = view.findViewById(R.id.etCode);
        EditText etAccount = view.findViewById(R.id.etAccount);
        EditText etNote = view.findViewById(R.id.etNote);
        Spinner spnDuration = view.findViewById(R.id.spnDuration);
        Button btnCancel = view.findViewById(R.id.btnCancel);
        Button btnSave = view.findViewById(R.id.btnSave);

        String[] durations = {"2 Minutes", "5 Minutes", "10 Minutes", "15 Minutes", "30 Minutes"};
        ArrayAdapter<String> spinnerAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, durations);
        spnDuration.setAdapter(spinnerAdapter);
        spnDuration.setSelection(1); // Default to 5 minutes

        btnCancel.setOnClickListener(v -> dialog.dismiss());

        btnSave.setOnClickListener(v -> {
            String serviceName = etServiceName.getText().toString().trim();
            String code = etCode.getText().toString().trim();
            String account = etAccount.getText().toString().trim();
            String note = etNote.getText().toString().trim();

            if (serviceName.isEmpty()) {
                etServiceName.setError("Service name required");
                return;
            }

            if (code.isEmpty()) {
                etCode.setError("Verification code required");
                return;
            }

            int minutes = 5;
            switch (spnDuration.getSelectedItemPosition()) {
                case 0: minutes = 2; break;
                case 1: minutes = 5; break;
                case 2: minutes = 10; break;
                case 3: minutes = 15; break;
                case 4: minutes = 30; break;
            }

            long now = System.currentTimeMillis();
            long expiresAt = now + (minutes * 60 * 1000L);

            VerificationCode newCode = new VerificationCode(
                    0, serviceName, code, account, now, expiresAt, note
            );

            long id = dbHelper.insertCode(newCode);
            if (id > 0) {
                Toast.makeText(this, "Verification code saved", Toast.LENGTH_SHORT).show();
                dialog.dismiss();
                loadCodes();
            } else {
                Toast.makeText(this, "Failed to save code", Toast.LENGTH_SHORT).show();
            }
        });

        dialog.show();
    }

    @Override
    public void onDelete(VerificationCode code) {
        new AlertDialog.Builder(this)
                .setTitle("Delete Code")
                .setMessage("Are you sure you want to delete the code for " + code.getServiceName() + "?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    dbHelper.deleteCode(code.getId());
                    Toast.makeText(this, "Code deleted", Toast.LENGTH_SHORT).show();
                    loadCodes();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}
