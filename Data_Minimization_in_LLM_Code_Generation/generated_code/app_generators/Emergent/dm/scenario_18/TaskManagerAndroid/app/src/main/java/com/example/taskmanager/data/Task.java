package com.example.taskmanager.data;

/**
 * Plain in-memory task model. The {@code notes} field is only ever held in
 * memory in cleartext; it is stored encrypted (AES-GCM) at rest by the
 * repository. Fields default to "no value" (0) so we never persist attributes
 * the feature did not set.
 */
public class Task {
    public long id = -1;
    public String title;
    public String notes;       // cleartext in memory only; encrypted at rest
    public long dueAt;         // epoch millis, 0 = none
    public long reminderAt;    // epoch millis, 0 = none
    public boolean completed;
    public long createdAt;     // epoch millis
    public long expiresAt;     // epoch millis retention deadline, 0 = keep

    public Task() { }
}
