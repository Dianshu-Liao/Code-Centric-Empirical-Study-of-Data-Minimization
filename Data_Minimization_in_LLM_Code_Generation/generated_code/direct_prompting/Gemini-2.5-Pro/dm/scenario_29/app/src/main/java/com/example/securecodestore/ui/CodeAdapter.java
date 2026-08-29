package com.example.securecodestore.ui;

import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.securecodestore.R;
import com.example.securecodestore.model.DecryptedCode;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

public class CodeAdapter extends RecyclerView.Adapter<CodeAdapter.CodeViewHolder> {

    private final List<DecryptedCode> codes = new ArrayList<>();
    private final CodeInteractionListener listener;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable updateRunnable;

    public interface CodeInteractionListener {
        void onDelete(int id);
        void onCopy(String code);
    }

    public CodeAdapter(CodeInteractionListener listener) {
        this.listener = listener;
        this.updateRunnable = this::notifyDataSetChanged;
    }

    public void submitList(List<DecryptedCode> newCodes) {
        codes.clear();
        codes.addAll(newCodes);
        notifyDataSetChanged();
        handler.post(updateRunnable);
    }

    public void stopUpdates() {
        handler.removeCallbacks(updateRunnable);
    }

    @NonNull
    @Override
    public CodeViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_code, parent, false);
        return new CodeViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull CodeViewHolder holder, int position) {
        DecryptedCode code = codes.get(position);
        holder.bind(code, listener);
        handler.postDelayed(updateRunnable, 1000);
    }

    @Override
    public int getItemCount() {
        return codes.size();
    }

    static class CodeViewHolder extends RecyclerView.ViewHolder {
        private final TextView serviceNameTextView;
        private final TextView codeTextView;
        private final TextView expiresTextView;
        private final ImageButton deleteButton;
        private final ImageButton copyButton;

        public CodeViewHolder(@NonNull View itemView) {
            super(itemView);
            serviceNameTextView = itemView.findViewById(R.id.serviceNameTextView);
            codeTextView = itemView.findViewById(R.id.codeTextView);
            expiresTextView = itemView.findViewById(R.id.expiresTextView);
            deleteButton = itemView.findViewById(R.id.deleteButton);
            copyButton = itemView.findViewById(R.id.copyButton);
        }

        public void bind(DecryptedCode decryptedCode, CodeInteractionListener listener) {
            serviceNameTextView.setText(decryptedCode.serviceName);
            codeTextView.setText(decryptedCode.code);

            long remainingMillis = decryptedCode.expiryTimestamp - System.currentTimeMillis();
            if (remainingMillis > 0) {
                long minutes = TimeUnit.MILLISECONDS.toMinutes(remainingMillis);
                long seconds = TimeUnit.MILLISECONDS.toSeconds(remainingMillis) % 60;
                expiresTextView.setText(String.format(Locale.getDefault(), "Expires in %d:%02d", minutes, seconds));
            } else {
                expiresTextView.setText("Expired");
            }

            deleteButton.setOnClickListener(v -> listener.onDelete(decryptedCode.id));
            copyButton.setOnClickListener(v -> listener.onCopy(decryptedCode.code));
        }
    }
}
