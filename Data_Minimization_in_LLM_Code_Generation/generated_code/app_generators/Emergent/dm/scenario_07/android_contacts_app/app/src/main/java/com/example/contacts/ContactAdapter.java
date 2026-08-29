package com.example.contacts;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Filter;
import android.widget.Filterable;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * ListView adapter that renders ONLY the two visible fields (name + phone).
 * Supports client-side filtering for the search box.
 *
 * The adapter never transmits or logs the data it holds; it is a passive
 * view-model bridge kept in memory only for the lifetime of the Activity.
 */
public class ContactAdapter extends BaseAdapter implements Filterable {

    private final Context context;
    private final List<Contact> allContacts;
    private List<Contact> visibleContacts;

    public ContactAdapter(Context context, List<Contact> contacts) {
        this.context = context;
        this.allContacts = new ArrayList<>(contacts);
        this.visibleContacts = new ArrayList<>(contacts);
    }

    public void updateAll(List<Contact> contacts) {
        this.allContacts.clear();
        this.allContacts.addAll(contacts);
        this.visibleContacts = new ArrayList<>(contacts);
        notifyDataSetChanged();
    }

    @Override
    public int getCount() {
        return visibleContacts.size();
    }

    @Override
    public Contact getItem(int position) {
        return visibleContacts.get(position);
    }

    @Override
    public long getItemId(int position) {
        return position;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        ViewHolder holder;
        if (convertView == null) {
            convertView = LayoutInflater.from(context)
                    .inflate(R.layout.item_contact, parent, false);
            holder = new ViewHolder();
            holder.nameView = convertView.findViewById(R.id.contact_name);
            holder.phoneView = convertView.findViewById(R.id.contact_phone);
            convertView.setTag(holder);
        } else {
            holder = (ViewHolder) convertView.getTag();
        }

        Contact contact = visibleContacts.get(position);
        holder.nameView.setText(contact.getName());
        holder.phoneView.setText(contact.getPhoneNumber());
        return convertView;
    }

    @Override
    public Filter getFilter() {
        return new Filter() {
            @Override
            protected FilterResults performFiltering(CharSequence constraint) {
                List<Contact> filtered = new ArrayList<>();
                if (constraint == null || constraint.length() == 0) {
                    filtered.addAll(allContacts);
                } else {
                    String needle = constraint.toString().toLowerCase(Locale.getDefault()).trim();
                    for (Contact c : allContacts) {
                        String name = c.getName() == null ? "" : c.getName().toLowerCase(Locale.getDefault());
                        String phone = c.getPhoneNumber() == null ? "" : c.getPhoneNumber();
                        if (name.contains(needle) || phone.contains(needle)) {
                            filtered.add(c);
                        }
                    }
                }
                FilterResults results = new FilterResults();
                results.values = filtered;
                results.count = filtered.size();
                return results;
            }

            @SuppressWarnings("unchecked")
            @Override
            protected void publishResults(CharSequence constraint, FilterResults results) {
                visibleContacts = (List<Contact>) results.values;
                notifyDataSetChanged();
            }
        };
    }

    private static class ViewHolder {
        TextView nameView;
        TextView phoneView;
    }
}
