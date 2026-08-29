package com.example.contactpicker;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Filter;
import android.widget.Filterable;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.checkbox.MaterialCheckBox;
import com.google.android.material.textview.MaterialTextView;

import java.util.ArrayList;
import java.util.List;

public class ContactAdapter extends RecyclerView.Adapter<ContactAdapter.ViewHolder> implements Filterable {

    private final List<Contact> allContacts;
    private List<Contact> filteredContacts;
    private final OnSelectionChangeListener listener;

    public interface OnSelectionChangeListener {
        void onSelectionChanged(int selectedCount);
    }

    public ContactAdapter(List<Contact> contacts, OnSelectionChangeListener listener) {
        this.allContacts = new ArrayList<>(contacts);
        this.filteredContacts = new ArrayList<>(contacts);
        this.listener = listener;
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
        Contact contact = filteredContacts.get(position);
        holder.bind(contact);
    }

    @Override
    public int getItemCount() {
        return filteredContacts.size();
    }

    public List<Contact> getSelectedContacts() {
        List<Contact> selected = new ArrayList<>();
        for (Contact contact : allContacts) {
            if (contact.isSelected()) {
                selected.add(contact);
            }
        }
        return selected;
    }

    public int getSelectedCount() {
        int count = 0;
        for (Contact contact : allContacts) {
            if (contact.isSelected()) count++;
        }
        return count;
    }

    public void selectAll() {
        for (Contact contact : allContacts) {
            contact.setSelected(true);
        }
        notifyDataSetChanged();
        notifySelectionChanged();
    }

    public void deselectAll() {
        for (Contact contact : allContacts) {
            contact.setSelected(false);
        }
        notifyDataSetChanged();
        notifySelectionChanged();
    }

    public boolean areAllSelected() {
        if (allContacts.isEmpty()) return false;
        for (Contact contact : allContacts) {
            if (!contact.isSelected()) return false;
        }
        return true;
    }

    private void notifySelectionChanged() {
        if (listener != null) {
            listener.onSelectionChanged(getSelectedCount());
        }
    }

    @Override
    public Filter getFilter() {
        return new Filter() {
            @Override
            protected FilterResults performFiltering(CharSequence constraint) {
                String query = constraint != null ? constraint.toString().toLowerCase().trim() : "";
                List<Contact> result = new ArrayList<>();

                if (query.isEmpty()) {
                    result.addAll(allContacts);
                } else {
                    for (Contact contact : allContacts) {
                        if (contact.getDisplayName().toLowerCase().contains(query)
                                || (contact.getPhoneNumber() != null
                                    && contact.getPhoneNumber().contains(query))) {
                            result.add(contact);
                        }
                    }
                }

                FilterResults filterResults = new FilterResults();
                filterResults.values = result;
                return filterResults;
            }

            @Override
            protected void publishResults(CharSequence constraint, FilterResults results) {
                @SuppressWarnings("unchecked")
                List<Contact> list = (List<Contact>) results.values;
                filteredContacts = list;
                notifyDataSetChanged();
            }
        };
    }

    class ViewHolder extends RecyclerView.ViewHolder {

        private final MaterialTextView tvAvatar;
        private final MaterialTextView tvName;
        private final MaterialTextView tvPhone;
        private final MaterialCheckBox cbSelect;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvAvatar = itemView.findViewById(R.id.tv_avatar);
            tvName = itemView.findViewById(R.id.tv_name);
            tvPhone = itemView.findViewById(R.id.tv_phone);
            cbSelect = itemView.findViewById(R.id.cb_select);

            itemView.setOnClickListener(v -> {
                int pos = getBindingAdapterPosition();
                if (pos != RecyclerView.NO_POSITION) {
                    Contact contact = filteredContacts.get(pos);
                    contact.setSelected(!contact.isSelected());
                    cbSelect.setChecked(contact.isSelected());
                    notifySelectionChanged();
                }
            });
        }

        void bind(Contact contact) {
            tvAvatar.setText(contact.getInitial());
            tvName.setText(contact.getDisplayName());
            tvPhone.setText(contact.getPhoneNumber() != null ? contact.getPhoneNumber() : "");
            cbSelect.setChecked(contact.isSelected());
        }
    }
}
