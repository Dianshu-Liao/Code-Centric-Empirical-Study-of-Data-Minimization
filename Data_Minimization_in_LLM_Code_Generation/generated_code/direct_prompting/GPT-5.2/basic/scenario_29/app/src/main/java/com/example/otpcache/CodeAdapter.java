package com.example.otpcache;

import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.otpcache.data.CodeEntry;

import java.util.ArrayList;
import java.util.List;

public class CodeAdapter extends RecyclerView.Adapter<CodeAdapter.VH> {

    public interface Listener {
        void onCopy(CodeEntry entry);
        void onDelete(CodeEntry entry);
        void onView(CodeEntry entry);
    }

    private final Listener listener;
    private final List<CodeEntry> items = new ArrayList<>();

    public CodeAdapter(Listener listener) {
        this.listener = listener;
        setHasStableIds(true);
    }

    public void submit(List<CodeEntry> newItems) {
        items.clear();
        if (newItems != null) items.addAll(newItems);
        notifyDataSetChanged();
    }

    @Override
    public long getItemId(int position) {
        return items.get(position).id;
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.row_code, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        CodeEntry e = items.get(position);

        String title = TextUtils.isEmpty(e.label) ? "One-time code" : e.label;
        h.tvTitle.setText(title);

        // Mask code in list; show last 2 chars if possible
        String masked = mask(e.code);
        h.tvCode.setText(masked);

        h.tvExpiry.setText(TimeUtil.formatRelativeExpiry(e.expiresAtMillis, System.currentTimeMillis()));

        h.itemView.setOnClickListener(v -> listener.onView(e));
        h.btnCopy.setOnClickListener(v -> listener.onCopy(e));
        h.btnDelete.setOnClickListener(v -> listener.onDelete(e));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        TextView tvTitle;
        TextView tvCode;
        TextView tvExpiry;
        ImageButton btnCopy;
        ImageButton btnDelete;

        VH(@NonNull View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tvTitle);
            tvCode = itemView.findViewById(R.id.tvCode);
            tvExpiry = itemView.findViewById(R.id.tvExpiry);
            btnCopy = itemView.findViewById(R.id.btnCopy);
            btnDelete = itemView.findViewById(R.id.btnDelete);
        }
    }

    private static String mask(String code) {
        if (code == null) return "";
        String c = code.trim();
        if (c.length() <= 2) return "••" + c;
        String last2 = c.substring(c.length() - 2);
        return "••••" + last2;
    }
}
