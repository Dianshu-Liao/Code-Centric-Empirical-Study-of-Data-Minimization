package com.example;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class ContactAdapter extends RecyclerView.Adapter<ContactAdapter.ContactViewHolder> {

    private List<Contact> contactList;
    private OnContactSelectionListener listener;
    private boolean isSelectionMode;

    public interface OnContactSelectionListener {
        void OnContactSelected(Contact contact, boolean isChecked);
    }

    public ContactAdapter(List<Contact> contactList, boolean isSelectionMode, OnContactSelectionListener listener) {
        this.contactList = contactList != null ? contactList : new ArrayList<>();
        this.isSelectionMode = isSelectionMode;
        this.listener = listener;
    }

    public void updateContacts(List<Contact> newContacts) {
        this.contactList = newContacts;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ContactViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_contact, parent, false);
        return new ContactViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ContactViewHolder holder, int position) {
        Contact contact = contactList.get(position);
        holder.tvName.setText(contact.getName());
        holder.tvPhone.setText(contact.getPhoneNumber());

        if (contact.getPhotoUri() != null) {
            holder.ivAvatar.setImageURI(contact.getPhotoUri());
        } else {
            holder.ivAvatar.setImageResource(android.R.drawable.ic_menu_myplaces);
        }

        if (isSelectionMode) {
            holder.cbSelect.setVisibility(View.VISIBLE);
            holder.cbSelect.setOnCheckedChangeListener(null);
            holder.cbSelect.setChecked(contact.isSelected());
            holder.cbSelect.setOnCheckedChangeListener((buttonView, isChecked) -> {
                contact.setSelected(isChecked);
                if (listener != null) {
                    listener.OnContactSelected(contact, isChecked);
                }
            });
            holder.itemView.setOnClickListener(v -> holder.cbSelect.toggle());
        } else {
            holder.cbSelect.setVisibility(View.GONE);
        }
    }

    @Override
    public int getItemCount() {
        return contactList.size();
    }

    public static class ContactViewHolder extends RecyclerView.ViewHolder {
        TextView tvName, tvPhone;
        ImageView ivAvatar;
        CheckBox cbSelect;

        public ContactViewHolder(@NonNull View itemView) {
            super(itemView);
            tvName = itemView.findViewById(R.id.tv_name);
            tvPhone = itemView.findViewById(R.id.tv_phone);
            ivAvatar = itemView.findViewById(R.id.iv_avatar);
            cbSelect = itemView.findViewById(R.id.cb_select);
        }
    }
}
