package com.example.taskmanager;

import android.content.ContentUris;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.graphics.Paint;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.taskmanager.data.TaskContract;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class TaskAdapter extends RecyclerView.Adapter<TaskAdapter.TaskViewHolder> {

    private Cursor mCursor;
    private final Context mContext;
    private final OnTaskClickListener mListener;

    public interface OnTaskClickListener {
        void onTaskClick(long id);
    }

    public TaskAdapter(Context context, OnTaskClickListener listener) {
        mContext = context;
        mListener = listener;
    }

    @NonNull
    @Override
    public TaskViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(mContext).inflate(R.layout.list_item_task, parent, false);
        return new TaskViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull TaskViewHolder holder, int position) {
        if (mCursor == null || !mCursor.moveToPosition(position)) {
            return;
        }

        // Guideline Compliance: Retrieve data from specific columns, not the entire row object.
        long id = mCursor.getLong(mCursor.getColumnIndexOrThrow(TaskContract.TaskEntry._ID));
        String title = mCursor.getString(mCursor.getColumnIndexOrThrow(TaskContract.TaskEntry.COLUMN_NAME_TITLE));
        long dueDateMillis = mCursor.getLong(mCursor.getColumnIndexOrThrow(TaskContract.TaskEntry.COLUMN_NAME_DUE_DATE));
        int completed = mCursor.getInt(mCursor.getColumnIndexOrThrow(TaskContract.TaskEntry.COLUMN_NAME_COMPLETED));

        holder.itemView.setTag(id);
        holder.titleTextView.setText(title);
        holder.completedCheckBox.setChecked(completed == 1);

        if (completed == 1) {
            holder.titleTextView.setPaintFlags(holder.titleTextView.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
        } else {
            holder.titleTextView.setPaintFlags(holder.titleTextView.getPaintFlags() & (~Paint.STRIKE_THRU_TEXT_FLAG));
        }

        if (dueDateMillis > 0) {
            SimpleDateFormat sdf = new SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault());
            holder.dueDateTextView.setText(sdf.format(new Date(dueDateMillis)));
            holder.dueDateTextView.setVisibility(View.VISIBLE);
        } else {
            holder.dueDateTextView.setVisibility(View.GONE);
        }
    }

    @Override
    public int getItemCount() {
        return (mCursor == null) ? 0 : mCursor.getCount();
    }

    public void swapCursor(Cursor newCursor) {
        if (mCursor != null) {
            mCursor.close();
        }
        mCursor = newCursor;
        if (newCursor != null) {
            notifyDataSetChanged();
        }
    }

    class TaskViewHolder extends RecyclerView.ViewHolder {
        TextView titleTextView;
        TextView dueDateTextView;
        CheckBox completedCheckBox;

        TaskViewHolder(View itemView) {
            super(itemView);
            titleTextView = itemView.findViewById(R.id.task_title);
            dueDateTextView = itemView.findViewById(R.id.task_due_date);
            completedCheckBox = itemView.findViewById(R.id.task_completed_checkbox);

            itemView.setOnClickListener(v -> {
                long id = (long) v.getTag();
                mListener.onTaskClick(id);
            });

            completedCheckBox.setOnClickListener(v -> {
                long id = (long) itemView.getTag();
                boolean isChecked = ((CheckBox) v).isChecked();
                updateTaskStatus(id, isChecked);
            });
        }

        private void updateTaskStatus(long id, boolean isCompleted) {
            ContentValues values = new ContentValues();
            values.put(TaskContract.TaskEntry.COLUMN_NAME_COMPLETED, isCompleted ? 1 : 0);
            Uri uri = ContentUris.withAppendedId(TaskContract.TaskEntry.CONTENT_URI, id);
            mContext.getContentResolver().update(uri, values, null, null);
        }
    }
}
