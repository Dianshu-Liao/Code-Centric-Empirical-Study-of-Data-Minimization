package com.example.codekeeper.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.codekeeper.R;
import com.example.codekeeper.model.VerificationCode;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;

public class CodeAdapter extends RecyclerView.Adapter<CodeAdapter.CodeViewHolder> {

    private List<VerificationCode> codes = new ArrayList<>();
    private final OnCodeItemInteractionListener listener;

    public interface OnCodeItemInteractionListener {
        void onCopyClicked(VerificationCode code);
        void onDeleteClicked(VerificationCode code);
    }

    public CodeAdapter(OnCodeItemInteractionListener listener) {
        this.listener = listener;
    }

    @NonNull
    @Override
    public CodeViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View itemView = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.list_item_code, parent, false);
        return new CodeViewHolder(itemView);
    }

    @Override
    public void onBindViewHolder(@NonNull CodeViewHolder holder, int position) {
        VerificationCode currentCode = codes.get(position);
        holder.textViewService.setText(currentCode.getServiceName());
        holder.textViewCode.setText(currentCode.getCode());

        holder.buttonCopy.setOnClickListener(v -> listener.onCopyClicked(currentCode));
        holder.buttonDelete.setOnClickListener(v -> listener.onDeleteClicked(currentCode));
    }

    @Override
    public int getItemCount() {
        return codes.size();
    }

    public void submitList(List<VerificationCode> newCodes) {
        this.codes = new ArrayList<>(newCodes);
        notifyDataSetChanged(); // Simple update for this lightweight app
    }

    static class CodeViewHolder extends RecyclerView.ViewHolder {
        private final TextView textViewService;
        private final TextView textViewCode;
        private final MaterialButton buttonCopy;
        private final ImageButton buttonDelete;

        public CodeViewHolder(@NonNull View itemView) {
            super(itemView);
            textViewService = itemView.findViewById(R.id.text_view_service);
            textViewCode = itemView.findViewById(R.id.text_view_code);
            buttonCopy = itemView.findViewById(R.id.button_copy);
            buttonDelete = itemView.findViewById(R.id.button_delete);
        }
    }
}
