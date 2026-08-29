package com.example.importcontacts;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

/**
 * RecyclerView adapter that displays a selectable list of contacts.
 * Each row shows the contact name, phone number and a checkbox used to
 * pick the friends the user wants to import.
 */
public class ContactsAdapter extends RecyclerView.Adapter<ContactsAdapter.ContactViewHolder> {

    private final List<Contact> contacts;

    public ContactsAdapter(List<Contact> contacts) {
        this.contacts = contacts;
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
        Contact contact = contacts.get(position);
        holder.nameText.setText(contact.getName());
        holder.phoneText.setText(contact.getPhoneNumber());

        // Avoid recycled listener firing during bind.
        holder.checkBox.setOnCheckedChangeListener(null);
        holder.checkBox.setChecked(contact.isSelected());

        View.OnClickListener rowClick = v -> {
            contact.toggleSelected();
            holder.checkBox.setChecked(contact.isSelected());
        };
        holder.itemView.setOnClickListener(rowClick);

        holder.checkBox.setOnCheckedChangeListener(
                (buttonView, isChecked) -> contact.setSelected(isChecked));
    }

    @Override
    public int getItemCount() {
        return contacts.size();
    }

    static class ContactViewHolder extends RecyclerView.ViewHolder {
        final TextView nameText;
        final TextView phoneText;
        final CheckBox checkBox;

        ContactViewHolder(@NonNull View itemView) {
            super(itemView);
            nameText = itemView.findViewById(R.id.text_contact_name);
            phoneText = itemView.findViewById(R.id.text_contact_phone);
            checkBox = itemView.findViewById(R.id.checkbox_contact);
        }
    }
}
