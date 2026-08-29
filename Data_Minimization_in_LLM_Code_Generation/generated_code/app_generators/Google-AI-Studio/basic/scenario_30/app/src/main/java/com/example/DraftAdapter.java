package com.example;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.text.TextUtils;
import android.text.format.DateUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class DraftAdapter extends RecyclerView.Adapter<DraftAdapter.DraftViewHolder> {

    public interface OnDraftActionListener {
        void onDraftClick(DraftMessage draft);
        void onDraftDelete(DraftMessage draft);
        void onDraftSend(DraftMessage draft);
    }

    private Context context;
    private List<DraftMessage> draftList;
    private OnDraftActionListener listener;

    public DraftAdapter(Context context, List<DraftMessage> draftList, OnDraftActionListener listener) {
        this.context = context;
        this.draftList = draftList;
        this.listener = listener;
    }

    public void updateData(List<DraftMessage> newDrafts) {
        this.draftList = newDrafts;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public DraftViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        CardView cardView = new CardView(context);
        CardView.LayoutParams cardParams = new CardView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        int margin = dpToPx(8);
        cardParams.setMargins(margin, margin, margin, margin);
        cardView.setLayoutParams(cardParams);
        cardView.setCardElevation(dpToPx(4));
        cardView.setRadius(dpToPx(12));
        cardView.setCardBackgroundColor(Color.parseColor("#FFFFFF"));

        LinearLayout container = new LinearLayout(context);
        container.setOrientation(LinearLayout.VERTICAL);
        int padding = dpToPx(16);
        container.setPadding(padding, padding, padding, padding);

        // Header: Recipient & Time
        LinearLayout header = new LinearLayout(context);
        header.setOrientation(LinearLayout.HORIZONTAL);

        TextView tvRecipient = new TextView(context);
        tvRecipient.setId(View.generateViewId());
        tvRecipient.setTextSize(16);
        tvRecipient.setTypeface(null, Typeface.BOLD);
        tvRecipient.setTextColor(Color.parseColor("#1C1B1F"));
        LinearLayout.LayoutParams recipientParams = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.0f);
        tvRecipient.setLayoutParams(recipientParams);

        TextView tvTime = new TextView(context);
        tvTime.setId(View.generateViewId());
        tvTime.setTextSize(12);
        tvTime.setTextColor(Color.parseColor("#49454F"));
        tvTime.setGravity(Gravity.END);

        header.addView(tvRecipient);
        header.addView(tvTime);

        // Subject
        TextView tvSubject = new TextView(context);
        tvSubject.setId(View.generateViewId());
        tvSubject.setTextSize(14);
        tvSubject.setTypeface(null, Typeface.BOLD);
        tvSubject.setTextColor(Color.parseColor("#444746"));
        tvSubject.setPadding(0, dpToPx(4), 0, dpToPx(4));

        // Body Preview
        TextView tvBody = new TextView(context);
        tvBody.setId(View.generateViewId());
        tvBody.setTextSize(14);
        tvBody.setTextColor(Color.parseColor("#747775"));
        tvBody.setMaxLines(2);
        tvBody.setEllipsize(TextUtils.TruncateAt.END);

        // Actions: Delete & Send
        LinearLayout actions = new LinearLayout(context);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setGravity(Gravity.END);
        actions.setPadding(0, dpToPx(12), 0, 0);

        Button btnDelete = new Button(context, null, android.R.attr.borderlessButtonStyle);
        btnDelete.setId(View.generateViewId());
        btnDelete.setText("Delete");
        btnDelete.setTextColor(Color.parseColor("#B3261E"));
        btnDelete.setTextSize(13);

        Button btnSend = new Button(context);
        btnSend.setId(View.generateViewId());
        btnSend.setText("Send");
        btnSend.setBackgroundColor(Color.parseColor("#6750A4"));
        btnSend.setTextColor(Color.WHITE);
        btnSend.setTextSize(13);

        LinearLayout.LayoutParams sendBtnParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dpToPx(38));
        sendBtnParams.setMargins(dpToPx(8), 0, 0, 0);
        btnSend.setLayoutParams(sendBtnParams);

        actions.addView(btnDelete);
        actions.addView(btnSend);

        container.addView(header);
        container.addView(tvSubject);
        container.addView(tvBody);
        container.addView(actions);

        cardView.addView(container);

        return new DraftViewHolder(cardView, tvRecipient, tvTime, tvSubject, tvBody, btnDelete, btnSend);
    }

    @Override
    public void onBindViewHolder(@NonNull DraftViewHolder holder, int position) {
        DraftMessage draft = draftList.get(position);

        String recipientText = TextUtils.isEmpty(draft.getRecipient()) ? "(No Recipient)" : "To: " + draft.getRecipient();
        holder.tvRecipient.setText(recipientText);

        CharSequence timeAgo = DateUtils.getRelativeTimeSpanString(
                draft.getTimestamp(),
                System.currentTimeMillis(),
                DateUtils.MINUTE_IN_MILLIS,
                DateUtils.FORMAT_ABBREV_RELATIVE
        );
        holder.tvTime.setText(timeAgo);

        String subjectText = TextUtils.isEmpty(draft.getSubject()) ? "(No Subject)" : draft.getSubject();
        holder.tvSubject.setText(subjectText);

        String bodyText = TextUtils.isEmpty(draft.getBody()) ? "(Empty draft)" : draft.getBody();
        holder.tvBody.setText(bodyText);

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onDraftClick(draft);
        });

        holder.btnDelete.setOnClickListener(v -> {
            if (listener != null) listener.onDraftDelete(draft);
        });

        holder.btnSend.setOnClickListener(v -> {
            if (listener != null) listener.onDraftSend(draft);
        });
    }

    @Override
    public int getItemCount() {
        return draftList != null ? draftList.size() : 0;
    }

    private int dpToPx(int dp) {
        float density = context.getResources().getDisplayMetrics().density;
        return Math.round(dp * density);
    }

    public static class DraftViewHolder extends RecyclerView.ViewHolder {
        TextView tvRecipient;
        TextView tvTime;
        TextView tvSubject;
        TextView tvBody;
        Button btnDelete;
        Button btnSend;

        public DraftViewHolder(@NonNull View itemView, TextView tvRecipient, TextView tvTime,
                               TextView tvSubject, TextView tvBody, Button btnDelete, Button btnSend) {
            super(itemView);
            this.tvRecipient = tvRecipient;
            this.tvTime = tvTime;
            this.tvSubject = tvSubject;
            this.tvBody = tvBody;
            this.btnDelete = btnDelete;
            this.btnSend = btnSend;
        }
    }
}
