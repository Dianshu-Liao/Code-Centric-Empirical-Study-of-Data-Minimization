package com.example.contactimporter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class SelectedContactsAdapter extends RecyclerView.Adapter<SelectedContactsAdapter.ContactViewHolder> {
    private final List<ContactItem> items;

    public SelectedContactsAdapter(List<ContactItem> items) {
        this.items = items;
    }

    @NonNull
    @Override
    public ContactViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_contact, parent, false);
        return new ContactViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ContactViewHolder holder, int position) {
        ContactItem item = items.get(position);
        holder.nameTextView.setText(item.getName());
        holder.phoneTextView.setText(item.getPhone());
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ContactViewHolder extends RecyclerView.ViewHolder {
        private final TextView nameTextView;
        private final TextView phoneTextView;

        ContactViewHolder(@NonNull View itemView) {
            super(itemView);
            nameTextView = itemView.findViewById(R.id.textContactName);
            phoneTextView = itemView.findViewById(R.id.textContactPhone);
        }
    }
}
