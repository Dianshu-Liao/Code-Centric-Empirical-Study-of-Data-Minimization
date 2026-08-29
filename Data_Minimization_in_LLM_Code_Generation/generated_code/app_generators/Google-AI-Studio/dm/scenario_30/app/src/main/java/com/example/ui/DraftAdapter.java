package com.example.ui;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.TextView;

import com.example.R;
import com.example.model.DraftMessage;

import java.util.List;

/**
 * Adapter for displaying local draft messages in a ListView.
 */
public class DraftAdapter extends ArrayAdapter<DraftMessage> {

    public interface OnDraftActionListener {
        void onLoadDraft(DraftMessage draft);
        void onDeleteDraft(DraftMessage draft);
    }

    private final OnDraftActionListener actionListener;

    public DraftAdapter(Context context, List<DraftMessage> drafts, OnDraftActionListener listener) {
        super(context, 0, drafts);
        this.actionListener = listener;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        DraftMessage draft = getItem(position);

        if (convertView == null) {
            convertView = LayoutInflater.from(getContext()).inflate(R.layout.item_draft, parent, false);
        }

        TextView tvRecipient = convertView.findViewById(R.id.tv_item_recipient);
        TextView tvSubject = convertView.findViewById(R.id.tv_item_subject);
        TextView tvSnippet = convertView.findViewById(R.id.tv_item_snippet);
        Button btnLoad = convertView.findViewById(R.id.btn_item_load);
        Button btnDelete = convertView.findViewById(R.id.btn_item_delete);

        if (draft != null) {
            String recipientText = draft.getRecipient().isEmpty() ? "(No Recipient)" : draft.getRecipient();
            String subjectText = draft.getSubject().isEmpty() ? "(No Subject)" : draft.getSubject();
            
            tvRecipient.setText(recipientText);
            tvSubject.setText(subjectText);
            tvSnippet.setText(draft.getBody());

            btnLoad.setOnClickListener(v -> {
                if (actionListener != null) {
                    actionListener.onLoadDraft(draft);
                }
            });

            btnDelete.setOnClickListener(v -> {
                if (actionListener != null) {
                    actionListener.onDeleteDraft(draft);
                }
            });
        }

        return convertView;
    }
}
