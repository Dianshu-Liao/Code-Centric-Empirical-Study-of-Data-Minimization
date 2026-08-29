package com.example.otpvault;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.util.List;

public class MainActivity extends AppCompatActivity {

    private EditText etLabel;
    private EditText etCode;
    private EditText etTtlSeconds;
    private TextView tvList;

    private OtpRepository repo;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        repo = new OtpRepository(getApplicationContext());

        etLabel = findViewById(R.id.etLabel);
        etCode = findViewById(R.id.etCode);
        etTtlSeconds = findViewById(R.id.etTtlSeconds);
        tvList = findViewById(R.id.tvList);

        Button btnSave = findViewById(R.id.btnSave);
        Button btnRefresh = findViewById(R.id.btnRefresh);
        Button btnCleanup = findViewById(R.id.btnCleanup);
        Button btnClearAll = findViewById(R.id.btnClearAll);

        btnSave.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                String label = safeTrim(etLabel.getText() != null ? etLabel.getText().toString() : "");
                String code = safeTrim(etCode.getText() != null ? etCode.getText().toString() : "");
                String ttlStr = safeTrim(etTtlSeconds.getText() != null ? etTtlSeconds.getText().toString() : "");

                if (TextUtils.isEmpty(code)) {
                    etCode.setError(getString(R.string.error_code_required));
                    return;
                }

                long ttlSeconds = 300; // default 5 minutes
                if (!TextUtils.isEmpty(ttlStr)) {
                    try {
                        ttlSeconds = Long.parseLong(ttlStr);
                    } catch (NumberFormatException ignored) {
                        ttlSeconds = 300;
                    }
                }
                if (ttlSeconds < 30) ttlSeconds = 30;
                if (ttlSeconds > 3600) ttlSeconds = 3600;

                repo.insertOtp(label, code, ttlSeconds);
                etCode.setText("");
                refreshList();
            }
        });

        btnRefresh.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                refreshList();
            }
        });

        btnCleanup.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                repo.deleteExpired();
                refreshList();
            }
        });

        btnClearAll.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                repo.deleteAll();
                refreshList();
            }
        });

        repo.deleteExpired();
        refreshList();
    }

    @Override
    protected void onPause() {
        super.onPause();
        // Data minimization: opportunistic cleanup to reduce retention.
        repo.deleteExpired();
    }

    private void refreshList() {
        List<OtpRepository.OtpRow> rows = repo.listActive(50);
        StringBuilder sb = new StringBuilder();
        if (rows.isEmpty()) {
            sb.append(getString(R.string.empty_state));
        } else {
            for (OtpRepository.OtpRow r : rows) {
                sb.append("• ");
                if (!TextUtils.isEmpty(r.label)) {
                    sb.append(r.label).append(": ");
                }
                sb.append(r.codeMasked)
                        .append("  (")
                        .append(getString(R.string.expires_in))
                        .append(" ")
                        .append(r.expiresInSeconds)
                        .append("s)\n");
            }
        }
        tvList.setText(sb.toString());
    }

    private static String safeTrim(String s) {
        return s == null ? "" : s.trim();
    }
}
