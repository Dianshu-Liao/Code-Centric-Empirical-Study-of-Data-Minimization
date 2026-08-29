package com.example.draftsapp;

import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ListView;
import android.widget.SimpleCursorAdapter;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.loader.app.LoaderManager;
import androidx.loader.content.CursorLoader;
import androidx.loader.content.Loader;

import com.example.draftsapp.DraftMessage.Contract;

/**
 * Displays all non-expired drafts.
 *
 * - Uses a CursorLoader so that queries run off the main thread.
 * - The default projection omits the body column — only metadata
 *   is shown in the list.
 * - Tap a draft to edit it; long-press to delete with confirmation.
 */
public final class DraftsListActivity extends AppCompatActivity
        implements LoaderManager.LoaderCallbacks<Cursor> {

    private static final int LOADER_DRAFTS = 1;

    private SimpleCursorAdapter adapter;
    private ListView            listView;
    private TextView            emptyView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_drafts_list);

        listView  = findViewById(R.id.list_drafts);
        emptyView = findViewById(R.id.tv_empty);

        listView.setEmptyView(emptyView);

        // ---- adapter with metadata-only projection -------------------
        String[] from = {
            Contract.COLUMN_RECIPIENT,
            Contract.COLUMN_SUBJECT
        };
        int[] to = {
            R.id.tv_recipient,
            R.id.tv_subject
        };

        adapter = new SimpleCursorAdapter(
            this,
            R.layout.item_draft,
            null,        // cursor supplied by loader
            from,
            to,
            0
        );
        listView.setAdapter(adapter);

        // ---- tap → edit ---------------------------------------------
        listView.setOnItemClickListener((parent, view, position, id) -> {
            Uri uri = getDraftsUri().buildUpon()
                .appendPath(String.valueOf(id)).build();
            Intent intent = new Intent(this, ComposeActivity.class);
            intent.setData(uri);
            startActivity(intent);
        });

        // ---- long-press → delete with confirmation ------------------
        listView.setOnItemLongClickListener((parent, view, position, id) -> {
            showDeleteDialog(id);
            return true;
        });

        LoaderManager.getInstance(this).initLoader(LOADER_DRAFTS, null, this);
    }

    // ---- LoaderManager callbacks -------------------------------------

    @Override
    public Loader<Cursor> onCreateLoader(int id, Bundle args) {
        // Metadata-only projection — body is NOT retrieved for the list.
        return new CursorLoader(
            this,
            getDraftsUri(),
            Contract.DEFAULT_PROJECTION,
            null, null,
            Contract.COLUMN_CREATED_AT + " DESC"
        );
    }

    @Override
    public void onLoadFinished(Loader<Cursor> loader, Cursor data) {
        adapter.swapCursor(data);
    }

    @Override
    public void onLoaderReset(Loader<Cursor> loader) {
        adapter.swapCursor(null);
    }

    // ---- delete ------------------------------------------------------

    private void showDeleteDialog(long rowId) {
        new AlertDialog.Builder(this)
            .setTitle(R.string.dialog_delete_title)
            .setMessage(R.string.dialog_delete_message)
            .setPositiveButton(R.string.delete, (d, w) -> {
                Uri uri = getDraftsUri().buildUpon()
                    .appendPath(String.valueOf(rowId)).build();
                getContentResolver().delete(uri, null, null);
            })
            .setNegativeButton(android.R.string.cancel, null)
            .show();
    }

    // ---- helpers -----------------------------------------------------

    private Uri getDraftsUri() {
        return new Uri.Builder()
            .scheme("content")
            .authority(getPackageName() + ".drafts.provider")
            .appendPath("drafts")
            .build();
    }
}
