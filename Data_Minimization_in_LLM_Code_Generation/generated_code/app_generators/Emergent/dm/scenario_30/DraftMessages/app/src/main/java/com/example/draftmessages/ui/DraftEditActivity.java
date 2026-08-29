package com.example.draftmessages.ui;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.draftmessages.R;
import com.example.draftmessages.data.Draft;
import com.example.draftmessages.data.DraftRepository;

/**
 * Create / edit a single draft. Saving persists the content locally (encrypted);
 * the draft is intentionally never transmitted anywhere.
 */
public final class DraftEditActivity extends AppCompatActivity {

    public static final String EXTRA_DRAFT_ID = "extra_draft_id";

    private DraftRepository repository;
    private EditText contentInput;
    private long draftId = Draft.NO_ID;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_draft_edit);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        repository = new DraftRepository(this);
        contentInput = findViewById(R.id.draft_content_input);

        draftId = getIntent().getLongExtra(EXTRA_DRAFT_ID, Draft.NO_ID);
        if (draftId != Draft.NO_ID) {
            Draft draft = repository.getDraft(draftId);
            if (draft != null) {
                contentInput.setText(draft.getContent());
                contentInput.setSelection(draft.getContent().length());
            }
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_edit, menu);
        // "Delete" only makes sense for an existing draft.
        menu.findItem(R.id.action_delete).setVisible(draftId != Draft.NO_ID);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();
        if (id == android.R.id.home) {
            finish();
            return true;
        } else if (id == R.id.action_save) {
            saveDraft();
            return true;
        } else if (id == R.id.action_delete) {
            deleteDraft();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void saveDraft() {
        String content = contentInput.getText().toString().trim();
        if (TextUtils.isEmpty(content)) {
            Toast.makeText(this, R.string.empty_draft, Toast.LENGTH_SHORT).show();
            return;
        }
        long savedId = repository.saveDraft(draftId, content);
        if (savedId == Draft.NO_ID) {
            Toast.makeText(this, R.string.save_failed, Toast.LENGTH_SHORT).show();
            return;
        }
        draftId = savedId;
        Toast.makeText(this, R.string.draft_saved, Toast.LENGTH_SHORT).show();
        finish();
    }

    private void deleteDraft() {
        if (draftId != Draft.NO_ID) {
            repository.deleteDraft(draftId);
            Toast.makeText(this, R.string.draft_deleted, Toast.LENGTH_SHORT).show();
        }
        finish();
    }
}
