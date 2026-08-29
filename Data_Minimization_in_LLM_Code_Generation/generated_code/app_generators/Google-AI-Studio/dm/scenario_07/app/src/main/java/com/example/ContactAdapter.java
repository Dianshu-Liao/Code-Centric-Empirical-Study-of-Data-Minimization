package com.example;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

/**
 * RecyclerView Adapter for displaying contact items.
 */
public class ContactAdapter extends RecyclerView.Adapter<ContactAdapter.ContactViewHolder> {

    private final List<Contact> contactList = new ArrayList<>();

    public void setContacts(List<Contact> newContacts) {
        contactList.clear();
        if (newContacts != null) {
            contactList.addAll(newContacts);
        }
        notifyDataSetChanged();
    }

    public void clearContacts() {
        contactList.clear();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ContactViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_contact, parent, false);
        return new ContactViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ContactViewHolder holder, int position) {
        Contact contact = contactList.get(position);
        holder.bind(contact);
    }

    @Override
    public int getItemCount() {
        return contactList.size();
    }

    static class ContactViewHolder extends RecyclerView.ViewHolder {
        private final TextView tvAvatarInitial;
        private final TextView tvContactName;
        private final TextView tvPhoneNumber;

        ContactViewHolder(@NonNull View itemView) {
            super(itemView);
            tvAvatarInitial = itemView.findViewById(R.id.tvAvatarInitial);
            tvContactName = itemView.findViewById(R.id.tvContactName);
            tvPhoneNumber = itemView.findViewById(R.id.tvPhoneNumber);
        }

        void bind(Contact contact) {
            tvAvatarInitial.setText(contact.getInitial());
            tvContactName.setText(contact.getName().isEmpty() ? "Unknown" : contact.getName());
            tvPhoneNumber.setText(contact.getPhoneNumber().isEmpty() ? "No Number" : contact.getPhoneNumber());
        }
    }
}
