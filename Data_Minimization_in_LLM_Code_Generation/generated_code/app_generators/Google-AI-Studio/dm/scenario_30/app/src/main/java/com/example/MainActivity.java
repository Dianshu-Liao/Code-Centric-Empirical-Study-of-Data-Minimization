package com.example;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import com.example.model.DraftMessage;
import com.example.repository.DraftRepository;
import com.example.ui.DraftAdapter;

import java.util.ArrayList;
import java.util.List;

/**
 * Main Activity for managing local message drafts.
 * 
 * Demonstrates Compliance Data Minimization:
 * - No unnecessary permission declarations in Manifest.
 * - Local database queries with strict column whitelisting and row-level predicates.
 * - Automatic time-based expiration and purge on launch/resume.
 * - Sensitive message fields cleared from memory when no longer needed.
 */
public class MainActivity extends Activity implements DraftAdapter.OnDraftActionListener {

    private EditText etRecipient;
    private EditText etSubject;
    private EditText etBody;
    private ListView lvDrafts;
    private TextView tvEmpty;

    private DraftRepository repository;
    private DraftAdapter adapter;
    private final List<DraftMessage> draftList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        repository = new DraftRepository(this);

        initViews();
        setupListeners();
    }

    private void initViews() {
        etRecipient = findViewById(R.id.et_recipient);
        etSubject = findViewById(R.id.et_subject);
        etBody = findViewById(R.id.et_body);
        lvDrafts = findViewById(R.id.lv_drafts);
        tvEmpty = findViewById(R.id.tv_empty);

        adapter = new DraftAdapter(this, draftList, this);
        lvDrafts.setAdapter(adapter);
    }

    private void setupListeners() {
        Button btnSave = findViewById(R.id.btn_save);
        Button btnClear = findViewById(R.id.btn_clear);
        Button btnPurge = findViewById(R.id.btn_purge_expired);

        btnSave.setOnClickListener(v -> saveCurrentDraft());
        btnClear.setOnClickListener(v -> clearInputFields());
        btnPurge.setOnClickListener(v -> {
            int purged = repository.purgeExpiredDrafts();
            Toast.makeText(this, getString(R.string.msg_expired_purged) + " (" + purged + ")", Toast.LENGTH_SHORT).show();
            loadDrafts();
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Time-based retention policy enforcement on activity resume
        repository.purgeExpiredDrafts();
        loadDrafts();
    }

    private void saveCurrentDraft() {
        String recipient = etRecipient.getText().toString().trim();
        String subject = etSubject.getText().toString().trim();
        String body = etBody.getText().toString().trim();

        if (recipient.isEmpty() && subject.isEmpty() && body.isEmpty()) {
            Toast.makeText(this, "Cannot save an empty draft", Toast.LENGTH_SHORT).show();
            return;
        }

        long id = repository.saveDraft(recipient, subject, body);
        if (id != -1) {
            Toast.makeText(this, R.string.msg_draft_saved, Toast.LENGTH_SHORT).show();
            clearInputFields();
            loadDrafts();
        } else {
            Toast.makeText(this, "Failed to save draft", Toast.LENGTH_SHORT).show();
        }
    }

    private void loadDrafts() {
        // Query bounded set of active drafts (data minimization result limit)
        List<DraftMessage> activeDrafts = repository.getActiveDrafts(50);
        draftList.clear();
        draftList.addAll(activeDrafts);
        adapter.notifyDataSetChanged();

        if (draftList.isEmpty()) {
            tvEmpty.setVisibility(View.VISIBLE);
            lvDrafts.setVisibility(View.GONE);
        } else {
            tvEmpty.setVisibility(View.GONE);
            lvDrafts.setVisibility(View.VISIBLE);
        }
    }

    private void clearInputFields() {
        etRecipient.setText("");
        etSubject.setText("");
        etBody.setText("");
    }

    @Override
    public void onLoadDraft(DraftMessage draft) {
        if (draft != null) {
            etRecipient.setText(draft.getRecipient());
            etSubject.setText(draft.getSubject());
            etBody.setText(draft.getBody());
            Toast.makeText(this, R.string.msg_draft_loaded, Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onDeleteDraft(DraftMessage draft) {
        if (draft != null) {
            boolean success = repository.deleteDraft(draft.getId());
            if (success) {
                Toast.makeText(this, R.string.msg_draft_deleted, Toast.LENGTH_SHORT).show();
                loadDrafts();
            }
        }
    }
}
