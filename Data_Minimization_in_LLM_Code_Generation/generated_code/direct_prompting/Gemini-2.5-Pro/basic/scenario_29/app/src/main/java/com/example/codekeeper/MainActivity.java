package com.example.codekeeper;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.codekeeper.adapter.CodeAdapter;
import com.example.codekeeper.model.VerificationCode;
import com.example.codekeeper.viewmodel.CodeViewModel;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.textfield.TextInputLayout;

public class MainActivity extends AppCompatActivity {

    private CodeViewModel codeViewModel;
    private CodeAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        RecyclerView recyclerView = findViewById(R.id.recyclerView);
        FloatingActionButton fab = findViewById(R.id.fab_add_code);

        codeViewModel = new ViewModelProvider(this).get(CodeViewModel.class);

        setupRecyclerView(recyclerView);

        codeViewModel.getCodes().observe(this, verificationCodes -> {
            adapter.submitList(verificationCodes);
        });

        fab.setOnClickListener(view -> showAddCodeDialog());
    }

    private void setupRecyclerView(RecyclerView recyclerView) {
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setHasFixedSize(true);

        adapter = new CodeAdapter(new CodeAdapter.OnCodeItemInteractionListener() {
            @Override
            public void onCopyClicked(VerificationCode code) {
                ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                ClipData clip = ClipData.newPlainText("Verification Code", code.getCode());
                clipboard.setPrimaryClip(clip);
                Toast.makeText(MainActivity.this, R.string.code_copied, Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onDeleteClicked(VerificationCode code) {
                codeViewModel.deleteCode(code);
            }
        });
        recyclerView.setAdapter(adapter);
    }

    private void showAddCodeDialog() {
        LayoutInflater inflater = this.getLayoutInflater();
        View dialogView = inflater.inflate(R.layout.dialog_add_code, null);

        final EditText serviceInput = dialogView.findViewById(R.id.edit_text_service);
        final EditText codeInput = dialogView.findViewById(R.id.edit_text_code);
        final TextInputLayout serviceInputLayout = dialogView.findViewById(R.id.text_input_layout_service);
        final TextInputLayout codeInputLayout = dialogView.findViewById(R.id.text_input_layout_code);

        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.add_new_code)
                .setView(dialogView)
                .setPositiveButton(R.string.add, (dialogInterface, i) -> {
                    String service = serviceInput.getText().toString().trim();
                    String code = codeInput.getText().toString().trim();
                    codeViewModel.addCode(service, code);
                })
                .setNegativeButton(R.string.cancel, null)
                .create();

        dialog.show();

        // Handle validation for the positive button
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String service = serviceInput.getText().toString().trim();
            String code = codeInput.getText().toString().trim();
            boolean hasError = false;

            if (service.isEmpty()) {
                serviceInputLayout.setError(getString(R.string.error_service_empty));
                hasError = true;
            } else {
                serviceInputLayout.setError(null);
            }

            if (code.isEmpty()) {
                codeInputLayout.setError(getString(R.string.error_code_empty));
                hasError = true;
            } else {
                codeInputLayout.setError(null);
            }

            if (!hasError) {
                codeViewModel.addCode(service, code);
                dialog.dismiss();
            }
        });
    }
}
