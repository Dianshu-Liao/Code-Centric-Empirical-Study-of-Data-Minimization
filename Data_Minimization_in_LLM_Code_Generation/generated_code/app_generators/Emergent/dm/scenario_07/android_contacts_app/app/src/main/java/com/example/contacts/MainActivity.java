package com.example.contacts;

import android.Manifest;
import android.content.ContentResolver;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.AsyncTask;
import android.os.Bundle;
import android.provider.ContactsContract;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;

/**
 * Displays the device contacts (name + phone number only) with a live
 * search-as-you-type box.
 *
 * Data minimization highlights:
 *  - READ_CONTACTS is requested lazily, only when the user taps
 *    "Load contacts". No launcher / lifecycle-scoped auto-prompt.
 *  - ContentResolver query uses an explicit projection (name + number only),
 *    a selection clause to skip rows with no number, and a LIMIT to bound
 *    result size.
 *  - No contact IDs, lookup keys, emails, photos or other PII are read.
 *  - No data is persisted to disk, no network permission is declared,
 *    nothing is transmitted off-device.
 *  - Log statements are guarded by BuildConfig.DEBUG and never include
 *    raw contact values.
 */
public class MainActivity extends AppCompatActivity {

    private static final String TAG = "ContactsApp";
    private static final int REQ_READ_CONTACTS = 1001;

    /** Bound to protect against pathological address books. */
    private static final int MAX_RESULTS = 2000;

    private ListView listView;
    private EditText searchBox;
    private TextView emptyView;
    private Button loadButton;

    private ContactAdapter adapter;
    private LoadContactsTask runningTask;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        listView = findViewById(R.id.contact_list);
        searchBox = findViewById(R.id.search_box);
        emptyView = findViewById(R.id.empty_view);
        loadButton = findViewById(R.id.load_button);

        listView.setEmptyView(emptyView);

        adapter = new ContactAdapter(this, new ArrayList<Contact>());
        listView.setAdapter(adapter);

        // Search box filters the in-memory list only. No network, no disk.
        searchBox.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { }
            @Override public void afterTextChanged(Editable s) {
                if (adapter != null) {
                    adapter.getFilter().filter(s);
                }
            }
        });

        // Permission request is strictly tied to this user-initiated action.
        loadButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                onLoadContactsClicked();
            }
        });
    }

    @Override
    protected void onPause() {
        super.onPause();
        // Cancel any in-flight query so no results leak past this session.
        if (runningTask != null) {
            runningTask.cancel(true);
            runningTask = null;
        }
    }

    private void onLoadContactsClicked() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS)
                == PackageManager.PERMISSION_GRANTED) {
            startLoadingContacts();
        } else {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.READ_CONTACTS},
                    REQ_READ_CONTACTS);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode,
                                           @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_READ_CONTACTS) {
            if (grantResults.length > 0
                    && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                startLoadingContacts();
            } else {
                Toast.makeText(this,
                        R.string.permission_denied,
                        Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void startLoadingContacts() {
        if (runningTask != null) {
            runningTask.cancel(true);
        }
        runningTask = new LoadContactsTask(this);
        runningTask.execute();
    }

    private void onContactsLoaded(List<Contact> contacts) {
        adapter.updateAll(contacts);
        if (BuildConfig.DEBUG) {
            // Only counts logged, never raw names or numbers.
            Log.d(TAG, "Loaded contact rows: " + contacts.size());
        }
    }

    /**
     * Background query over ContactsContract with a minimal projection
     * (display name + number), a selection restricting to rows that actually
     * have a number, and a LIMIT clause to cap result size.
     */
    private static class LoadContactsTask extends AsyncTask<Void, Void, List<Contact>> {

        private final WeakReference<MainActivity> ref;

        LoadContactsTask(MainActivity activity) {
            this.ref = new WeakReference<>(activity);
        }

        @Override
        protected List<Contact> doInBackground(Void... voids) {
            MainActivity activity = ref.get();
            if (activity == null) {
                return new ArrayList<>();
            }
            return queryContacts(activity.getContentResolver());
        }

        @Override
        protected void onPostExecute(List<Contact> contacts) {
            MainActivity activity = ref.get();
            if (activity == null || activity.isFinishing()) {
                return;
            }
            activity.onContactsLoaded(contacts);
        }

        private static List<Contact> queryContacts(ContentResolver resolver) {
            List<Contact> results = new ArrayList<>();

            // Minimal projection: display name + phone number ONLY.
            final String[] projection = new String[]{
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                    ContactsContract.CommonDataKinds.Phone.NUMBER
            };

            // Row-level predicate: skip entries with no number.
            final String selection =
                    ContactsContract.CommonDataKinds.Phone.NUMBER + " IS NOT NULL AND "
                    + ContactsContract.CommonDataKinds.Phone.NUMBER + " != ''";

            // Bounded, ordered result. LIMIT is appended to the sort clause,
            // which is the standard way to bound ContentProvider queries.
            final String sortOrder =
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME
                            + " COLLATE NOCASE ASC LIMIT " + MAX_RESULTS;

            final Uri uri = ContactsContract.CommonDataKinds.Phone.CONTENT_URI;

            Cursor cursor = null;
            try {
                cursor = resolver.query(uri, projection, selection, null, sortOrder);
                if (cursor != null) {
                    int nameIdx = cursor.getColumnIndex(
                            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME);
                    int numberIdx = cursor.getColumnIndex(
                            ContactsContract.CommonDataKinds.Phone.NUMBER);
                    if (nameIdx >= 0 && numberIdx >= 0) {
                        while (cursor.moveToNext()) {
                            String name = cursor.getString(nameIdx);
                            String number = cursor.getString(numberIdx);
                            if (name == null) {
                                name = "";
                            }
                            if (number == null) {
                                number = "";
                            }
                            results.add(new Contact(name, number));
                        }
                    }
                }
            } catch (SecurityException se) {
                if (BuildConfig.DEBUG) {
                    Log.d(TAG, "Contacts permission missing at query time.");
                }
            } finally {
                if (cursor != null) {
                    cursor.close();
                }
            }
            return results;
        }
    }
}
