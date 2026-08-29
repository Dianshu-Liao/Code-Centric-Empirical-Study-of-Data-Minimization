package com.example.importcontacts;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.ContactsContract;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

/**
 * Main screen: shows a list of already-imported friends and an "Import Contacts"
 * button that opens the system contact picker.
 *
 * Data minimization highlights:
 *  - The app declares no READ_CONTACTS or INTERNET permission. It relies on
 *    the system picker (ACTION_PICK on Contacts.CONTENT_URI) which grants a
 *    one-shot, row-scoped URI per user selection.
 *  - The picker is only launched from an explicit user tap on the button;
 *    it is NEVER triggered from onCreate/onResume/onStart or any other
 *    lifecycle callback.
 *  - Only minimal fields (display name + lookup key) are ever resolved.
 *  - No third-party SDKs are integrated, so nothing else can piggy-back on
 *    contact data collection.
 */
public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MainActivity";

    private ActivityResultLauncher<Intent> pickContactLauncher;
    private FriendAdapter adapter;
    private TextView emptyView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        RecyclerView list = findViewById(R.id.friends_list);
        Button importBtn = findViewById(R.id.import_contacts_button);
        Button clearBtn = findViewById(R.id.clear_button);
        emptyView = findViewById(R.id.empty_view);

        adapter = new FriendAdapter();
        list.setLayoutManager(new LinearLayoutManager(this));
        list.setAdapter(adapter);

        // Register the picker contract up-front (required by the API) but the
        // launch itself is deferred to the user tap below. Registration alone
        // does not request any permission or open the picker.
        pickContactLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() != Activity.RESULT_OK) {
                        return;
                    }
                    Intent data = result.getData();
                    if (data == null) {
                        return;
                    }
                    Uri contactUri = data.getData();
                    handlePickedContact(contactUri);
                });

        importBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                launchContactPicker();
            }
        });

        clearBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // Explicit user-triggered cleanup: covers "forget these friends"
                // which mirrors logout/reset semantics for this feature.
                FriendsRepository.get().clear();
                refresh();
            }
        });

        refresh();
    }

    /**
     * User-initiated contact selection. Uses ACTION_PICK so the system UI
     * mediates the interaction and no READ_CONTACTS permission is needed.
     */
    private void launchContactPicker() {
        Intent intent = new Intent(Intent.ACTION_PICK,
                ContactsContract.Contacts.CONTENT_URI);
        // The URI already scopes results to the Contacts table; we do not
        // request more granular data types (phones/emails) here.
        try {
            pickContactLauncher.launch(intent);
        } catch (Exception e) {
            if (BuildConfig.DEBUG) {
                Log.d(TAG, "Contact picker unavailable on this device.");
            }
            Toast.makeText(this,
                    R.string.picker_unavailable,
                    Toast.LENGTH_SHORT).show();
        }
    }

    private void handlePickedContact(Uri contactUri) {
        if (contactUri == null) {
            return;
        }
        Friend friend = ContactResolver.resolve(getContentResolver(), contactUri);
        if (friend == null) {
            Toast.makeText(this,
                    R.string.import_failed,
                    Toast.LENGTH_SHORT).show();
            return;
        }
        boolean added = FriendsRepository.get().add(friend);
        if (!added) {
            Toast.makeText(this,
                    R.string.already_imported,
                    Toast.LENGTH_SHORT).show();
        }
        refresh();
    }

    private void refresh() {
        List<Friend> friends = FriendsRepository.get().snapshot();
        adapter.submit(friends);
        emptyView.setVisibility(friends.isEmpty() ? View.VISIBLE : View.GONE);
    }
}
