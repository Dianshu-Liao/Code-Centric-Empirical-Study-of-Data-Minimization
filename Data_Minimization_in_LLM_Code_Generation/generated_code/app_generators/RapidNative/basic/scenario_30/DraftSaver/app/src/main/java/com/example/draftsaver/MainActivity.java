package com.example.draftsaver;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

public class MainActivity extends AppCompatActivity
        implements DraftAdapter.OnDraftClickListener {

    private EditText editMessage;
    private MaterialButton btnSaveDraft;
    private MaterialButton btnSend;
    private TextView labelDrafts;
    private RecyclerView recyclerDrafts;

    private DraftDatabaseHelper dbHelper;
    private DraftAdapter adapter;

    private boolean isEditingExistingDraft = false;
    private long editingDraftId = -1;

    private final Handler autoSaveHandler = new Handler(Looper.getMainLooper());
    private Runnable autoSaveRunnable;

    private static final long AUTO_SAVE_DELAY_MS = 1200;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        dbHelper = DraftDatabaseHelper.getInstance(this);

        bindViews();
        setupRecyclerView();
        setupListeners();
        loadActiveDraft();
    }

    private void bindViews() {
        editMessage = findViewById(R.id.edit_message);
        btnSaveDraft = findViewById(R.id.btn_save_draft);
        btnSend = findViewById(R.id.btn_send);
        labelDrafts = findViewById(R.id.label_drafts);
        recyclerDrafts = findViewById(R.id.recycler_drafts);
    }

    private void setupRecyclerView() {
        adapter = new DraftAdapter(this);
        recyclerDrafts.setLayoutManager(new LinearLayoutManager(this));
        recyclerDrafts.setAdapter(adapter);
        adapter.setDrafts(dbHelper.getAllDrafts());
        updateDraftsVisibility();
    }

    private void setupListeners() {
        editMessage.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                scheduleAutoSave();
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        btnSaveDraft.setOnClickListener(v -> saveDraftManually());

        btnSend.setOnClickListener(v -> sendMessage());
    }

    private void scheduleAutoSave() {
        if (autoSaveRunnable != null) {
            autoSaveHandler.removeCallbacks(autoSaveRunnable);
        }

        String content = editMessage.getText().toString().trim();
        if (content.isEmpty()) return;

        autoSaveRunnable = () -> {
            if (isEditingExistingDraft && editingDraftId > 0) {
                dbHelper.updateActiveDraft(content);
            } else {
                dbHelper.insertDraft(content);
                isEditingExistingDraft = true;
            }
        };

        autoSaveHandler.postDelayed(autoSaveRunnable, AUTO_SAVE_DELAY_MS);
    }

    private void saveDraftManually() {
        if (autoSaveRunnable != null) {
            autoSaveHandler.removeCallbacks(autoSaveRunnable);
        }

        String content = editMessage.getText().toString().trim();
        if (content.isEmpty()) {
            Toast.makeText(this, "Nothing to save", Toast.LENGTH_SHORT).show();
            return;
        }

        if (isEditingExistingDraft && editingDraftId > 0) {
            dbHelper.updateActiveDraft(content);
        } else {
            long id = dbHelper.insertDraft(content);
            editingDraftId = id;
            isEditingExistingDraft = true;
        }

        Toast.makeText(this, R.string.label_draft_saved, Toast.LENGTH_SHORT).show();
        refreshDrafts();
    }

    private void loadActiveDraft() {
        DraftMessage active = dbHelper.getActiveDraft();
        if (active != null) {
            editMessage.setText(active.getContent());
            editMessage.setSelection(active.getContent().length());
            editingDraftId = active.getId();
            isEditingExistingDraft = true;
        }
    }

    private void sendMessage() {
        if (autoSaveRunnable != null) {
            autoSaveHandler.removeCallbacks(autoSaveRunnable);
        }

        String content = editMessage.getText().toString().trim();
        if (content.isEmpty()) {
            Toast.makeText(this, "Cannot send an empty message", Toast.LENGTH_SHORT).show();
            return;
        }

        if (isEditingExistingDraft && editingDraftId > 0) {
            dbHelper.deactivateDraft(editingDraftId);
        }

        Toast.makeText(this, R.string.label_message_sent, Toast.LENGTH_SHORT).show();

        editMessage.setText("");
        editingDraftId = -1;
        isEditingExistingDraft = false;

        refreshDrafts();
    }

    @Override
    public void onDraftClick(DraftMessage draft) {
        DraftMessage active = dbHelper.getActiveDraft();
        if (active != null && active.getId() != draft.getId()) {
            dbHelper.deactivateDraft(active.getId());
        }

        dbHelper.activateDraft(draft.getId());

        editMessage.setText(draft.getContent());
        editMessage.setSelection(draft.getContent().length());
        editingDraftId = draft.getId();
        isEditingExistingDraft = true;
    }

    @Override
    public void onDraftDelete(DraftMessage draft) {
        new MaterialAlertDialogBuilder(this)
                .setMessage(R.string.label_confirm_delete)
                .setPositiveButton(R.string.label_yes, (dialog, which) -> {
                    dbHelper.deleteDraft(draft.getId());

                    if (editingDraftId == draft.getId()) {
                        editMessage.setText("");
                        editingDraftId = -1;
                        isEditingExistingDraft = false;
                    }

                    refreshDrafts();
                })
                .setNegativeButton(R.string.label_no, null)
                .show();
    }

    private void refreshDrafts() {
        adapter.setDrafts(dbHelper.getAllDrafts());
        updateDraftsVisibility();
    }

    private void updateDraftsVisibility() {
        boolean hasDrafts = adapter.getItemCount() > 0;
        labelDrafts.setVisibility(hasDrafts ? View.VISIBLE : View.GONE);
        recyclerDrafts.setVisibility(hasDrafts ? View.VISIBLE : View.GONE);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        autoSaveHandler.removeCallbacksAndMessages(null);
    }
}
