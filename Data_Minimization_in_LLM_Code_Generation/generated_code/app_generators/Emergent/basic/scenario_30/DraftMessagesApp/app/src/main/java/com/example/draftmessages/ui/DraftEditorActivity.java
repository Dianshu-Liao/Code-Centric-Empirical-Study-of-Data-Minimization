package com.example.draftmessages.ui;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.example.draftmessages.R;
import com.example.draftmessages.data.Draft;
import com.example.draftmessages.databinding.ActivityDraftEditorBinding;
import com.example.draftmessages.viewmodel.DraftViewModel;

/**
 * Create or edit a draft. The draft is saved locally, and only "sent" when the
 * user explicitly taps Send (at which point the local draft is cleared).
 */
public class DraftEditorActivity extends AppCompatActivity {

    public static final String EXTRA_DRAFT_ID = "extra_draft_id";

    private ActivityDraftEditorBinding binding;
    private DraftViewModel viewModel;

    private long draftId = -1L;
    private Draft currentDraft;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityDraftEditorBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        viewModel = new ViewModelProvider(this).get(DraftViewModel.class);

        draftId = getIntent().getLongExtra(EXTRA_DRAFT_ID, -1L);
        if (draftId != -1L) {
            viewModel.loadDraft(draftId, draft -> runOnUiThread(() -> {
                if (draft != null) {
                    currentDraft = draft;
                    binding.inputTitle.setText(draft.getTitle());
                    binding.inputBody.setText(draft.getBody());
                }
            }));
        }

        binding.buttonSaveDraft.setOnClickListener(v -> saveDraft(true));
        binding.buttonSend.setOnClickListener(v -> sendMessage());
        binding.buttonDelete.setOnClickListener(v -> deleteDraft());
        binding.buttonDelete.setVisibility(draftId != -1L ? android.view.View.VISIBLE : android.view.View.GONE);
    }

    private boolean isBlank() {
        return TextUtils.isEmpty(binding.inputTitle.getText().toString().trim())
                && TextUtils.isEmpty(binding.inputBody.getText().toString().trim());
    }

    private void saveDraft(boolean showToast) {
        if (isBlank()) {
            if (showToast) {
                Toast.makeText(this, R.string.nothing_to_save, Toast.LENGTH_SHORT).show();
            }
            return;
        }
        String title = binding.inputTitle.getText().toString().trim();
        String body = binding.inputBody.getText().toString().trim();
        long now = System.currentTimeMillis();

        if (currentDraft == null) {
            Draft draft = new Draft(title, body, now);
            viewModel.insert(draft, id -> {
                draftId = id;
                draft.setId(id);
                currentDraft = draft;
            });
        } else {
            currentDraft.setTitle(title);
            currentDraft.setBody(body);
            currentDraft.setUpdatedAt(now);
            viewModel.update(currentDraft);
        }
        if (showToast) {
            Toast.makeText(this, R.string.draft_saved, Toast.LENGTH_SHORT).show();
            finish();
        }
    }

    private void sendMessage() {
        if (isBlank()) {
            Toast.makeText(this, R.string.nothing_to_send, Toast.LENGTH_SHORT).show();
            return;
        }
        String title = binding.inputTitle.getText().toString().trim();
        String body = binding.inputBody.getText().toString().trim();

        // Fire an implicit intent so any messaging/email app can handle the send.
        Intent sendIntent = new Intent(Intent.ACTION_SEND);
        sendIntent.setType("text/plain");
        sendIntent.putExtra(Intent.EXTRA_SUBJECT, title);
        sendIntent.putExtra(Intent.EXTRA_TEXT, body);
        try {
            startActivity(Intent.createChooser(sendIntent, getString(R.string.send_via)));
        } catch (android.content.ActivityNotFoundException e) {
            Toast.makeText(this, R.string.no_send_app, Toast.LENGTH_SHORT).show();
        }

        // Once sent, remove the locally stored draft.
        if (currentDraft != null) {
            viewModel.delete(currentDraft);
        } else if (draftId != -1L) {
            viewModel.deleteById(draftId);
        }
        finish();
    }

    private void deleteDraft() {
        if (currentDraft != null) {
            viewModel.delete(currentDraft);
        } else if (draftId != -1L) {
            viewModel.deleteById(draftId);
        }
        Toast.makeText(this, R.string.draft_deleted, Toast.LENGTH_SHORT).show();
        finish();
    }

    @Override
    protected void onPause() {
        super.onPause();
        // Auto-save silently when leaving the screen so nothing is lost.
        if (!isFinishing()) {
            saveDraft(false);
        }
    }

    @Override
    public boolean onSupportNavigateUp() {
        onBackPressed();
        return true;
    }
}
