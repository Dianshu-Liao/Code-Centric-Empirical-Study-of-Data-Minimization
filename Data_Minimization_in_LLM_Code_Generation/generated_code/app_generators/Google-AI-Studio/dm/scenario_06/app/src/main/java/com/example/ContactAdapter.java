package com.example;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

/**
 * RecyclerView Adapter for displaying imported contacts.
 */
public class ContactAdapter extends RecyclerView.Adapter<ContactAdapter.ContactViewHolder> {

    public interface OnRemoveClickListener {
        void onRemoveClick(int position, ContactModel contact);
    }

    private final List<ContactModel> contactList = new ArrayList<>();
    private final OnRemoveClickListener removeClickListener;

    public ContactAdapter(OnRemoveClickListener removeClickListener) {
        this.removeClickListener = removeClickListener;
    }

    public void setContacts(List<ContactModel> contacts) {
        this.contactList.clear();
        if (contacts != null) {
            this.contactList.addAll(contacts);
        }
        notifyDataSetChanged();
    }

    public void addContact(ContactModel contact) {
        if (contact != null && !contactList.contains(contact)) {
            contactList.add(0, contact);
            notifyItemInserted(0);
        }
    }

    public void removeContactAt(int position) {
        if (position >= 0 && position < contactList.size()) {
            contactList.remove(position);
            notifyItemRemoved(position);
            notifyItemRangeChanged(position, contactList.size() - position);
        }
    }

    public List<ContactModel> getContacts() {
        return new ArrayList<>(contactList);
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
        ContactModel contact = contactList.get(position);
        holder.bind(contact, removeClickListener);
    }

    @Override
    public int getItemCount() {
        return contactList.size();
    }

    static class ContactViewHolder extends RecyclerView.ViewHolder {
        private final TextView tvAvatar;
        private final TextView tvContactName;
        private final TextView tvPhoneNumber;
        private final ImageButton btnRemove;

        public ContactViewHolder(@NonNull View itemView) {
            super(itemView);
            tvAvatar = itemView.findViewById(R.id.tvAvatar);
            tvContactName = itemView.findViewById(R.id.tvContactName);
            tvPhoneNumber = itemView.findViewById(R.id.tvPhoneNumber);
            btnRemove = itemView.findViewById(R.id.btnRemove);
        }

        public void bind(ContactModel contact, OnRemoveClickListener listener) {
            tvAvatar.setText(contact.getAvatarInitial());
            tvContactName.setText(contact.getDisplayName());
            tvPhoneNumber.setText(contact.getPhoneNumber());

            btnRemove.setOnClickListener(v -> {
                int pos = getAdapterPosition();
                if (pos != RecyclerView.NO_POSITION && listener != null) {
                    listener.onRemoveClick(pos, contact);
                }
            });
        }
    }
}
