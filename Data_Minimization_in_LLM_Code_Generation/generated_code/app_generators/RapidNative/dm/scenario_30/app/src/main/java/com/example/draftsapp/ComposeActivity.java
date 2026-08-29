package com.example.draftsapp;

import android.content.ContentUris;
import android.content.ContentValues;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.draftsapp.DraftMessage.Contract;

/**
 * Compose (or edit) a draft message.
 *
 * - "Save Draft" persists the current text to the local database.
 * - "Send" removes the draft and (in a real app) would hand off
 *   the message to a sending layer — that layer is out of scope
 *   here, so we simply delete and show a confirmation.
 * - When opened with a draft URI in the Intent extras, the
 *   existing draft is loaded for editing.
 * - No user input is logged in production builds.
 */
public final class ComposeActivity extends AppCompatActivity {

    private static final long DEFAULT_TTL_MS = 7L * 24 * 60 * 60 * 1000; // 7 days

    private EditText recipientField;
    private EditText subjectField;
    private EditText bodyField;
    private Button    saveDraftBtn;
    private Button    sendBtn;

    private Uri    existingUri;   // non-null → editing an existing draft
    private String existingId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_compose);

        recipientField = findViewById(R.id.et_recipient);
        subjectField   = findViewById(R.id.et_subject);
        bodyField      = findViewById(R.id.et_body);
        saveDraftBtn   = findViewById(R.id.btn_save_draft);
        sendBtn        = findViewById(R.id.btn_send);

        // ---- load existing draft if opened from the list -------------
        existingUri = getIntent().getData();
        if (existingUri != null) {
            existingId = existingUri.getLastPathSegment();
            loadDraft(existingId);
        }

        // ---- wire buttons to user-initiated actions ------------------
        saveDraftBtn.setOnClickListener(v -> saveDraft());
        sendBtn.setOnClickListener(v -> sendMessage());
    }

    // ---- load existing draft -----------------------------------------

    private void loadDraft(String draftId) {
        Uri uri = getDraftsUri().buildUpon().appendPath(draftId).build();
        String[] projection = Contract.FULL_PROJECTION;

        try (Cursor c = getContentResolver().query(
                uri, projection, null, null, null)) {
            if (c != null && c.moveToFirst()) {
                recipientField.setText(
                    c.getString(c.getColumnIndexOrThrow(Contract.COLUMN_RECIPIENT)));
                subjectField.setText(
                    c.getString(c.getColumnIndexOrThrow(Contract.COLUMN_SUBJECT)));
                bodyField.setText(
                    c.getString(c.getColumnIndexOrThrow(Contract.COLUMN_BODY)));
            }
        }
    }

    // ---- save draft --------------------------------------------------

    private void saveDraft() {
        String recipient = recipientField.getText().toString().trim();
        String subject   = subjectField.getText().toString().trim();
        String body      = bodyField.getText().toString().trim();

        if (TextUtils.isEmpty(recipient) && TextUtils.isEmpty(subject)
                && TextUtils.isEmpty(body)) {
            Toast.makeText(this, R.string.toast_empty_draft,
                Toast.LENGTH_SHORT).show();
            return;
        }

        if (existingId != null) {
            // Update existing draft
            ContentValues cv = new ContentValues();
            cv.put(Contract.COLUMN_RECIPIENT, recipient);
            cv.put(Contract.COLUMN_SUBJECT,   subject);
            cv.put(Contract.COLUMN_BODY,      body);
            getContentResolver().update(existingUri, cv, null, null);
            Toast.makeText(this, R.string.toast_draft_updated,
                Toast.LENGTH_SHORT).show();
        } else {
            // Insert new draft
            DraftMessage draft = DraftMessage.createNew(
                recipient, subject, body, DEFAULT_TTL_MS);
            Uri inserted = getContentResolver().insert(
                getDraftsUri(), draft.toContentValues());
            if (inserted != null) {
                existingUri = inserted;
                existingId  = inserted.getLastPathSegment();
                Toast.makeText(this, R.string.toast_draft_saved,
                    Toast.LENGTH_SHORT).show();
            }
        }
    }

    // ---- send (remove draft + confirm) --------------------------------

    private void sendMessage() {
        String recipient = recipientField.getText().toString().trim();
        String body      = bodyField.getText().toString().trim();

        if (TextUtils.isEmpty(recipient) || TextUtils.isEmpty(body)) {
            Toast.makeText(this, R.string.toast_fill_required,
                Toast.LENGTH_SHORT).show();
            return;
        }

        // In a real app the message would be handed to a sending layer
        // here.  For this draft-only demo we delete the persisted copy.
        if (existingId != null) {
            getContentResolver().delete(existingUri, null, null);
        }

        Toast.makeText(this, R.string.toast_message_sent,
            Toast.LENGTH_SHORT).show();
        finish();
    }

    // ---- helpers -----------------------------------------------------

    private Uri getDraftsUri() {
        return new Uri.Builder()
            .scheme("content")
            .authority(getPackageName() + ".drafts.provider")
            .appendPath("drafts")
            .build();
    }
}
