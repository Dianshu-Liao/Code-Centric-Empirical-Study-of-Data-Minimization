package com.example.draftsaver;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.List;

public class MainActivity extends AppCompatActivity {

    private EditText etTo;
    private EditText etMessage;
    private TextView tvStatus;
    private Button btnSaveDraft;
    private Button btnLoadLatest;
    private Button btnSend;
    private Button btnClear;

    private DraftRepository repo;
    private Draft currentDraft; // last loaded/saved draft in editor

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        repo = new DraftRepository(this);

        etTo = findViewById(R.id.etTo);
        etMessage = findViewById(R.id.etMessage);
        tvStatus = findViewById(R.id.tvStatus);
        btnSaveDraft = findViewById(R.id.btnSaveDraft);
        btnLoadLatest = findViewById(R.id.btnLoadLatest);
        btnSend = findViewById(R.id.btnSend);
        btnClear = findViewById(R.id.btnClear);

        btnSaveDraft.setOnClickListener(v -> saveDraft());
        btnLoadLatest.setOnClickListener(v -> loadLatestDraft());
        btnSend.setOnClickListener(v -> sendMessage());
        btnClear.setOnClickListener(v -> clearEditor());

        // Optional: show "unsaved changes" hint
        TextWatcher watcher = new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                updateStatus();
            }
            @Override public void afterTextChanged(Editable s) {}
        };
        etTo.addTextChangedListener(watcher);
        etMessage.addTextChangedListener(watcher);

        loadLatestDraft();
        updateStatus();
    }

    private void updateStatus() {
        int count = repo.countDrafts();
        String to = etTo.getText().toString().trim();
        String msg = etMessage.getText().toString();

        String loaded = (currentDraft == null) ? "None" : ("#" + currentDraft.id);
        String hint = (to.isEmpty() && msg.trim().isEmpty()) ? "Editor empty" : "Editing";
        tvStatus.setText("Drafts: " + count + " | Loaded: " + loaded + " | " + hint);
    }

    private void saveDraft() {
        String to = etTo.getText().toString().trim();
        String msg = etMessage.getText().toString();

        if (to.isEmpty() && msg.trim().isEmpty()) {
            Toast.makeText(this, "Nothing to save", Toast.LENGTH_SHORT).show();
            return;
        }

        long id = repo.insertDraft(to, msg);
        currentDraft = repo.getDraftById(id);
        Toast.makeText(this, "Draft saved", Toast.LENGTH_SHORT).show();
        updateStatus();
    }

    private void loadLatestDraft() {
        List<Draft> drafts = repo.getAllDraftsNewestFirst();
        if (drafts.isEmpty()) {
            currentDraft = null;
            etTo.setText("");
            etMessage.setText("");
            Toast.makeText(this, "No drafts found", Toast.LENGTH_SHORT).show();
            updateStatus();
            return;
        }

        currentDraft = drafts.get(0);
        etTo.setText(currentDraft.to);
        etMessage.setText(currentDraft.message);
        Toast.makeText(this, "Loaded latest draft", Toast.LENGTH_SHORT).show();
        updateStatus();
    }

    private void sendMessage() {
        String to = etTo.getText().toString().trim();
        String msg = etMessage.getText().toString();

        if (to.isEmpty()) {
            Toast.makeText(this, "Recipient is required", Toast.LENGTH_SHORT).show();
            return;
        }
        if (msg.trim().isEmpty()) {
            Toast.makeText(this, "Message is empty", Toast.LENGTH_SHORT).show();
            return;
        }

        // Simulate sending (no network/SMS permissions required)
        Toast.makeText(this, "Sent to " + to, Toast.LENGTH_SHORT).show();

        // If the current editor content corresponds to a saved draft, delete it.
        // Otherwise, just clear editor.
        if (currentDraft != null) {
            repo.deleteDraft(currentDraft.id);
            currentDraft = null;
        }

        clearEditor();
        updateStatus();
    }

    private void clearEditor() {
        etTo.setText("");
        etMessage.setText("");
        currentDraft = null;
        updateStatus();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        repo.close();
    }
}
