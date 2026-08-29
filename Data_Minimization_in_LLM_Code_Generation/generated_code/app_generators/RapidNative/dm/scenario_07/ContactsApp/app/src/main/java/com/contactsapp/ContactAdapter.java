package com.contactsapp;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;
import java.util.Objects;

public class ContactAdapter extends RecyclerView.Adapter<ContactAdapter.ViewHolder> {

    private final List<ContactEntry> contacts;

    public ContactAdapter(@NonNull List<ContactEntry> contacts) {
        this.contacts = Objects.requireNonNull(contacts);
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_contact, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        ContactEntry entry = contacts.get(position);
        holder.nameText.setText(entry.name);
        holder.phoneText.setText(entry.phone);
    }

    @Override
    public int getItemCount() {
        return contacts.size();
    }

    /**
     * Minimal data class: only the two fields the user needs — name and phone number.
     * No unnecessary metadata is retained.
     */
    public static class ContactEntry {
        public final String name;
        public final String phone;

        public ContactEntry(@NonNull String name, @NonNull String phone) {
            this.name = name;
            this.phone = phone;
        }
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView nameText;
        final TextView phoneText;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            nameText = itemView.findViewById(R.id.contact_name);
            phoneText = itemView.findViewById(R.id.contact_phone);
        }
    }
}
