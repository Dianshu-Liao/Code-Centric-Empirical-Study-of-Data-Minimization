package com.example.contactsearch;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

public class ContactAdapter extends ListAdapter<ContactItem, ContactAdapter.VH> {

    public ContactAdapter() {
        super(DIFF);
    }

    private static final DiffUtil.ItemCallback<ContactItem> DIFF = new DiffUtil.ItemCallback<ContactItem>() {
        @Override
        public boolean areItemsTheSame(@NonNull ContactItem oldItem, @NonNull ContactItem newItem) {
            return oldItem.name.equals(newItem.name) && oldItem.phone.equals(newItem.phone);
        }

        @Override
        public boolean areContentsTheSame(@NonNull ContactItem oldItem, @NonNull ContactItem newItem) {
            return areItemsTheSame(oldItem, newItem);
        }
    };

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.row_contact, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        ContactItem item = getItem(position);
        holder.nameTextView.setText(item.name);
        holder.phoneTextView.setText(item.phone);
    }

    static final class VH extends RecyclerView.ViewHolder {
        final TextView nameTextView;
        final TextView phoneTextView;

        VH(@NonNull View itemView) {
            super(itemView);
            nameTextView = itemView.findViewById(R.id.nameTextView);
            phoneTextView = itemView.findViewById(R.id.phoneTextView);
        }
    }
}
