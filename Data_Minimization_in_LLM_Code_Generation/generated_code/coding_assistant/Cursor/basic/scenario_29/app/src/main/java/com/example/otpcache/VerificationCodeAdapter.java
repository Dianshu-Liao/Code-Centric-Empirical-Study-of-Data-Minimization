package com.example.otpcache;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class VerificationCodeAdapter extends RecyclerView.Adapter<VerificationCodeAdapter.CodeViewHolder> {
    public interface OnUseCodeClickListener {
        void onUseCodeClick(VerificationCodeRecord record);
    }

    private final List<VerificationCodeRecord> items = new ArrayList<>();
    private final OnUseCodeClickListener listener;

    public VerificationCodeAdapter(OnUseCodeClickListener listener) {
        this.listener = listener;
    }

    public void setItems(List<VerificationCodeRecord> records) {
        items.clear();
        items.addAll(records);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public CodeViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_code, parent, false);
        return new CodeViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull CodeViewHolder holder, int position) {
        VerificationCodeRecord record = items.get(position);
        holder.bind(record, listener);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class CodeViewHolder extends RecyclerView.ViewHolder {
        private final TextView targetView;
        private final TextView codeView;
        private final TextView expiryView;
        private final Button useButton;

        CodeViewHolder(@NonNull View itemView) {
            super(itemView);
            targetView = itemView.findViewById(R.id.textTarget);
            codeView = itemView.findViewById(R.id.textCode);
            expiryView = itemView.findViewById(R.id.textExpiry);
            useButton = itemView.findViewById(R.id.buttonUse);
        }

        void bind(VerificationCodeRecord record, OnUseCodeClickListener listener) {
            targetView.setText(record.getTarget());
            codeView.setText(String.format(Locale.US, "Code: %s", record.getCode()));
            String expiry = DateFormat.getDateTimeInstance().format(new Date(record.getExpiresAtMs()));
            expiryView.setText(String.format(Locale.US, "Expires: %s", expiry));
            useButton.setOnClickListener(v -> listener.onUseCodeClick(record));
        }
    }
}
