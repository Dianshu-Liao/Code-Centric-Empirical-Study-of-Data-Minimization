package com.example.drafts.ui;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.drafts.BuildConfig;
import com.example.drafts.R;
import com.example.drafts.data.DraftRepository;
import com.example.drafts.model.Draft;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

import java.util.List;

public final class MainActivity extends AppCompatActivity implements DraftsAdapter.Listener {

    private DraftRepository repo;
    private DraftsAdapter adapter;

    private TextInputEditText editMessage;
    private MaterialButton btnSave;
    private MaterialButton btnClear;
    private View emptyView;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        repo = new DraftRepository(this);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        editMessage = findViewById(R.id.editMessage);
        btnSave = findViewById(R.id.btnSave);
        btnClear = findViewById(R.id.btnClear);
        emptyView = findViewById(R.id.emptyView);

        RecyclerView recycler = findViewById(R.id.recycler);
        recycler.setLayoutManager(new LinearLayoutManager(this));
        adapter = new DraftsAdapter(this);
        recycler.setAdapter(adapter);

        btnSave.setOnClickListener(v -> onSaveDraftClicked());
        btnClear.setOnClickListener(v -> editMessage.setText(""));

        refreshList();
    }

    private void onSaveDraftClicked() {
        String msg = editMessage.getText() == null ? "" : editMessage.getText().toString();
        msg = msg.trim();
        if (TextUtils.isEmpty(msg)) return;

        try {
            repo.saveDraft(msg);
            editMessage.setText("");
            refreshList();
        } catch (Exception e) {
            // Data minimization: avoid logging raw user input; only log exception in debug.
            if (BuildConfig.DEBUG) {
                e.printStackTrace();
            }
        }
    }

    private void refreshList() {
        try {
            List<Draft> drafts = repo.listDrafts(100);
            adapter.submit(drafts);
            emptyView.setVisibility(drafts.isEmpty() ? View.VISIBLE : View.GONE);
        } catch (Exception e) {
            if (BuildConfig.DEBUG) {
                e.printStackTrace();
            }
        }
    }

    @Override
    public void onSendClicked(Draft draft) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.confirm_send_title)
                .setMessage(R.string.confirm_send_message)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.ok, (d, which) -> {
                    repo.markSentAndDelete(draft.id);
                    refreshList();
                })
                .show();
    }

    @Override
    public void onDeleteClicked(Draft draft) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.confirm_delete_title)
                .setMessage(R.string.confirm_delete_message)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.ok, (d, which) -> {
                    repo.deleteDraft(draft.id);
                    refreshList();
                })
                .show();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Enforce retention policy on app return.
        refreshList();
    }
}
