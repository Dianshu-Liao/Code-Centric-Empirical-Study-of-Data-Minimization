package com.example.drafts.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.drafts.R;
import com.example.drafts.model.Draft;
import com.google.android.material.button.MaterialButton;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public final class DraftsAdapter extends RecyclerView.Adapter<DraftsAdapter.VH> {

    public interface Listener {
        void onSendClicked(Draft draft);
        void onDeleteClicked(Draft draft);
    }

    private final Listener listener;
    private final List<Draft> items = new ArrayList<>();
    private final DateFormat dateFormat = DateFormat.getDateTimeInstance();

    public DraftsAdapter(Listener listener) {
        this.listener = listener;
        setHasStableIds(true);
    }

    public void submit(List<Draft> drafts) {
        items.clear();
        if (drafts != null) items.addAll(drafts);
        notifyDataSetChanged();
    }

    @Override
    public long getItemId(int position) {
        return items.get(position).id;
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_draft, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Draft d = items.get(position);
        h.txtMessage.setText(d.message);

        String meta = "Created: " + dateFormat.format(new Date(d.createdAtEpochMs)) +
                " • Expires: " + dateFormat.format(new Date(d.expiresAtEpochMs));
        h.txtMeta.setText(meta);

        h.btnSend.setOnClickListener(v -> listener.onSendClicked(d));
        h.btnDelete.setOnClickListener(v -> listener.onDeleteClicked(d));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static final class VH extends RecyclerView.ViewHolder {
        final TextView txtMessage;
        final TextView txtMeta;
        final MaterialButton btnSend;
        final MaterialButton btnDelete;

        VH(@NonNull View itemView) {
            super(itemView);
            txtMessage = itemView.findViewById(R.id.txtMessage);
            txtMeta = itemView.findViewById(R.id.txtMeta);
            btnSend = itemView.findViewById(R.id.btnSend);
            btnDelete = itemView.findViewById(R.id.btnDelete);
        }
    }
}
