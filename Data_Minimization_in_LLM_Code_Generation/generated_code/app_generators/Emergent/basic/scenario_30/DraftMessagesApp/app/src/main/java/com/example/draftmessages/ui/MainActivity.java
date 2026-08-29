package com.example.draftmessages.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.draftmessages.databinding.ActivityMainBinding;
import com.example.draftmessages.viewmodel.DraftViewModel;

/**
 * Lists all locally saved drafts and lets the user create a new one.
 */
public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;
    private DraftViewModel viewModel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        setSupportActionBar(binding.toolbar);

        viewModel = new ViewModelProvider(this).get(DraftViewModel.class);

        DraftAdapter adapter = new DraftAdapter(draft -> {
            Intent intent = new Intent(this, DraftEditorActivity.class);
            intent.putExtra(DraftEditorActivity.EXTRA_DRAFT_ID, draft.getId());
            startActivity(intent);
        });

        binding.recyclerDrafts.setLayoutManager(new LinearLayoutManager(this));
        binding.recyclerDrafts.setAdapter(adapter);

        viewModel.getAllDrafts().observe(this, drafts -> {
            adapter.submitList(drafts);
            boolean empty = drafts == null || drafts.isEmpty();
            binding.emptyView.setVisibility(empty ? View.VISIBLE : View.GONE);
            binding.recyclerDrafts.setVisibility(empty ? View.GONE : View.VISIBLE);
        });

        binding.fabNewDraft.setOnClickListener(v ->
                startActivity(new Intent(this, DraftEditorActivity.class)));
    }
}
