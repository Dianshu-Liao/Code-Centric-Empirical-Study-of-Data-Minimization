package com.example.otpvault.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.otpvault.R;
import com.example.otpvault.data.OtpEntry;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

/** Renders stored OTP records. The code itself is never shown here, only metadata. */
public final class OtpAdapter extends RecyclerView.Adapter<OtpAdapter.OtpViewHolder> {

    public interface Listener {
        void onReveal(OtpEntry entry);

        void onDelete(OtpEntry entry);
    }

    private final List<OtpEntry> items = new ArrayList<>();
    private final Listener listener;

    public OtpAdapter(Listener listener) {
        this.listener = listener;
    }

    public void submit(List<OtpEntry> newItems) {
        items.clear();
        items.addAll(newItems);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public OtpViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_otp, parent, false);
        return new OtpViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull OtpViewHolder holder, int position) {
        OtpEntry entry = items.get(position);
        holder.label.setText(entry.label);

        long remainingMs = entry.expiresAt - System.currentTimeMillis();
        long seconds = Math.max(0, TimeUnit.MILLISECONDS.toSeconds(remainingMs));
        holder.expiry.setText(String.format(Locale.US, "expires in %ds", seconds));

        holder.revealButton.setOnClickListener(v -> listener.onReveal(entry));
        holder.deleteButton.setOnClickListener(v -> listener.onDelete(entry));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static final class OtpViewHolder extends RecyclerView.ViewHolder {
        final TextView label;
        final TextView expiry;
        final Button revealButton;
        final Button deleteButton;

        OtpViewHolder(@NonNull View itemView) {
            super(itemView);
            label = itemView.findViewById(R.id.item_label);
            expiry = itemView.findViewById(R.id.item_expiry);
            revealButton = itemView.findViewById(R.id.item_reveal_button);
            deleteButton = itemView.findViewById(R.id.item_delete_button);
        }
    }
}
