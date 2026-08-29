package com.example.otpcache;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.otpcache.data.CodeEntry;
import com.example.otpcache.data.CodeStore;

import java.util.List;

public class MainActivity extends AppCompatActivity implements CodeAdapter.Listener {

    private EditText etLabel;
    private EditText etCode;
    private EditText etTtlSeconds;
    private TextView tvEmpty;
    private RecyclerView recycler;
    private CodeAdapter adapter;

    private CodeStore store;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        store = new CodeStore(getApplicationContext());

        etLabel = findViewById(R.id.etLabel);
        etCode = findViewById(R.id.etCode);
        etTtlSeconds = findViewById(R.id.etTtlSeconds);
        tvEmpty = findViewById(R.id.tvEmpty);
        recycler = findViewById(R.id.recycler);

        adapter = new CodeAdapter(this);
        recycler.setLayoutManager(new LinearLayoutManager(this));
        recycler.setAdapter(adapter);

        Button btnSave = findViewById(R.id.btnSave);
        Button btnPurge = findViewById(R.id.btnPurge);

        btnSave.setOnClickListener(v -> onSave());
        btnPurge.setOnClickListener(v -> {
            store.purgeExpired();
            refresh();
        });

        refresh();
    }

    @Override
    protected void onResume() {
        super.onResume();
        store.purgeExpired();
        refresh();
    }

    private void onSave() {
        String label = safeTrim(etLabel.getText() != null ? etLabel.getText().toString() : "");
        String code = safeTrim(etCode.getText() != null ? etCode.getText().toString() : "");
        String ttlStr = safeTrim(etTtlSeconds.getText() != null ? etTtlSeconds.getText().toString() : "");

        if (TextUtils.isEmpty(code)) {
            showMessage("Code is required.");
            return;
        }

        long ttlSeconds = 300; // default 5 minutes
        if (!TextUtils.isEmpty(ttlStr)) {
            try {
                ttlSeconds = Long.parseLong(ttlStr);
            } catch (NumberFormatException ignored) {
                showMessage("TTL must be a number (seconds).");
                return;
            }
        }
        if (ttlSeconds <= 0) {
            showMessage("TTL must be > 0.");
            return;
        }

        store.add(label, code, ttlSeconds * 1000L);

        etCode.setText("");
        refresh();
    }

    private void refresh() {
        List<CodeEntry> items = store.listActive();
        adapter.submit(items);

        boolean empty = items.isEmpty();
        tvEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
        recycler.setVisibility(empty ? View.GONE : View.VISIBLE);
    }

    private void showMessage(String msg) {
        new AlertDialog.Builder(this)
                .setMessage(msg)
                .setPositiveButton(android.R.string.ok, null)
                .show();
    }

    private static String safeTrim(String s) {
        return s == null ? "" : s.trim();
    }

    @Override
    public void onCopy(CodeEntry entry) {
        ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
        if (cm != null) {
            cm.setPrimaryClip(ClipData.newPlainText("verification_code", entry.code));
        }
        showMessage("Copied to clipboard.");
    }

    @Override
    public void onDelete(CodeEntry entry) {
        store.delete(entry.id);
        refresh();
    }

    @Override
    public void onView(CodeEntry entry) {
        String message = "Label: " + (TextUtils.isEmpty(entry.label) ? "(none)" : entry.label)
                + "\nCode: " + entry.code
                + "\nExpires: " + TimeUtil.formatRelativeExpiry(entry.expiresAtMillis, System.currentTimeMillis());

        new AlertDialog.Builder(this)
                .setTitle("Stored code")
                .setMessage(message)
                .setPositiveButton("Copy", (d, w) -> onCopy(entry))
                .setNegativeButton(android.R.string.cancel, null)
                .setNeutralButton("Delete", (d, w) -> onDelete(entry))
                .show();
    }
}
