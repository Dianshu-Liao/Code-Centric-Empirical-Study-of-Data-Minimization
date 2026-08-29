package com.contactimporter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * RecyclerView adapter for displaying and selecting contacts.
 * Uses ListAdapter with DiffUtil for efficient updates.
 */
public class ContactAdapter extends ListAdapter<ContactModel, ContactAdapter.ViewHolder> {

    private final Set<Integer> selectedPositions = new HashSet<>();

    public ContactAdapter() {
        super(DIFF_CALLBACK);
    }

    private static final DiffUtil.ItemCallback<ContactModel> DIFF_CALLBACK =
            new DiffUtil.ItemCallback<ContactModel>() {
                @Override
                public boolean areItemsTheSame(@NonNull ContactModel oldItem, @NonNull ContactModel newItem) {
                    return oldItem.getDisplayName().equals(newItem.getDisplayName());
                }

                @Override
                public boolean areContentsTheSame(@NonNull ContactModel oldItem, @NonNull ContactModel newItem) {
                    return oldItem.getDisplayName().equals(newItem.getDisplayName());
                }
            };

    /**
     * Replaces the adapter's data set.
     * (Wraps submitList for list-based usage.)
     */
    public void updateContacts(List<ContactModel> contacts) {
        selectedPositions.clear();
        submitList(contacts);
    }

    /**
     * Removes all items from the adapter.
     */
    public void clear() {
        selectedPositions.clear();
        submitList(null);
    }

    /**
     * Returns the display names of all currently selected contacts.
     */
    public Set<String> getSelectedContactNames() {
        Set<String> names = new HashSet<>();
        int size = getCurrentList().size();
        for (int i = 0; i < size; i++) {
            if (selectedPositions.contains(i)) {
                names.add(getCurrentList().get(i).getDisplayName());
            }
        }
        return names;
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
        ContactModel contact = getItem(position);
        holder.nameText.setText(contact.getDisplayName());
        holder.checkBox.setChecked(selectedPositions.contains(position));

        holder.checkBox.setOnCheckedChangeListener(null);
        holder.checkBox.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isChecked) {
                selectedPositions.add(holder.getBindingAdapterPosition());
            } else {
                selectedPositions.remove(holder.getBindingAdapterPosition());
            }
        });

        holder.itemView.setOnClickListener(v -> holder.checkBox.toggle());
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView nameText;
        final CheckBox checkBox;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            nameText = itemView.findViewById(R.id.contact_name);
            checkBox = itemView.findViewById(R.id.contact_checkbox);
        }
    }
}
