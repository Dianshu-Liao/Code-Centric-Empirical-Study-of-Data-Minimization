package com.example.scenario30;

import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.scenario30.databinding.ActivityMainBinding;

public final class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;
    private DraftRepository draftRepository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        draftRepository = new DraftRepository(this);
        bindActions();
    }

    private void bindActions() {
        binding.buttonSaveDraft.setOnClickListener(view -> onSaveDraftClicked());
        binding.buttonLoadLatest.setOnClickListener(view -> onLoadLatestClicked());
        binding.buttonSend.setOnClickListener(view -> onSendClicked());
    }

    private void onSaveDraftClicked() {
        String message = binding.editTextMessage.getText().toString().trim();
        if (TextUtils.isEmpty(message)) {
            Toast.makeText(this, R.string.error_empty_message, Toast.LENGTH_SHORT).show();
            return;
        }
        draftRepository.saveDraft(message);
        Toast.makeText(this, R.string.saved_draft, Toast.LENGTH_SHORT).show();
    }

    private void onLoadLatestClicked() {
        DraftMessage latestDraft = draftRepository.getLatestValidDraft();
        if (latestDraft == null) {
            Toast.makeText(this, R.string.no_draft_found, Toast.LENGTH_SHORT).show();
            return;
        }
        binding.editTextMessage.setText(latestDraft.getMessage());
        binding.editTextMessage.setSelection(binding.editTextMessage.getText().length());
        Toast.makeText(this, R.string.loaded_latest_draft, Toast.LENGTH_SHORT).show();
    }

    private void onSendClicked() {
        String message = binding.editTextMessage.getText().toString().trim();
        if (TextUtils.isEmpty(message)) {
            Toast.makeText(this, R.string.error_empty_message, Toast.LENGTH_SHORT).show();
            return;
        }
        Toast.makeText(this, getString(R.string.sent_message, message), Toast.LENGTH_SHORT).show();
        binding.editTextMessage.setText("");
        draftRepository.clearAllDrafts();
    }

    @Override
    protected void onDestroy() {
        if (draftRepository != null) {
            draftRepository.close();
        }
        super.onDestroy();
    }
}
