package com.example.adapter;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.res.ColorStateList;
import android.os.CountDownTimer;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.R;
import com.example.model.VerificationCode;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class VerificationCodeAdapter extends RecyclerView.Adapter<VerificationCodeAdapter.ViewHolder> {

    public interface OnCodeDeleteListener {
        void onDelete(VerificationCode code);
    }

    private Context context;
    private List<VerificationCode> codeList = new ArrayList<>();
    private OnCodeDeleteListener deleteListener;
    private Map<Long, CountDownTimer> activeTimers = new HashMap<>();

    public VerificationCodeAdapter(Context context, OnCodeDeleteListener deleteListener) {
        this.context = context;
        this.deleteListener = deleteListener;
    }

    public void setCodes(List<VerificationCode> newCodes) {
        clearAllTimers();
        this.codeList = new ArrayList<>(newCodes);
        notifyDataSetChanged();
    }

    private void clearAllTimers() {
        for (CountDownTimer timer : activeTimers.values()) {
            if (timer != null) {
                timer.cancel();
            }
        }
        activeTimers.clear();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_verification_code, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        VerificationCode item = codeList.get(position);

        holder.tvServiceName.setText(item.getServiceName());
        holder.tvCode.setText(item.getCode());

        if (item.getAccount() != null && !item.getAccount().trim().isEmpty()) {
            holder.tvAccount.setVisibility(View.VISIBLE);
            holder.tvAccount.setText(item.getAccount());
        } else {
            holder.tvAccount.setVisibility(View.GONE);
        }

        if (item.getNote() != null && !item.getNote().trim().isEmpty()) {
            holder.tvNote.setVisibility(View.VISIBLE);
            holder.tvNote.setText(item.getNote());
        } else {
            holder.tvNote.setVisibility(View.GONE);
        }

        holder.btnCopyCode.setOnClickListener(v -> {
            ClipboardManager clipboard = (ClipboardManager) context.getSystemService(Context.CLIPBOARD_SERVICE);
            ClipData clip = ClipData.newPlainText("Verification Code", item.getCode());
            if (clipboard != null) {
                clipboard.setPrimaryClip(clip);
                Toast.makeText(context, "Code copied: " + item.getCode(), Toast.LENGTH_SHORT).show();
            }
        });

        holder.btnDelete.setOnClickListener(v -> {
            if (deleteListener != null) {
                deleteListener.onDelete(item);
            }
        });

        setupCountdownTimer(holder, item);
    }

    private void setupCountdownTimer(ViewHolder holder, VerificationCode item) {
        if (activeTimers.containsKey(item.getId())) {
            CountDownTimer existing = activeTimers.get(item.getId());
            if (existing != null) existing.cancel();
        }

        long millisLeft = item.getExpiresAt() - System.currentTimeMillis();

        if (millisLeft <= 0) {
            markAsExpired(holder);
            return;
        }

        markAsActive(holder);

        CountDownTimer timer = new CountDownTimer(millisLeft, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                long totalSeconds = millisUntilFinished / 1000;
                long minutes = totalSeconds / 60;
                long seconds = totalSeconds % 60;

                String timeStr = String.format(Locale.getDefault(), "Expires in: %02d:%02d", minutes, seconds);
                holder.tvCountdown.setText(timeStr);

                if (totalSeconds < 60) {
                    holder.tvCountdown.setTextColor(ContextCompat.getColor(context, R.color.warning_orange));
                } else {
                    holder.tvCountdown.setTextColor(ContextCompat.getColor(context, R.color.text_secondary));
                }
            }

            @Override
            public void onFinish() {
                markAsExpired(holder);
            }
        }.start();

        activeTimers.put(item.getId(), timer);
    }

    private void markAsActive(ViewHolder holder) {
        holder.tvBadgeStatus.setText("Active");
        holder.tvBadgeStatus.setBackgroundResource(R.drawable.bg_badge_active);
        holder.tvBadgeStatus.setTextColor(ContextCompat.getColor(context, R.color.badge_text));
        holder.tvCode.setTextColor(ContextCompat.getColor(context, R.color.code_text));
    }

    private void markAsExpired(ViewHolder holder) {
        holder.tvBadgeStatus.setText("Expired");
        holder.tvBadgeStatus.setBackgroundResource(R.drawable.bg_badge_expired);
        holder.tvBadgeStatus.setTextColor(ContextCompat.getColor(context, R.color.expired_red));
        holder.tvCountdown.setText("Expired");
        holder.tvCountdown.setTextColor(ContextCompat.getColor(context, R.color.expired_red));
        holder.tvCode.setTextColor(ContextCompat.getColor(context, R.color.text_secondary));
    }

    @Override
    public int getItemCount() {
        return codeList.size();
    }

    @Override
    public void onDetachedFromRecyclerView(@NonNull RecyclerView recyclerView) {
        super.onDetachedFromRecyclerView(recyclerView);
        clearAllTimers();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvServiceName;
        TextView tvAccount;
        TextView tvBadgeStatus;
        TextView tvCode;
        TextView tvCountdown;
        TextView tvNote;
        LinearLayout btnCopyCode;
        ImageButton btnDelete;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvServiceName = itemView.findViewById(R.id.tvServiceName);
            tvAccount = itemView.findViewById(R.id.tvAccount);
            tvBadgeStatus = itemView.findViewById(R.id.tvBadgeStatus);
            tvCode = itemView.findViewById(R.id.tvCode);
            tvCountdown = itemView.findViewById(R.id.tvCountdown);
            tvNote = itemView.findViewById(R.id.tvNote);
            btnCopyCode = itemView.findViewById(R.id.btnCopyCode);
            btnDelete = itemView.findViewById(R.id.btnDelete);
        }
    }
}
